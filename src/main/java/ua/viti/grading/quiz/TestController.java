package ua.viti.grading.quiz;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ua.viti.grading.quiz.dto.CreateTestRequest;
import ua.viti.grading.quiz.dto.TestResponse;
import ua.viti.grading.quiz.dto.UpdateTestRequest;

@RestController
@RequestMapping("/lessons/{lessonId}/tests")
public class TestController {

    private final TestService service;

    public TestController(TestService service) {
        this.service = service;
    }

    @GetMapping("/{testId}")
    public TestResponse getTest(@PathVariable Long lessonId, @PathVariable Long testId) {
        return service.getTest(lessonId, testId);
    }

    /** Автентифікації поки немає, тому офіцер передає свій id заголовком X-User-Id. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TestResponse createTest(@PathVariable Long lessonId,
                                   @RequestHeader("X-User-Id") Long userId,
                                   @Valid @RequestBody CreateTestRequest request) {
        return service.createTest(lessonId, userId, request);
    }

    @PatchMapping("/{testId}")
    public TestResponse patchTest(@PathVariable Long lessonId,
                                  @PathVariable Long testId,
                                  @Valid @RequestBody UpdateTestRequest request) {
        return service.patchTest(lessonId, testId, request);
    }

    @DeleteMapping("/{testId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTest(@PathVariable Long lessonId, @PathVariable Long testId) {
        service.deleteTest(lessonId, testId);
    }
}
