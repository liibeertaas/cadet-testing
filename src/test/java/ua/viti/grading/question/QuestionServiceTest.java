package ua.viti.grading.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import ua.viti.grading.question.dto.CreateQuestionRequest;
import ua.viti.grading.question.dto.QuestionResponse;
import ua.viti.grading.question.dto.UpdateQuestionRequest;
import ua.viti.grading.quiz.TestEntity;
import ua.viti.grading.quiz.TestRepository;

/** Юніт-тест QuestionService: репозиторії підмінені моками, бази немає. */
@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock TestRepository tests;
    @Mock QuestionRepository questions;
    @Mock AnswerRepository answers;

    @InjectMocks QuestionService service;

    private static CreateQuestionRequest request(QuestionType type, boolean... correct) {
        List<CreateAnswerRequest> list = new java.util.ArrayList<>();
        for (int i = 0; i < correct.length; i++) {
            list.add(new CreateAnswerRequest("Відповідь " + (i + 1), correct[i]));
        }
        return new CreateQuestionRequest(type, "Питання?", list);
    }

    /** Питання з відповідями, зібране вручну, ніби його прочитали з бази. */
    private static Question question(QuestionType type, boolean... correct) {
        TestEntity test = new TestEntity(1L, 42L, "Тест", 5);
        Question q = new Question(test, type, "Питання?");
        for (int i = 0; i < correct.length; i++) {
            q.addAnswer(new Answer("Відповідь " + (i + 1), correct[i]));
        }
        test.addQuestion(q);
        return q;
    }

    private static HttpStatus statusOf(Throwable e) {
        return HttpStatus.valueOf(((ResponseStatusException) e).getStatusCode().value());
    }

    // ---------- findQuestion ----------

    @Test
    void findQuestionGives404WhenChainDoesNotMatch() {
        when(questions.findByIdAndTestIdAndTestLessonId(3L, 7L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findQuestion(1L, 7L, 3L))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ---------- newQuestion ----------

    @Test
    void newQuestionBuildsQuestionWithAnswersWithoutSaving() {
        TestEntity test = new TestEntity(1L, 42L, "Тест", 5);

        Question q = service.newQuestion(test, request(QuestionType.MULTIPLE, true, true, false));

        assertThat(q.getTest()).isSameAs(test);
        assertThat(q.getQuestionType()).isEqualTo(QuestionType.MULTIPLE);
        assertThat(q.getAnswers()).extracting(Answer::isCorrect).containsExactly(true, true, false);
        verifyNoInteractions(questions, answers);
    }

    @Test
    void newQuestionRejectsSingleWithTwoCorrect() {
        TestEntity test = new TestEntity(1L, 42L, "Тест", 5);

        assertThatThrownBy(() -> service.newQuestion(test, request(QuestionType.SINGLE, true, true)))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    // ---------- Операція 6: створення ----------

    @Test
    void createQuestionAddsQuestionToTestAndTouchesIt() {
        TestEntity test = new TestEntity(1L, 42L, "Тест", 5);
        when(tests.findByIdAndLessonId(7L, 1L)).thenReturn(Optional.of(test));
        when(questions.save(any(Question.class))).thenAnswer(inv -> inv.getArgument(0));

        QuestionResponse result = service.createQuestion(1L, 7L, request(QuestionType.SINGLE, false, true));

        assertThat(result.type()).isEqualTo(QuestionType.SINGLE);
        assertThat(result.answers()).hasSize(2);
        assertThat(test.getQuestions()).hasSize(1);
        assertThat(test.getDateChanged()).isNotNull();
    }

    @Test
    void createQuestionGives404WhenTestNotInLesson() {
        when(tests.findByIdAndLessonId(7L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createQuestion(2L, 7L, request(QuestionType.SINGLE, false, true)))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.NOT_FOUND));

        verify(questions, never()).save(any());
    }

    @Test
    void createQuestionWithBrokenRulesIsNotSaved() {
        TestEntity test = new TestEntity(1L, 42L, "Тест", 5);
        when(tests.findByIdAndLessonId(7L, 1L)).thenReturn(Optional.of(test));

        assertThatThrownBy(() -> service.createQuestion(1L, 7L, request(QuestionType.TEXT, false)))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(questions, never()).save(any());
        assertThat(test.getQuestions()).isEmpty();
    }

    // ---------- Операція 5: PATCH ----------

    @Test
    void patchQuestionChangesText() {
        Question q = question(QuestionType.SINGLE, false, true);
        when(questions.findByIdAndTestIdAndTestLessonId(3L, 7L, 1L)).thenReturn(Optional.of(q));

        QuestionResponse result = service.patchQuestion(1L, 7L, 3L, new UpdateQuestionRequest(null, "Новий текст"));

        assertThat(result.textQuestion()).isEqualTo("Новий текст");
        assertThat(q.getTest().getDateChanged()).isNotNull();
    }

    @Test
    void patchQuestionRejectsBlankText() {
        Question q = question(QuestionType.SINGLE, false, true);
        when(questions.findByIdAndTestIdAndTestLessonId(3L, 7L, 1L)).thenReturn(Optional.of(q));

        assertThatThrownBy(() -> service.patchQuestion(1L, 7L, 3L, new UpdateQuestionRequest(null, " ")))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void patchQuestionAllowsTypeThatFitsAnswers() {
        Question q = question(QuestionType.SINGLE, false, true);
        when(questions.findByIdAndTestIdAndTestLessonId(3L, 7L, 1L)).thenReturn(Optional.of(q));

        service.patchQuestion(1L, 7L, 3L, new UpdateQuestionRequest(QuestionType.MULTIPLE, null));

        assertThat(q.getQuestionType()).isEqualTo(QuestionType.MULTIPLE);
    }

    @Test
    void patchQuestionRejectsTypeThatDoesNotFitAnswers() {
        Question q = question(QuestionType.MULTIPLE, true, true);
        when(questions.findByIdAndTestIdAndTestLessonId(3L, 7L, 1L)).thenReturn(Optional.of(q));

        assertThatThrownBy(() -> service.patchQuestion(1L, 7L, 3L,
                new UpdateQuestionRequest(QuestionType.SINGLE, null)))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThat(q.getQuestionType()).isEqualTo(QuestionType.MULTIPLE);
    }

    // ---------- Операція 4: DELETE ----------

    @Test
    void deleteQuestionDetachesAndDeletesAnswersThenRemovesQuestion() {
        Question q = question(QuestionType.SINGLE, false, true);
        List<Answer> oldAnswers = List.copyOf(q.getAnswers());
        TestEntity test = q.getTest();
        when(questions.findByIdAndTestIdAndTestLessonId(3L, 7L, 1L)).thenReturn(Optional.of(q));

        service.deleteQuestion(1L, 7L, 3L);

        verify(answers).deleteAll(oldAnswers);
        assertThat(q.getAnswers()).isEmpty();        // інакше cascade PERSIST «воскресить» відповіді
        assertThat(test.getQuestions()).isEmpty();   // orphanRemoval видалить питання
        assertThat(test.getDateChanged()).isNotNull();
    }
}
