package ua.viti.grading.question;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ua.viti.grading.answer.Answer;
import ua.viti.grading.quiz.TestEntity;
import ua.viti.grading.quiz.TestRepository;

@SpringBootTest
@Transactional
class QuestionRepositoryTest {

    @Autowired
    TestRepository tests;
    @Autowired
    QuestionRepository questions;
    @Autowired
    EntityManager entityManager;

    @Test
    void savesTestWithQuestionsAndAnswersThroughJoinTable() {
        // 1. Готуємо тест з одним питанням і двома відповідями
        TestEntity test = new TestEntity(1L, 42L, "Тестовий тест", 5);
        Question question = new Question(test, QuestionType.SINGLE, "2 + 2 = ?");
        question.addAnswer(new Answer("3", false));
        question.addAnswer(new Answer("4", true));
        test.addQuestion(question);

        // 2. Зберігаємо і забуваємо, щоб читати саме з БД
        tests.saveAndFlush(test);
        entityManager.clear();

        // 3. Читаємо через ланцюжок lesson → test → question
        Question found = questions
                .findByIdAndTestIdAndTestLessonId(question.getId(), test.getId(), 1L)
                .orElseThrow();

        assertThat(found.getQuestionType()).isEqualTo(QuestionType.SINGLE);
        assertThat(found.getAnswers())
                .extracting(Answer::getTextAnswer)
                .containsExactly("3", "4");
        assertThat(questions.findByIdAndTestIdAndTestLessonId(question.getId(), test.getId(), 2L))
                .isEmpty();
    }

    @Test
    void questionOfAnotherTestIsNotFound() {
        TestEntity first = new TestEntity(1L, 42L, "Перший", 5);
        Question question = new Question(first, QuestionType.TEXT, "Що таке SSH?");
        question.addAnswer(new Answer("Secure Shell", true));
        first.addQuestion(question);
        TestEntity second = new TestEntity(1L, 42L, "Другий", 5);
        tests.saveAndFlush(first);
        tests.saveAndFlush(second);
        entityManager.clear();

        assertThat(questions.findByIdAndTestIdAndTestLessonId(question.getId(), first.getId(), 1L))
                .isPresent();
        assertThat(questions.findByIdAndTestIdAndTestLessonId(question.getId(), second.getId(), 1L))
                .isEmpty();
    }
}
