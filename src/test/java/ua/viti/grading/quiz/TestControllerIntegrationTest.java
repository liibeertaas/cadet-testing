package ua.viti.grading.quiz;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Інтеграційний тест: HTTP → TestController → TestService → репозиторії → PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TestControllerIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private static final String VALID_TEST = """
            {
              "name": "Маршрутизація",
              "maxMark": 5,
              "questions": [
                { "type": "SINGLE", "textQuestion": "2 + 2 = ?",
                  "answers": [ { "textAnswer": "3", "isCorrect": false },
                               { "textAnswer": "4", "isCorrect": true } ] }
              ]
            }
            """;

    private long lessonId() {
        return jdbc.queryForObject("SELECT MIN(id) FROM lessons", Long.class);
    }

    private long createTest(long lessonId) throws Exception {
        String body = mvc.perform(post("/lessons/{l}/tests", lessonId)
                        .header("X-User-Id", 42)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TEST))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    // ---------- Операція 1: POST ----------

    @Test
    void createThenGetReturnsWholeTest() throws Exception {
        long lessonId = lessonId();
        long testId = createTest(lessonId);

        mvc.perform(get("/lessons/{l}/tests/{t}", lessonId, testId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Маршрутизація"))
                .andExpect(jsonPath("$.userId").value(42))
                .andExpect(jsonPath("$.questions", hasSize(1)))
                .andExpect(jsonPath("$.questions[0].answers", hasSize(2)))
                .andExpect(jsonPath("$.questions[0].answers[1].isCorrect").value(true));
    }

    @Test
    void createWithoutNameTakesTopicOfLesson() throws Exception {
        long lessonId = lessonId();
        String topic = jdbc.queryForObject("SELECT topic FROM lessons WHERE id = ?", String.class, lessonId);

        mvc.perform(post("/lessons/{l}/tests", lessonId)
                        .header("X-User-Id", 42)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TEST.replace("\"name\": \"Маршрутизація\",", "")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(topic));
    }

    @Test
    void createWithoutQuestionsGives400() throws Exception {
        mvc.perform(post("/lessons/{l}/tests", lessonId())
                        .header("X-User-Id", 42)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"name\": \"Порожній\", \"questions\": [] }"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createWithoutUserHeaderGives400() throws Exception {
        mvc.perform(post("/lessons/{l}/tests", lessonId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TEST))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createWithZeroMaxMarkGives400() throws Exception {
        mvc.perform(post("/lessons/{l}/tests", lessonId())
                        .header("X-User-Id", 42)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TEST.replace("\"maxMark\": 5", "\"maxMark\": 0")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createWithBrokenQuestionRulesGives400AndSavesNothing() throws Exception {
        Integer before = jdbc.queryForObject("SELECT COUNT(*) FROM tests", Integer.class);

        mvc.perform(post("/lessons/{l}/tests", lessonId())
                        .header("X-User-Id", 42)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TEST.replace("\"isCorrect\": false", "\"isCorrect\": true")))
                .andExpect(status().isBadRequest());

        Integer after = jdbc.queryForObject("SELECT COUNT(*) FROM tests", Integer.class);
        org.assertj.core.api.Assertions.assertThat(after).isEqualTo(before);
    }

    @Test
    void createForMissingLessonGives404() throws Exception {
        mvc.perform(post("/lessons/{l}/tests", 999_999)
                        .header("X-User-Id", 42)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_TEST))
                .andExpect(status().isNotFound());
    }

    // ---------- GET ----------

    @Test
    void testFromAnotherLessonGives404() throws Exception {
        long testId = createTest(lessonId());

        mvc.perform(get("/lessons/{l}/tests/{t}", 999_999, testId))
                .andExpect(status().isNotFound());
    }

    // ---------- Операція 2: PATCH ----------

    @Test
    void patchChangesNameAndSetsDateChanged() throws Exception {
        long lessonId = lessonId();
        long testId = createTest(lessonId);

        mvc.perform(patch("/lessons/{l}/tests/{t}", lessonId, testId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"name\": \"Нова назва\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Нова назва"))
                .andExpect(jsonPath("$.maxMark").value(5))
                .andExpect(jsonPath("$.dateChanged", notNullValue()));
    }

    @Test
    void patchWithBlankNameGives400() throws Exception {
        long lessonId = lessonId();
        long testId = createTest(lessonId);

        mvc.perform(patch("/lessons/{l}/tests/{t}", lessonId, testId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"name\": \"   \" }"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Операція 3: DELETE ----------

    @Test
    void deleteGives204AndThenTestIsGone() throws Exception {
        long lessonId = lessonId();
        long testId = createTest(lessonId);

        mvc.perform(delete("/lessons/{l}/tests/{t}", lessonId, testId))
                .andExpect(status().isNoContent());

        mvc.perform(get("/lessons/{l}/tests/{t}", lessonId, testId))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteTakenTestGives409() throws Exception {
        long lessonId = lessonId();
        long testId = createTest(lessonId);
        Long questionId = jdbc.queryForObject(
                "SELECT id FROM questions WHERE test_id = ?", Long.class, testId);
        jdbc.update("INSERT INTO test_result (cadet_id, lesson_id, test_id, question_id) VALUES (?, ?, ?, ?)",
                100L, lessonId, testId, questionId);

        mvc.perform(delete("/lessons/{l}/tests/{t}", lessonId, testId))
                .andExpect(status().isConflict());
    }
}
