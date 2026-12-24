package ua.viti.grading.answer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import ua.viti.grading.answer.dto.AnswerResponse;
import ua.viti.grading.answer.dto.CreateAnswerRequest;
import ua.viti.grading.answer.dto.UpdateAnswerRequest;
import ua.viti.grading.question.Question;
import ua.viti.grading.question.QuestionService;
import ua.viti.grading.question.QuestionType;
import ua.viti.grading.quiz.TestEntity;

/** Юніт-тест AnswerService: QuestionService і репозиторій підмінені моками. */
@ExtendWith(MockitoExtension.class)
class AnswerServiceTest {

    @Mock QuestionService questionService;
    @Mock AnswerRepository answers;

    @InjectMocks AnswerService service;

    /**
     * Питання з відповідями id = 10, 11, 12 ...
     * id виставляємо через ReflectionTestUtils: у new Answer(...) id == null,
     * а сервіс шукає відповідь саме за id.
     */
    private Question questionInRepo(QuestionType type, boolean... correct) {
        TestEntity test = new TestEntity(1L, 42L, "Тест", 5);
        Question q = new Question(test, type, "Питання?");
        for (int i = 0; i < correct.length; i++) {
            Answer a = new Answer("Відповідь " + (i + 1), correct[i]);
            ReflectionTestUtils.setField(a, "id", 10L + i);
            q.addAnswer(a);
        }
        test.addQuestion(q);
        when(questionService.findQuestion(1L, 7L, 3L)).thenReturn(q);
        return q;
    }

    private static HttpStatus statusOf(Throwable e) {
        return HttpStatus.valueOf(((ResponseStatusException) e).getStatusCode().value());
    }

    private static List<Boolean> flags(Question q) {
        return q.getAnswers().stream().map(Answer::isCorrect).toList();
    }

    // ---------- Операція 8: створення ----------

    @Test
    void createAnswerAddsWrongAnswerToSingle() {
        Question q = questionInRepo(QuestionType.SINGLE, false, true);
        when(answers.save(any(Answer.class))).thenAnswer(inv -> inv.getArgument(0));

        AnswerResponse result = service.createAnswer(1L, 7L, 3L, new CreateAnswerRequest("5", false));

        assertThat(result.textAnswer()).isEqualTo("5");
        assertThat(q.getAnswers()).hasSize(3);
        assertThat(q.getTest().getDateChanged()).isNotNull();
    }

    @Test
    void createAnswerRejectsSecondCorrectInSingle() {
        Question q = questionInRepo(QuestionType.SINGLE, false, true);

        assertThatThrownBy(() -> service.createAnswer(1L, 7L, 3L, new CreateAnswerRequest("5", true)))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(answers, never()).save(any());
        assertThat(q.getAnswers()).hasSize(2);
    }

    @Test
    void createAnswerWithoutIsCorrectIsWrongAnswer() {
        questionInRepo(QuestionType.MULTIPLE, true, false);
        when(answers.save(any(Answer.class))).thenAnswer(inv -> inv.getArgument(0));

        AnswerResponse result = service.createAnswer(1L, 7L, 3L, new CreateAnswerRequest("5", null));

        assertThat(result.isCorrect()).isFalse();
    }

    // ---------- Операція 9: PATCH ----------

    @Test
    void patchAnswerChangesText() {
        Question q = questionInRepo(QuestionType.SINGLE, false, true);

        AnswerResponse result = service.patchAnswer(1L, 7L, 3L, 10L, new UpdateAnswerRequest("Три", null));

        assertThat(result.textAnswer()).isEqualTo("Три");
        assertThat(flags(q)).containsExactly(false, true);
    }

    @Test
    void patchAnswerInSingleMovesCorrectMark() {
        Question q = questionInRepo(QuestionType.SINGLE, false, true);

        service.patchAnswer(1L, 7L, 3L, 10L, new UpdateAnswerRequest(null, true));

        assertThat(flags(q)).containsExactly(true, false);
    }

    @Test
    void patchAnswerInMultipleAddsSecondCorrect() {
        Question q = questionInRepo(QuestionType.MULTIPLE, true, false);

        service.patchAnswer(1L, 7L, 3L, 11L, new UpdateAnswerRequest(null, true));

        assertThat(flags(q)).containsExactly(true, true);
    }

    @Test
    void patchAnswerRejectsUncheckingLastCorrect() {
        Question q = questionInRepo(QuestionType.SINGLE, false, true);

        assertThatThrownBy(() -> service.patchAnswer(1L, 7L, 3L, 11L, new UpdateAnswerRequest(null, false)))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThat(flags(q)).containsExactly(false, true);
    }

    @Test
    void patchAnswerRejectsBlankText() {
        questionInRepo(QuestionType.SINGLE, false, true);

        assertThatThrownBy(() -> service.patchAnswer(1L, 7L, 3L, 10L, new UpdateAnswerRequest("  ", null)))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void patchAnswerOfAnotherQuestionGives404() {
        questionInRepo(QuestionType.SINGLE, false, true);

        assertThatThrownBy(() -> service.patchAnswer(1L, 7L, 3L, 999L, new UpdateAnswerRequest("x", null)))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ---------- Операція 7: DELETE ----------

    @Test
    void deleteAnswerRemovesItWhenQuestionStaysValid() {
        Question q = questionInRepo(QuestionType.SINGLE, false, true, false);
        Answer toDelete = q.getAnswers().iterator().next();

        service.deleteAnswer(1L, 7L, 3L, 10L);

        verify(answers).delete(toDelete);
        assertThat(q.getAnswers()).hasSize(2).doesNotContain(toDelete);
        assertThat(q.getTest().getDateChanged()).isNotNull();
    }

    @Test
    void deleteAnswerRejectsWhenSingleWouldHaveOneAnswer() {
        Question q = questionInRepo(QuestionType.SINGLE, false, true);

        assertThatThrownBy(() -> service.deleteAnswer(1L, 7L, 3L, 10L))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(answers, never()).delete(any());
        assertThat(q.getAnswers()).hasSize(2);
    }

    @Test
    void deleteAnswerRejectsRemovingOnlyReferenceOfText() {
        questionInRepo(QuestionType.TEXT, true);

        assertThatThrownBy(() -> service.deleteAnswer(1L, 7L, 3L, 10L))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(answers, never()).delete(any());
    }

    @Test
    void deleteAnswerOfAnotherQuestionGives404() {
        questionInRepo(QuestionType.SINGLE, false, true);

        assertThatThrownBy(() -> service.deleteAnswer(1L, 7L, 3L, 999L))
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
