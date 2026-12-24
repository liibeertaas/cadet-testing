package ua.viti.grading.question;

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

/** Інтеграційний тест операцій 4–6: питання всередині тесту. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class QuestionControllerIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private static final String VALID_TEST = """
            {
              "name": "Маршрутизація",
              "questions": [
                { "type": "SINGLE", "textQuestion": "2 + 2 = ?",
                  "answers": [ { "textAnswer": "3", "isCorrect": false },
                               { "textAnswer": "4", "isCorrect": true } ] }
              ]
            }
            """;

    private static final String MULTIPLE_QUESTION = """
            { "type": "MULTIPLE", "textQuestion": "Які протоколи маршрутизації?",
              "answers": [ { "textAnswer": "OSPF", "isCorrect": true },
                           { "textAnswer": "RIP", "isCorrect": true },
                           { "textAnswer": "HTTP", "isCorrect": false } ] }
            """;

    long lessonId;
    long testId;
    long questionId;

    /** Перед кожним тестом: тест з одним SINGLE-питанням. */
    @BeforeEach
    void createTest() throws Exception {
        lessonId = jdbc.queryForObject("SELECT MIN(id) FROM lessons", Long.class);
        String body = mvc.perform(post("/lessons/{l}/tests", lessonId)
                        .header("X-User-Id", 42)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TEST))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        testId = ((Number) JsonPath.read(body, "$.id")).longValue();
        questionId = ((Number) JsonPath.read(body, "$.questions[0].id")).longValue();
    }

    private String url() {
        return "/lessons/" + lessonId + "/tests/" + testId + "/questions";
    }

    private long createMultiple() throws Exception {
        String body = mvc.perform(post(url())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MULTIPLE_QUESTION))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    // ---------- Операція 6: POST ----------

    @Test
    void createQuestionGives201AndAppearsInTest() throws Exception {
        mvc.perform(post(url())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MULTIPLE_QUESTION))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("MULTIPLE"))
                .andExpect(jsonPath("$.answers", hasSize(3)));

        mvc.perform(get("/lessons/{l}/tests/{t}", lessonId, testId))
                .andExpect(jsonPath("$.questions", hasSize(2)))
                .andExpect(jsonPath("$.dateChanged").isNotEmpty());
    }

    @Test
    void createSingleWithTwoCorrectGives400() throws Exception {
        mvc.perform(post(url())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MULTIPLE_QUESTION.replace("MULTIPLE", "SINGLE")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createWithoutTypeGives400() throws Exception {
        mvc.perform(post(url())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"textQuestion\": \"Без типу\", \"answers\": [] }"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createInTestOfAnotherLessonGives404() throws Exception {
        mvc.perform(post("/lessons/{l}/tests/{t}/questions", 999_999, testId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MULTIPLE_QUESTION))
                .andExpect(status().isNotFound());
    }

    // ---------- Операція 5: PATCH ----------

    @Test
    void patchTextGives200() throws Exception {
        mvc.perform(patch(url() + "/" + questionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"textQuestion\": \"3 + 3 = ?\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.textQuestion").value("3 + 3 = ?"))
                .andExpect(jsonPath("$.type").value("SINGLE"));
    }

    @Test
    void patchSingleToMultipleIsAllowed() throws Exception {
        mvc.perform(patch(url() + "/" + questionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"type\": \"MULTIPLE\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("MULTIPLE"));
    }

    @Test
    void patchMultipleWithTwoCorrectToSingleGives400() throws Exception {
        long multipleId = createMultiple();

        mvc.perform(patch(url() + "/" + multipleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"type\": \"SINGLE\" }"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchQuestionOfAnotherTestGives404() throws Exception {
        long otherTestId = ((Number) JsonPath.read(mvc.perform(post("/lessons/{l}/tests", lessonId)
                        .header("X-User-Id", 42)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TEST))
                .andReturn().getResponse().getContentAsString(), "$.id")).longValue();

        // питання першого тесту, але шлях другого
        mvc.perform(patch("/lessons/{l}/tests/{t}/questions/{q}", lessonId, otherTestId, questionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"textQuestion\": \"Чуже\" }"))
                .andExpect(status().isNotFound());
    }

    // ---------- Операція 4: DELETE ----------

    @Test
    void deleteQuestionRemovesItAndItsAnswers() throws Exception {
        Integer answersBefore = jdbc.queryForObject("SELECT COUNT(*) FROM answers", Integer.class);

        mvc.perform(delete(url() + "/" + questionId))
                .andExpect(status().isNoContent());
        em.flush();

        Integer answersAfter = jdbc.queryForObject("SELECT COUNT(*) FROM answers", Integer.class);
        Integer links = jdbc.queryForObject(
                "SELECT COUNT(*) FROM question_answer WHERE question_id = ?", Integer.class, questionId);
        assertThat(answersBefore - answersAfter).isEqualTo(2);  // відповіді не «воскресли»
        assertThat(links).isZero();

        mvc.perform(get("/lessons/{l}/tests/{t}", lessonId, testId))
                .andExpect(jsonPath("$.questions", hasSize(0)));
    }

    @Test
    void deleteMissingQuestionGives404() throws Exception {
        mvc.perform(delete(url() + "/999999"))
                .andExpect(status().isNotFound());
    }
}
