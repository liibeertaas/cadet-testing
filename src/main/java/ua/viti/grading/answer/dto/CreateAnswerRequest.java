package ua.viti.grading.answer.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/** Варіант відповіді в запиті. isCorrect не передали — вважаємо false. */
public record CreateAnswerRequest(
        @NotBlank String textAnswer,
        @JsonProperty("isCorrect") Boolean isCorrect
) {
    public boolean correct() {
        return Boolean.TRUE.equals(isCorrect);
    }
}
