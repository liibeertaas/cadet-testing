package ua.viti.grading.answer.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** PATCH відповіді: усі поля необов'язкові. */
public record UpdateAnswerRequest(
        String textAnswer,
        @JsonProperty("isCorrect") Boolean isCorrect
) {
}
