package ua.viti.grading.question.dto;

import ua.viti.grading.answer.dto.AnswerResponse;
import ua.viti.grading.question.Question;
import ua.viti.grading.question.QuestionType;

import java.util.List;

public record QuestionResponse(
        Long id,
        QuestionType type,
        String textQuestion,
        List<AnswerResponse> answers
) {
    public static QuestionResponse from(Question question) {
        return new QuestionResponse(
                question.getId(),
                question.getQuestionType(),
                question.getTextQuestion(),
                question.getAnswers().stream().map(AnswerResponse::from).toList()
        );
    }
}
