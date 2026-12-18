package ua.viti.grading.question.dto;

import jakarta.validation.constraints.NotBlank;

public record OptionRequest(
        @NotBlank String text,
        boolean correct
) {
}
