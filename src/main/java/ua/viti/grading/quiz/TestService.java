package ua.viti.grading.quiz;

import static ua.viti.grading.common.ApiErrors.badRequest;
import static ua.viti.grading.common.ApiErrors.conflict;
import static ua.viti.grading.common.ApiErrors.notFound;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.viti.grading.answer.Answer;
import ua.viti.grading.answer.AnswerRepository;
import ua.viti.grading.lesson.Lesson;
import ua.viti.grading.lesson.LessonRepository;
import ua.viti.grading.question.Question;
import ua.viti.grading.question.QuestionService;
import ua.viti.grading.question.dto.CreateQuestionRequest;
import ua.viti.grading.quiz.dto.CreateTestRequest;
import ua.viti.grading.quiz.dto.TestResponse;
import ua.viti.grading.quiz.dto.UpdateTestRequest;

import java.util.ArrayList;
import java.util.List;

@Service
public class TestService {
    private final LessonRepository lessons;
    private final TestRepository tests;
    private final AnswerRepository answers;
    private final QuestionService questionService;

    public TestService(LessonRepository lessons, TestRepository tests,
                       AnswerRepository answers, QuestionService questionService) {
        this.lessons = lessons;
        this.tests = tests;
        this.answers = answers;
        this.questionService = questionService;
    }

    /** Пошук тесту з перевіркою, що він належить заняттю. Інакше 404. */
    public TestEntity findTest(Long lessonId, Long testId) {
        return tests.findByIdAndLessonId(testId, lessonId)
                .orElseThrow(() -> notFound("Тест не знайдено"));
    }

    @Transactional(readOnly = true)
    public TestResponse getTest(Long lessonId, Long testId) {
        return TestResponse.from(findTest(lessonId, testId));
    }

    /** Операція 1. INSERT у tests, questions, answers, question_answer. */
    @Transactional
    public TestResponse createTest(Long lessonId, Long userId, CreateTestRequest request) {
        Lesson lesson = lessons.findById(lessonId)
                .orElseThrow(() -> notFound("Заняття не знайдено"));

        String name = request.name() != null ? request.name() : lesson.getTopic();
        if (name.isBlank()) {
            throw badRequest("Назва тесту не може бути порожньою");
        }
        Integer maxMark = request.maxMark() != null ? request.maxMark() : lesson.getMaxMark();

        TestEntity test = new TestEntity(lessonId, userId, name, maxMark);
        for (CreateQuestionRequest q : request.questions()) {
            // newQuestion перевіряє правила типу; з помилкою транзакція відкотиться
            test.addQuestion(questionService.newQuestion(test, q));
        }

        // cascade: tests -> questions -> answers (+ рядки question_answer)
        return TestResponse.from(tests.save(test));
    }

    /** Операція 2. Змінюються лише поля tests. Зберігає dirty checking. */
    @Transactional
    public TestResponse patchTest(Long lessonId, Long testId, UpdateTestRequest request) {
        TestEntity test = findTest(lessonId, testId);

        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw badRequest("Назва тесту не може бути порожньою");
            }
            test.setName(request.name());
        }
        if (request.maxMark() != null) {
            test.setMaxMark(request.maxMark());
        }
        test.touch();
        return TestResponse.from(test);
    }

    /** Операція 3. Тільки якщо тест ще ніхто не проходив, інакше 409. */
    @Transactional
    public void deleteTest(Long lessonId, Long testId) {
        TestEntity test = findTest(lessonId, testId);
        if (tests.hasResults(testId)) {
            throw conflict("Тест уже проходили, видалити його не можна");
        }

        // ID відповідей треба зібрати ДО видалення: каскад до answers не дійде
        List<Answer> orphanAnswers = new ArrayList<>();
        for (Question question : test.getQuestions()) {
            orphanAnswers.addAll(question.getAnswers());
        }

        tests.delete(test);              // questions і question_answer підуть разом
        answers.deleteAll(orphanAnswers);
    }
}
