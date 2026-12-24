package ua.viti.grading.quiz;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ua.viti.grading.common.ApiErrors;
import ua.viti.grading.quiz.dto.TestResponse;

/** Зріз web-шару: лише TestController, сервіс підмінений, бази немає. */
@WebMvcTest(TestController.class)
class TestControllerWebMvcTest {

    @Autowired MockMvc mvc;
    @MockitoBean TestService service;

    @Test
    void getReturnsJsonFromService() throws Exception {
        when(service.getTest(1L, 7L)).thenReturn(
                new TestResponse(7L, 1L, 42L, "Тест", 5, null, null, List.of()));

        mvc.perform(get("/lessons/1/tests/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.name").value("Тест"));
    }

    @Test
    void serviceNotFoundBecomes404() throws Exception {
        when(service.getTest(eq(1L), any())).thenThrow(ApiErrors.notFound("Тест не знайдено"));

        mvc.perform(get("/lessons/1/tests/999")).andExpect(status().isNotFound());
    }

    @Test
    void missingUserHeaderGives400AndServiceIsNotCalled() throws Exception {
        mvc.perform(post("/lessons/1/tests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"questions\": [] }"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void negativeMaxMarkInPatchIsRejectedBeforeService() throws Exception {
        mvc.perform(patch("/lessons/1/tests/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"maxMark\": -1 }"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void nonNumericIdGives400() throws Exception {
        mvc.perform(get("/lessons/abc/tests/7")).andExpect(status().isBadRequest());
    }
}
