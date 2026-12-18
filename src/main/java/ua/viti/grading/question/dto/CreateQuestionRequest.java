package ua.viti.grading.question.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

import ua.viti.grading.question.QuestionType;

public record CreateQuestionRequest(
        @NotBlank String text,
        @NotNull QuestionType type,
        @NotNull @Positive Integer points,
        String correctText,
        @Valid List<OptionRequest> options
) {
}
