package ua.viti.grading.answer;

import static ua.viti.grading.common.ApiErrors.badRequest;
import static ua.viti.grading.common.ApiErrors.notFound;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.viti.grading.answer.dto.AnswerResponse;
import ua.viti.grading.answer.dto.CreateAnswerRequest;
import ua.viti.grading.answer.dto.UpdateAnswerRequest;
import ua.viti.grading.question.Question;
import ua.viti.grading.question.QuestionRules;
import ua.viti.grading.question.QuestionService;
import ua.viti.grading.question.QuestionType;

import java.util.ArrayList;
import java.util.List;

@Service
public class AnswerService {
    private final QuestionService questionService;
    private final AnswerRepository answers;

    public AnswerService(QuestionService questionService, AnswerRepository answers) {
        this.questionService = questionService;
        this.answers = answers;
    }

    /** Відповідь, яка через question_answer прив'язана саме до цього питання. Інакше 404. */
    private Answer findAnswer(Question question, Long answerId) {
        return question.getAnswers().stream()
                .filter(a -> a.getId().equals(answerId))
                .findFirst()
                .orElseThrow(() -> notFound("Відповідь не знайдено"));
    }

    /** Операція 8. INSERT у answers і question_answer. */
    @Transactional
    public AnswerResponse createAnswer(Long lessonId, Long testId, Long questionId,
                                       CreateAnswerRequest request) {
        Question question = questionService.findQuestion(lessonId, testId, questionId);

        List<Boolean> flags = new ArrayList<>(QuestionService.correctFlags(question));
        flags.add(request.correct());
        QuestionRules.validate(question.getQuestionType(), flags);

        Answer answer = answers.save(new Answer(request.textAnswer(), request.correct()));
        question.addAnswer(answer);
        question.getTest().touch();
        return AnswerResponse.from(answer);
    }

    /**
     * Операція 9. Для SINGLE: якщо зробити відповідь правильною, решта стає неправильною,
     * інакше змінити правильний варіант було б неможливо (завжди 0 або 2 правильні).
     */
    @Transactional
    public AnswerResponse patchAnswer(Long lessonId, Long testId, Long questionId, Long answerId,
                                      UpdateAnswerRequest request) {
        Question question = questionService.findQuestion(lessonId, testId, questionId);
        Answer answer = findAnswer(question, answerId);

        if (request.textAnswer() != null) {
            if (request.textAnswer().isBlank()) {
                throw badRequest("Текст відповіді не може бути порожнім");
            }
            answer.setTextAnswer(request.textAnswer());
        }

        if (request.isCorrect() != null) {
            boolean newValue = request.isCorrect();
            boolean switchSingle = newValue && question.getQuestionType() == QuestionType.SINGLE;

            List<Boolean> flags = question.getAnswers().stream()
                    .map(a -> a == answer ? newValue : (!switchSingle && a.isCorrect()))
                    .toList();
            QuestionRules.validate(question.getQuestionType(), flags);

            if (switchSingle) {
                question.getAnswers().forEach(a -> a.setCorrect(false));
            }
            answer.setCorrect(newValue);
        }

        question.getTest().touch();
        return AnswerResponse.from(answer);
    }

    /** Операція 7. Після видалення питання має лишатися валідним, інакше 400. */
    @Transactional
    public void deleteAnswer(Long lessonId, Long testId, Long questionId, Long answerId) {
        Question question = questionService.findQuestion(lessonId, testId, questionId);
        Answer answer = findAnswer(question, answerId);

        List<Boolean> flags = question.getAnswers().stream()
                .filter(a -> a != answer)
                .map(Answer::isCorrect)
                .toList();
        QuestionRules.validate(question.getQuestionType(), flags);

        question.removeAnswer(answer); // рядок question_answer
        answers.delete(answer);        // сама відповідь
        question.getTest().touch();
    }
}
