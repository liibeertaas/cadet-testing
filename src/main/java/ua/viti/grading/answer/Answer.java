package ua.viti.grading.answer;

import jakarta.persistence.*;

/** Варіант відповіді (таблиця answers). З питанням пов'язаний через question_answer. */
@Entity
@Table(name = "answers")
public class Answer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "text_answer", nullable = false, columnDefinition = "TEXT")
    private String textAnswer;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    protected Answer() {
    }

    public Answer(String textAnswer, boolean correct) {
        this.textAnswer = textAnswer;
        this.correct = correct;
    }

    public Long getId() { return id; }
    public String getTextAnswer() { return textAnswer; }
    public boolean isCorrect() { return correct; }

    public void setTextAnswer(String textAnswer) { this.textAnswer = textAnswer; }
    public void setCorrect(boolean correct) { this.correct = correct; }
}
