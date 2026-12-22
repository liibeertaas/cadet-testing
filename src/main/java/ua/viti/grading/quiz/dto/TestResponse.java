package ua.viti.grading.quiz.dto;

import ua.viti.grading.question.dto.QuestionResponse;
import ua.viti.grading.quiz.TestEntity;

import java.time.LocalDateTime;
import java.util.List;

public record TestResponse(
        Long id,
        Long lessonId,
        Long userId,
        String name,
        Integer maxMark,
        LocalDateTime dateCreation,
        LocalDateTime dateChanged,
        List<QuestionResponse> questions
) {
    public static TestResponse from(TestEntity test) {
        return new TestResponse(
                test.getId(),
                test.getLessonId(),
                test.getUserId(),
                test.getName(),
                test.getMaxMark(),
                test.getDateCreation(),
                test.getDateChanged(),
                test.getQuestions().stream().map(QuestionResponse::from).toList()
        );
    }
}
