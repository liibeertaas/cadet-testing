package ua.viti.grading.question.dto;

import jakarta.validation.constraints.Positive;

public record UpdateQuestionRequest(
        String text,
        @Positive Integer points,
        String correctText
) {
}
