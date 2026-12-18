package ua.viti.grading.question.dto;

import java.util.ArrayList;
import java.util.List;
import ua.viti.grading.question.AnswerOption;
import ua.viti.grading.question.Question;
import ua.viti.grading.question.QuestionType;

public record QuestionResponse(
        Long id,
        String text,
        QuestionType type,
        int points,
        List<OptionResponse> options
) {
    public static QuestionResponse from(Question question) {
        List<OptionResponse> optionResponses = new ArrayList<>();
        for (AnswerOption option : question.getOptions()) {
            optionResponses.add(new OptionResponse(option.getId(), option.getText()));
        }
        return new QuestionResponse(
                question.getId(),
                question.getText(),
                question.getType(),
                question.getPoints(),
                optionResponses
        );
    };
}
