package ua.viti.grading.question;

import static ua.viti.grading.common.ApiErrors.badRequest;
import static ua.viti.grading.common.ApiErrors.notFound;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.viti.grading.answer.Answer;
import ua.viti.grading.answer.AnswerRepository;
import ua.viti.grading.answer.dto.CreateAnswerRequest;
import ua.viti.grading.question.dto.CreateQuestionRequest;
import ua.viti.grading.question.dto.QuestionResponse;
import ua.viti.grading.question.dto.UpdateQuestionRequest;
import ua.viti.grading.quiz.TestEntity;
import ua.viti.grading.quiz.TestRepository;

import java.util.ArrayList;
import java.util.List;

@Service
public class QuestionService {
    private final TestRepository tests;
    private final QuestionRepository questions;
    private final AnswerRepository answers;

    public QuestionService(TestRepository tests, QuestionRepository questions, AnswerRepository answers) {
        this.tests = tests;
        this.questions = questions;
        this.answers = answers;
    }

    /** Питання з перевіркою ланцюжка lesson → test → question. Інакше 404. */
    public Question findQuestion(Long lessonId, Long testId, Long questionId) {
        return questions.findByIdAndTestIdAndTestLessonId(questionId, testId, lessonId)
                .orElseThrow(() -> notFound("Питання не знайдено"));
    }

    /** Будує питання з відповідями й перевіряє правила типу. Нічого не зберігає. */
    public Question newQuestion(TestEntity test, CreateQuestionRequest request) {
        QuestionRules.validate(request.type(),
                request.answers().stream().map(CreateAnswerRequest::correct).toList());

        Question question = new Question(test, request.type(), request.textQuestion());
        for (CreateAnswerRequest a : request.answers()) {
            question.addAnswer(new Answer(a.textAnswer(), a.correct()));
        }
        return question;
    }

    /** Операція 6. INSERT у questions, answers, question_answer. */
    @Transactional
    public QuestionResponse createQuestion(Long lessonId, Long testId, CreateQuestionRequest request) {
        TestEntity test = tests.findByIdAndLessonId(testId, lessonId)
                .orElseThrow(() -> notFound("Тест не знайдено"));

        Question question = newQuestion(test, request);
        test.addQuestion(question);
        test.touch();
        return QuestionResponse.from(questions.save(question));
    }

    /** Операція 5. Зміна типу дозволена, лише якщо наявні відповіді йому підходять. */
    @Transactional
    public QuestionResponse patchQuestion(Long lessonId, Long testId, Long questionId,
                                          UpdateQuestionRequest request) {
        Question question = findQuestion(lessonId, testId, questionId);

        if (request.textQuestion() != null) {
            if (request.textQuestion().isBlank()) {
                throw badRequest("Текст питання не може бути порожнім");
            }
            question.setTextQuestion(request.textQuestion());
        }
        if (request.type() != null) {
            QuestionRules.validate(request.type(), correctFlags(question));
            question.setQuestionType(request.type());
        }
        question.getTest().touch();
        return QuestionResponse.from(question);
    }

    /** Операція 4. question_answer прибирає Hibernate, answers видаляємо самі. */
    @Transactional
    public void deleteQuestion(Long lessonId, Long testId, Long questionId) {
        Question question = findQuestion(lessonId, testId, questionId);
        TestEntity test = question.getTest();

        List<Answer> orphanAnswers = new ArrayList<>(question.getAnswers());
        // Спершу відв'язуємо: інакше cascade PERSIST питання «воскресить» видалені відповіді
        question.getAnswers().clear();        // рядки question_answer
        answers.deleteAll(orphanAnswers);     // самі answers
        test.getQuestions().remove(question); // orphanRemoval видалить питання
        test.touch();
    }

    public static List<Boolean> correctFlags(Question question) {
        return question.getAnswers().stream().map(Answer::isCorrect).toList();
    }
}
