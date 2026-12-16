package ua.viti.grading.question;

import jakarta.persistence.*;
import ua.viti.grading.lesson.Lesson;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "questions")
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @Column(nullable = false)
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionType type;

    @Column(nullable = false)
    private int points;

    @Column(name = "correct_text")
    private String correctText;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<AnswerOption> options = new ArrayList<>();

    protected Question (){}

    public Question(Lesson lesson, String text, QuestionType type, int points, String correctText) {
        this.lesson = lesson;
        this.text = text;
        this.type = type;
        this.points = points;
        this.correctText = correctText;
    }

    public void addOption(String text, boolean correct) {
        options.add(new AnswerOption(this, text, correct));
    }

    public void setText(String text) {
        this.text = text;
    }

    public void setType(QuestionType type) {
        this.type = type;
    }

    public void setCorrectText(String correctText) {
        this.correctText = correctText;
    }

    public void setPoints(int points) {
        this.points = points;
    }

    public Long getId() {
        return id;
    }

    public Lesson getLesson() {
        return lesson;
    }

    public String getText() {
        return text;
    }

    public QuestionType getType() {
        return type;
    }

    public int getPoints() {
        return points;
    }

    public String getCorrectText() {
        return correctText;
    }

    public List<AnswerOption> getOptions() {
        return options;
    }
}
