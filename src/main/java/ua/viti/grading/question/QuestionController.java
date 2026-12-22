package ua.viti.grading.question;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ua.viti.grading.question.dto.CreateQuestionRequest;
import ua.viti.grading.question.dto.QuestionResponse;
import ua.viti.grading.question.dto.UpdateQuestionRequest;

@RestController
@RequestMapping("/lessons/{lessonId}/tests/{testId}/questions")
public class QuestionController {

    private final QuestionService service;

    public QuestionController(QuestionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionResponse createQuestion(@PathVariable Long lessonId,
                                           @PathVariable Long testId,
                                           @Valid @RequestBody CreateQuestionRequest request) {
        return service.createQuestion(lessonId, testId, request);
    }

    @PatchMapping("/{questionId}")
    public QuestionResponse patchQuestion(@PathVariable Long lessonId,
                                          @PathVariable Long testId,
                                          @PathVariable Long questionId,
                                          @Valid @RequestBody UpdateQuestionRequest request) {
        return service.patchQuestion(lessonId, testId, questionId, request);
    }

    @DeleteMapping("/{questionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuestion(@PathVariable Long lessonId,
                               @PathVariable Long testId,
                               @PathVariable Long questionId) {
        service.deleteQuestion(lessonId, testId, questionId);
    }
}
