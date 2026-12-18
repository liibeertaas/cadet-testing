package ua.viti.grading.question;

import org.springframework.stereotype.Service;

import java.util.ArrayList;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ua.viti.grading.lesson.Lesson;
import ua.viti.grading.lesson.LessonRepository;
import ua.viti.grading.question.dto.CreateQuestionRequest;
import ua.viti.grading.question.dto.OptionRequest;
import ua.viti.grading.question.dto.QuestionResponse;
import ua.viti.grading.question.dto.UpdateQuestionRequest;

import java.util.List;

@Service
public class QuestionService {
    private final LessonRepository lessons;
    private final QuestionRepository questions;

    public QuestionService(LessonRepository lessons, QuestionRepository questions) {
        this.lessons = lessons;
        this.questions = questions;
    }

    @Transactional(readOnly = true)
    public List<QuestionResponse> getQuestions(Long lessonId) {
        if (!lessons.existsById(lessonId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Заняття не знайдено");
        }
        List<QuestionResponse> result = new ArrayList<>();
        for (Question question : questions.findByLessonIdOrderById(lessonId)) {
            result.add(QuestionResponse.from(question));
        }
        return result;
    }

    @Transactional
    public QuestionResponse createQuestion(Long lessonId, CreateQuestionRequest request) {
        Lesson lesson = lessons.findById(lessonId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Заняття не знайдено"));

        validate(request);

        Question question = new Question(
                lesson,
                request.text(),
                request.type(),
                request.points(),
                request.correctText()
        );
        if (request.options() != null) {
            for (OptionRequest option : request.options()) {
                question.addOption(option.text(), option.correct());
            }
        }

        Question saved = questions.save(question);
        return QuestionResponse.from(saved);
    }

    @Transactional
    public QuestionResponse updateQuestion(Long lessonId, Long questionId, UpdateQuestionRequest request) {
        Question question = questions.findByIdAndLessonId(questionId, lessonId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Питання не знайдено"));

        if (request.text() != null) {
            if (request.text().isBlank()) {
                throw badRequest("Текст питання не може бути порожнім");
            }
            question.setText(request.text());
        }

        if (request.points() != null) {
            question.setPoints(request.points());
        }

        if (request.correctText() != null) {
            if (question.getType() != QuestionType.TEXT) {
                throw badRequest("correctText можна задати лише для питання TEXT");
            }
            if (request.correctText().isBlank()) {
                throw badRequest("correctText не може бути порожнім");
            }
            question.setCorrectText(request.correctText());
        }

        return QuestionResponse.from(question);
    }

    private void validate(CreateQuestionRequest request) {
        List<OptionRequest> options = request.options() == null ? List.of() : request.options();

        int correctCount = 0;
        for (OptionRequest option : options) {
            if (option.correct()) {
                correctCount++;
            }
        }

        if (request.type() == QuestionType.TEXT) {
            if (request.correctText() == null || request.correctText().isBlank()) {
                throw badRequest("Питання TEXT потребує correctText");
            }
            if (!options.isEmpty()) {
                throw badRequest("Питання TEXT не має варіантів відповіді");
            }
            return;
        }

        if (options.size() < 2) {
            throw badRequest("Потрібно щонайменше 2 варіанти відповіді");
        }
        if (request.correctText() != null) {
            throw badRequest("correctText можна задати лише для питання TEXT");
        }
        if (request.type() == QuestionType.SINGLE && correctCount != 1) {
            throw badRequest("Питання SINGLE має рівно 1 правильну відповідь");
        }
        if (request.type() == QuestionType.MULTIPLE && correctCount < 1) {
            throw badRequest("Питання MULTIPLE має хоча б 1 правильну відповідь");
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}