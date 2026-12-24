package ua.viti.grading.answer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Інтеграційний тест операцій 7–9: відповіді всередині питання. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnswerControllerIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private static final String VALID_TEST = """
            {
              "name": "Маршрутизація",
              "questions": [
                { "type": "SINGLE", "textQuestion": "2 + 2 = ?",
                  "answers": [ { "textAnswer": "3", "isCorrect": false },
                               { "textAnswer": "4", "isCorrect": true } ] },
                { "type": "SINGLE", "textQuestion": "3 + 3 = ?",
                  "answers": [ { "textAnswer": "6", "isCorrect": true },
                               { "textAnswer": "7", "isCorrect": false } ] }
              ]
            }
            """;

    long lessonId;
    long testId;
    long questionId;
    long wrongId;      // "3"
    long correctId;    // "4"
    long otherAnswerId; // відповідь другого питання

    /** Перед кожним тестом: тест із двома SINGLE-питаннями. Працюємо з першим. */
    @BeforeEach
    void createTest() throws Exception {
        lessonId = jdbc.queryForObject("SELECT MIN(id) FROM lessons", Long.class);
        String body = mvc.perform(post("/lessons/{l}/tests", lessonId)
                        .header("X-User-Id", 42)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TEST))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        testId = id(body, "$.id");
        questionId = id(body, "$.questions[0].id");
        wrongId = id(body, "$.questions[0].answers[0].id");
        correctId = id(body, "$.questions[0].answers[1].id");
        otherAnswerId = id(body, "$.questions[1].answers[0].id");
    }

    private static long id(String json, String path) {
        return ((Number) JsonPath.read(json, path)).longValue();
    }

    private String url() {
        return "/lessons/" + lessonId + "/tests/" + testId + "/questions/" + questionId + "/answers";
    }

    private long addWrongAnswer(String text) throws Exception {
        String body = mvc.perform(post(url())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"textAnswer\": \"" + text + "\", \"isCorrect\": false }"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return id(body, "$.id");
    }

    // ---------- Операція 8: POST ----------

    @Test
    void createWrongAnswerGives201() throws Exception {
        mvc.perform(post(url())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"textAnswer\": \"5\" }"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.textAnswer").value("5"))
                .andExpect(jsonPath("$.isCorrect").value(false));

        mvc.perform(get("/lessons/{l}/tests/{t}", lessonId, testId))
                .andExpect(jsonPath("$.questions[0].answers", hasSize(3)));
    }

    @Test
    void createSecondCorrectInSingleGives400() throws Exception {
        mvc.perform(post(url())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"textAnswer\": \"5\", \"isCorrect\": true }"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createBlankAnswerGives400() throws Exception {
        mvc.perform(post(url())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"textAnswer\": \"\" }"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Операція 9: PATCH ----------

    @Test
    void patchTextGives200() throws Exception {
        mvc.perform(patch(url() + "/" + wrongId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"textAnswer\": \"три\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.textAnswer").value("три"))
                .andExpect(jsonPath("$.isCorrect").value(false));
    }

    @Test
    void markingAnotherAnswerCorrectInSingleMovesTheMark() throws Exception {
        mvc.perform(patch(url() + "/" + wrongId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"isCorrect\": true }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isCorrect").value(true));

        mvc.perform(get("/lessons/{l}/tests/{t}", lessonId, testId))
                .andExpect(jsonPath("$.questions[0].answers[0].isCorrect").value(true))
                .andExpect(jsonPath("$.questions[0].answers[1].isCorrect").value(false));
    }

    @Test
    void uncheckingOnlyCorrectGives400() throws Exception {
        mvc.perform(patch(url() + "/" + correctId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"isCorrect\": false }"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchAnswerOfAnotherQuestionGives404() throws Exception {
        mvc.perform(patch(url() + "/" + otherAnswerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"textAnswer\": \"чужа\" }"))
                .andExpect(status().isNotFound());
    }

    // ---------- Операція 7: DELETE ----------

    @Test
    void deleteWrongAnswerGives204WhenQuestionStaysValid() throws Exception {
        long extraId = addWrongAnswer("5");

        mvc.perform(delete(url() + "/" + extraId))
                .andExpect(status().isNoContent());
        em.flush();

        Integer left = jdbc.queryForObject("SELECT COUNT(*) FROM answers WHERE id = ?", Integer.class, extraId);
        assertThat(left).isZero();
    }

    @Test
    void deleteThatLeavesSingleWithOneAnswerGives400() throws Exception {
        mvc.perform(delete(url() + "/" + wrongId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteOnlyCorrectAnswerGives400() throws Exception {
        addWrongAnswer("5");

        mvc.perform(delete(url() + "/" + correctId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteAnswerOfAnotherQuestionGives404() throws Exception {
        mvc.perform(delete(url() + "/" + otherAnswerId))
                .andExpect(status().isNotFound());
    }
}
