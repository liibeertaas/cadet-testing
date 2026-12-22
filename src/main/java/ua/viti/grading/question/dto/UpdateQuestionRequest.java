package ua.viti.grading.question.dto;

import ua.viti.grading.question.QuestionType;

/** PATCH питання: усі поля необов'язкові. Відповіді редагуються своїми ендпоінтами. */
public record UpdateQuestionRequest(
        QuestionType type,
        String textQuestion
) {
}
