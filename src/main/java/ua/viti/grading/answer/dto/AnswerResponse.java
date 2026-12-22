package ua.viti.grading.answer.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ua.viti.grading.answer.Answer;

/** Відповідь для офіцера: разом з isCorrect. Курсанту потрібен окремий DTO без нього. */
public record AnswerResponse(
        Long id,
        String textAnswer,
        @JsonProperty("isCorrect") boolean isCorrect
) {
    public static AnswerResponse from(Answer answer) {
        return new AnswerResponse(answer.getId(), answer.getTextAnswer(), answer.isCorrect());
    }
}
