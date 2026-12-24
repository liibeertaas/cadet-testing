package ua.viti.grading.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import ua.viti.grading.answer.Answer;
import ua.viti.grading.question.Question;
import ua.viti.grading.question.QuestionType;

/** Інтеграційний тест репозиторію: справжній PostgreSQL, лише JPA-шар, без контролерів. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TestRepositoryTest {

    @Autowired TestRepository tests;
    @Autowired TestEntityManager em;
    @Autowired JdbcTemplate jdbc;

    long lessonId;

    @BeforeEach
    void pickLesson() {
        lessonId = jdbc.queryForObject("SELECT MIN(id) FROM lessons", Long.class);
    }

    private TestEntity saveTest(String... questionTexts) {
        TestEntity test = new TestEntity(lessonId, 42L, "Тест", 5);
        for (String text : questionTexts) {
            Question q = new Question(test, QuestionType.SINGLE, text);
            q.addAnswer(new Answer("так", true));
            q.addAnswer(new Answer("ні", false));
            test.addQuestion(q);
        }
        em.persistAndFlush(test);
        em.clear();
        return test;
    }

    @Test
    void findsTestOnlyInsideItsLesson() {
        TestEntity test = saveTest("Питання?");

        assertThat(tests.findByIdAndLessonId(test.getId(), lessonId)).isPresent();
        assertThat(tests.findByIdAndLessonId(test.getId(), lessonId + 1000)).isEmpty();
    }

    @Test
    void savingTestCascadesToQuestionsAnswersAndJoinTable() {
        TestEntity test = saveTest("Перше?", "Друге?");

        Integer questions = jdbc.queryForObject(
                "SELECT COUNT(*) FROM questions WHERE test_id = ?", Integer.class, test.getId());
        Integer links = jdbc.queryForObject("""
                SELECT COUNT(*) FROM question_answer qa
                JOIN questions q ON q.id = qa.question_id
                WHERE q.test_id = ?""", Integer.class, test.getId());
        assertThat(questions).isEqualTo(2);
        assertThat(links).isEqualTo(4);
    }

    @Test
    void questionsAreReadInIdOrder() {
        TestEntity saved = saveTest("Перше?", "Друге?", "Третє?");

        TestEntity found = tests.findById(saved.getId()).orElseThrow();

        assertThat(found.getQuestions())
                .extracting(Question::getTextQuestion)
                .containsExactly("Перше?", "Друге?", "Третє?");
    }

    @Test
    void hasResultsSeesRowsInTestResult() {
        TestEntity test = saveTest("Питання?");
        assertThat(tests.hasResults(test.getId())).isFalse();

        jdbc.update("INSERT INTO test_result (cadet_id, lesson_id, test_id, question_id) VALUES (?, ?, ?, ?)",
                100L, lessonId, test.getId(), test.getQuestions().get(0).getId());

        assertThat(tests.hasResults(test.getId())).isTrue();
    }

    @Test
    void deletingTestRemovesQuestionsAndLinksByCascade() {
        TestEntity test = saveTest("Питання?");
        Long questionId = test.getQuestions().get(0).getId();

        tests.delete(em.find(TestEntity.class, test.getId()));
        em.flush();

        Integer questionsLeft = jdbc.queryForObject(
                "SELECT COUNT(*) FROM questions WHERE test_id = ?", Integer.class, test.getId());
        Integer linksLeft = jdbc.queryForObject(
                "SELECT COUNT(*) FROM question_answer WHERE question_id = ?", Integer.class, questionId);
        assertThat(questionsLeft).isZero();
        assertThat(linksLeft).isZero();
    }
}
