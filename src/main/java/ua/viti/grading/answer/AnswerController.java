package ua.viti.grading.answer;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ua.viti.grading.answer.dto.AnswerResponse;
import ua.viti.grading.answer.dto.CreateAnswerRequest;
import ua.viti.grading.answer.dto.UpdateAnswerRequest;

@RestController
@RequestMapping("/lessons/{lessonId}/tests/{testId}/questions/{questionId}/answers")
public class AnswerController {

    private final AnswerService service;

    public AnswerController(AnswerService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnswerResponse createAnswer(@PathVariable Long lessonId,
                                       @PathVariable Long testId,
                                       @PathVariable Long questionId,
                                       @Valid @RequestBody CreateAnswerRequest request) {
        return service.createAnswer(lessonId, testId, questionId, request);
    }

    @PatchMapping("/{answerId}")
    public AnswerResponse patchAnswer(@PathVariable Long lessonId,
                                      @PathVariable Long testId,
                                      @PathVariable Long questionId,
                                      @PathVariable Long answerId,
                                      @Valid @RequestBody UpdateAnswerRequest request) {
        return service.patchAnswer(lessonId, testId, questionId, answerId, request);
    }

    @DeleteMapping("/{answerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAnswer(@PathVariable Long lessonId,
                             @PathVariable Long testId,
                             @PathVariable Long questionId,
                             @PathVariable Long answerId) {
        service.deleteAnswer(lessonId, testId, questionId, answerId);
    }
}
