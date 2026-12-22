package ua.viti.grading.quiz;

import jakarta.persistence.*;
import ua.viti.grading.question.Question;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Тест до заняття (таблиця tests).
 * Клас названо TestEntity, щоб не плутати з анотацією JUnit @Test.
 */
@Entity
@Table(name = "tests")
public class TestEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String name;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_changed")
    private LocalDateTime dateChanged;

    @Column(name = "lesson_id", nullable = false)
    private Long lessonId;

    @Column(name = "max_mark")
    private Integer maxMark;

    @OneToMany(mappedBy = "test", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<Question> questions = new ArrayList<>();

    protected TestEntity() {
    }

    public TestEntity(Long lessonId, Long userId, String name, Integer maxMark) {
        this.lessonId = lessonId;
        this.userId = userId;
        this.name = name;
        this.maxMark = maxMark;
        this.dateCreation = LocalDateTime.now();
    }

    public void addQuestion(Question question) {
        questions.add(question);
    }

    /** Викликається при будь-якій зміні тесту, його питань чи відповідей. */
    public void touch() {
        this.dateChanged = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDateChanged() { return dateChanged; }
    public Long getLessonId() { return lessonId; }
    public Integer getMaxMark() { return maxMark; }
    public List<Question> getQuestions() { return questions; }

    public void setName(String name) { this.name = name; }
    public void setMaxMark(Integer maxMark) { this.maxMark = maxMark; }
}
