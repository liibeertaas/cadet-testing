package ua.viti.grading.question;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    /** Питання знаходиться, лише якщо воно належить цьому тесту, а тест цьому заняттю. */
    Optional<Question> findByIdAndTestIdAndTestLessonId(Long id, Long testId, Long lessonId);
}
