package ua.viti.grading.lesson;

import jakarta.persistence.*;

/** Заглушка заняття: тема й максимальна оцінка, які бере тест за замовчуванням. */
@Entity
@Table(name = "lessons")
public class Lesson {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String topic;

    @Column(name = "max_mark", nullable = false)
    private Integer maxMark;

    protected Lesson() {
    }

    public Lesson(String topic, Integer maxMark) {
        this.topic = topic;
        this.maxMark = maxMark;
    }

    public Long getId() {
        return id;
    }

    public String getTopic() {
        return topic;
    }

    public Integer getMaxMark() {
        return maxMark;
    }
}
