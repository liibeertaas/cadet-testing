package ua.viti.grading.question;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ua.viti.grading.lesson.Lesson;
import ua.viti.grading.lesson.LessonRepository;

@SpringBootTest
@Transactional
class QuestionRepositoryTest {

    @Autowired
    LessonRepository lessons;
    @Autowired
    QuestionRepository questions;
    @Autowired
    EntityManager entityManager;

    @Test
    void savesAndReadsQuestionWithOptions() {
        // 1. Готуємо дані
        Lesson lesson = lessons.save(new Lesson("Тестове заняття", LocalDate.of(2026, 12, 16)));
        Question question = new Question(lesson, "2 + 2 = ?", QuestionType.SINGLE, 3, null);
        question.addOption("3", false);
        question.addOption("4", true);

        // 2. Зберігаємо і забуваємо, щоб читати саме з БД
        questions.saveAndFlush(question);
        entityManager.clear();

        // 3. Читаємо назад і перевіряємо
        List<Question> found = questions.findByLessonIdOrderById(lesson.getId());

        assertThat(found).hasSize(1);
        assertThat(found.get(0).getPoints()).isEqualTo(3);
        assertThat(found.get(0).getOptions())
                .extracting(AnswerOption::getText)
                .containsExactly("3", "4");
    }
}