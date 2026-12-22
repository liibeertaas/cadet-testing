package ua.viti.grading.quiz.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import ua.viti.grading.question.dto.CreateQuestionRequest;

import java.util.List;

/**
 * Створення тесту одним запитом.
 * name і maxMark необов'язкові: якщо їх немає, беруться із заняття.
 */
public record CreateTestRequest(
        String name,
        @Positive Integer maxMark,
        @NotEmpty @Valid List<CreateQuestionRequest> questions
) {
}
