package ua.viti.grading.question;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

/** Юніт-тест без Spring і без бази: чиста логіка правил типів питань. */
class QuestionRulesTest {

    @Test
    void singleWithExactlyOneCorrectIsValid() {
        assertThatCode(() -> QuestionRules.validate(QuestionType.SINGLE, List.of(true, false)))
                .doesNotThrowAnyException();
    }

    @Test
    void singleWithTwoCorrectIsRejected() {
        assertThatThrownBy(() -> QuestionRules.validate(QuestionType.SINGLE, List.of(true, true)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("рівно 1 правильну");
    }

    @Test
    void singleWithOneAnswerIsRejected() {
        assertThatThrownBy(() -> QuestionRules.validate(QuestionType.SINGLE, List.of(true)))
                .hasMessageContaining("мінімум 2");
    }

    @Test
    void multipleWithSeveralCorrectIsValid() {
        assertThatCode(() -> QuestionRules.validate(QuestionType.MULTIPLE, List.of(true, true, false)))
                .doesNotThrowAnyException();
    }

    @Test
    void multipleNeedsAtLeastTwoAnswers() {
        assertThatThrownBy(() -> QuestionRules.validate(QuestionType.MULTIPLE, List.of(true)))
                .hasMessageContaining("мінімум 2");
    }

    @Test
    void multipleNeedsAtLeastOneCorrect() {
        assertThatThrownBy(() -> QuestionRules.validate(QuestionType.MULTIPLE, List.of(false, false)))
                .hasMessageContaining("хоча б 1 правильну");
    }

    @Test
    void textWithOneReferenceAnswerIsValid() {
        assertThatCode(() -> QuestionRules.validate(QuestionType.TEXT, List.of(true)))
                .doesNotThrowAnyException();
    }

    @Test
    void textNeedsReferenceAnswer() {
        assertThatThrownBy(() -> QuestionRules.validate(QuestionType.TEXT, List.of(false)))
                .hasMessageContaining("еталон");
    }
}
