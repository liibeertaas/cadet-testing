package ua.viti.grading.quiz;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TestRepository extends JpaRepository<TestEntity, Long> {

    Optional<TestEntity> findByIdAndLessonId(Long id, Long lessonId);

    /** Чи проходив тест хоча б один курсант. test_result без сутності, тому native SQL. */
    @Query(value = "SELECT EXISTS (SELECT 1 FROM test_result WHERE test_id = :testId)", nativeQuery = true)
    boolean hasResults(@Param("testId") Long testId);
}
