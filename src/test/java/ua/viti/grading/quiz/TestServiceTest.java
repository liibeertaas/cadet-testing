package ua.viti.grading.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ua.viti.grading.answer.Answer;
import ua.viti.grading.answer.AnswerRepository;
import ua.viti.grading.answer.dto.CreateAnswerRequest;
import ua.viti.grading.lesson.Lesson;
import ua.viti.grading.lesson.LessonRepository;
import ua.viti.grading.question.Question;
import ua.viti.grading.question.QuestionService;
import ua.viti.grading.question.QuestionType;
import ua.viti.grading.question.dto.CreateQuestionRequest;
import ua.viti.grading.quiz.dto.CreateTestRequest;
import ua.viti.grading.quiz.dto.TestResponse;
import ua.viti.grading.quiz.dto.UpdateTestRequest;

/** Юніт-тест TestService: репозиторії й QuestionService підмінені моками, бази немає. */
@ExtendWith(MockitoExtension.class)
class TestServiceTest {

    @Mock LessonRepository lessons;
    @Mock TestRepository tests;
    @Mock AnswerRepository answers;
    @Mock QuestionService questionService;

    @InjectMocks TestService service;

    private static CreateQuestionRequest oneQuestion() {
        return new CreateQuestionRequest(QuestionType.SINGLE, "2 + 2 = ?", List.of(
                new CreateAnswerRequest("3", false),
                new CreateAnswerRequest("4", true)));
    }

    // ---------- Операція 1: створення ----------

    @Test
    void createTestTakesNameAndMaxMarkFromLessonWhenMissing() {
        // given
        when(lessons.findById(1L)).thenReturn(Optional.of(new Lesson("Протокол SSH", 10)));
        when(questionService.newQuestion(any(), any()))
                .thenAnswer(inv -> new Question(inv.getArgument(0), QuestionType.SINGLE, "2 + 2 = ?"));
        when(tests.save(any(TestEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        // when
        TestResponse result = service.createTest(1L, 42L,
                new CreateTestRequest(null, null, List.of(oneQuestion())));

        // then
        assertThat(result.name()).isEqualTo("Протокол SSH");
        assertThat(result.maxMark()).isEqualTo(10);
        assertThat(result.userId()).isEqualTo(42L);
        assertThat(result.lessonId()).isEqualTo(1L);
        assertThat(result.questions()).hasSize(1);
    }

    @Test
    void createTestKeepsOwnNameAndMaxMark() {
        when(lessons.findById(1L)).thenReturn(Optional.of(new Lesson("Протокол SSH", 10)));
        when(questionService.newQuestion(any(), any()))
                .thenAnswer(inv -> new Question(inv.getArgument(0), QuestionType.SINGLE, "2 + 2 = ?"));
        when(tests.save(any(TestEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        TestResponse result = service.createTest(1L, 42L,
                new CreateTestRequest("Контрольна", 7, List.of(oneQuestion())));

        assertThat(result.name()).isEqualTo("Контрольна");
        assertThat(result.maxMark()).isEqualTo(7);
    }

    @Test
    void createTestFailsWith404WhenLessonDoesNotExist() {
        when(lessons.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createTest(99L, 42L,
                new CreateTestRequest("Тест", 5, List.of(oneQuestion()))))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        verify(tests, never()).save(any());
    }

    @Test
    void createTestRejectsBlankName() {
        when(lessons.findById(1L)).thenReturn(Optional.of(new Lesson("Протокол SSH", 10)));

        assertThatThrownBy(() -> service.createTest(1L, 42L,
                new CreateTestRequest("  ", 5, List.of(oneQuestion()))))
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verify(tests, never()).save(any());
    }

    // ---------- Операція 2: PATCH ----------

    @Test
    void patchTestChangesOnlyPassedFieldsAndTouchesDate() {
        TestEntity test = new TestEntity(1L, 42L, "Тест", 5);
        when(tests.findByIdAndLessonId(7L, 1L)).thenReturn(Optional.of(test));

        TestResponse result = service.patchTest(1L, 7L, new UpdateTestRequest(null, 12));

        assertThat(result.name()).isEqualTo("Тест");
        assertThat(result.maxMark()).isEqualTo(12);
        assertThat(result.dateChanged()).isNotNull();
    }

    @Test
    void patchTestRejectsBlankName() {
        when(tests.findByIdAndLessonId(7L, 1L))
                .thenReturn(Optional.of(new TestEntity(1L, 42L, "Тест", 5)));

        assertThatThrownBy(() -> service.patchTest(1L, 7L, new UpdateTestRequest("   ", null)))
                .hasMessageContaining("порожньою");
    }

    @Test
    void patchTestOfAnotherLessonGives404() {
        when(tests.findByIdAndLessonId(7L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.patchTest(2L, 7L, new UpdateTestRequest("Нова", null)))
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    // ---------- Операція 3: DELETE ----------

    @Test
    void deleteTestFailsWith409WhenTestAlreadyTaken() {
        TestEntity test = new TestEntity(1L, 42L, "Тест", 5);
        when(tests.findByIdAndLessonId(7L, 1L)).thenReturn(Optional.of(test));
        when(tests.hasResults(7L)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteTest(1L, 7L))
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        verify(tests, never()).delete(any());
    }

    @Test
    void deleteTestRemovesTestAndItsAnswers() {
        TestEntity test = new TestEntity(1L, 42L, "Тест", 5);
        Question question = new Question(test, QuestionType.SINGLE, "2 + 2 = ?");
        Answer wrong = new Answer("3", false);
        Answer right = new Answer("4", true);
        question.addAnswer(wrong);
        question.addAnswer(right);
        test.addQuestion(question);
        when(tests.findByIdAndLessonId(7L, 1L)).thenReturn(Optional.of(test));
        when(tests.hasResults(7L)).thenReturn(false);

        service.deleteTest(1L, 7L);

        verify(tests).delete(test);
        verify(answers).deleteAll(List.of(wrong, right));
    }
}
