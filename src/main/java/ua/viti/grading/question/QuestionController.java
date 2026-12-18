package ua.viti.grading.question;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ua.viti.grading.question.dto.CreateQuestionRequest;
import ua.viti.grading.question.dto.QuestionResponse;
import ua.viti.grading.question.dto.UpdateQuestionRequest;

@RestController
@RequestMapping("/lessons/{lessonId}/questions")
public class QuestionController {

    private final QuestionService service;

    public QuestionController(QuestionService service) {
        this.service = service;
    }

    @GetMapping
    public List<QuestionResponse> getQuestions(@PathVariable Long lessonId) {
        return service.getQuestions(lessonId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionResponse createQuestion(@PathVariable Long lessonId,
                                           @Valid @RequestBody CreateQuestionRequest request) {
        return service.createQuestion(lessonId, request);
    }

    @PatchMapping("/{questionId}")
    public QuestionResponse updateQuestion(@PathVariable Long lessonId,
                                           @PathVariable Long questionId,
                                           @Valid @RequestBody UpdateQuestionRequest request) {
        return service.updateQuestion(lessonId, questionId, request);
    }
}