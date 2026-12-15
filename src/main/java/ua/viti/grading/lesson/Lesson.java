package ua.viti.grading.lesson;


import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "lessons")

public class Lesson {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(name = "lesson_date", nullable = false)
    private LocalDate lessonDate;

    protected Lesson() {
    }

    public Lesson(String title, LocalDate lessonDate) {
        this.title = title;
        this.lessonDate = lessonDate;
    }

    public Long getId() {
        return id;

    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDate getLessonDate() {
        return lessonDate;
    }

    public void setLessonDate(LocalDate lessonDate) {
        this.lessonDate = lessonDate;
    }
}
