package ua.viti.grading.question.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ua.viti.grading.answer.dto.CreateAnswerRequest;
import ua.viti.grading.question.QuestionType;

import java.util.List;

/** Питання разом з відповідями: для POST тесту й POST питання. */
public record CreateQuestionRequest(
        @NotNull QuestionType type,
        @NotBlank String textQuestion,
        @NotNull @Valid List<CreateAnswerRequest> answers
) {
}
