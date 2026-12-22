package ua.viti.grading.question;

import jakarta.persistence.*;
import ua.viti.grading.answer.Answer;
import ua.viti.grading.test.TestEntity;

import java.util.LinkedHashSet;
import java.util.Set;

/** Питання тесту (таблиця questions). */
@Entity
@Table(name = "questions")
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_id", nullable = false)
    private TestEntity test;

    // "type" у JPQL незручне слово, тому поле називається questionType
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private QuestionType questionType;

    @Column(name = "text_question", nullable = false, columnDefinition = "TEXT")
    private String textQuestion;

    /**
     * Зв'язок M:N через question_answer. Hibernate сам пише й видаляє рядки
     * зв'язкової таблиці; самі answers видаляються явно в сервісі.
     */
    @ManyToMany(cascade = CascadeType.PERSIST)
    @JoinTable(
            name = "question_answer",
            joinColumns = @JoinColumn(name = "question_id"),
            inverseJoinColumns = @JoinColumn(name = "answer_id")
    )
    @OrderBy("id")
    private Set<Answer> answers = new LinkedHashSet<>();

    protected Question() {
    }

    public Question(TestEntity test, QuestionType questionType, String textQuestion) {
        this.test = test;
        this.questionType = questionType;
        this.textQuestion = textQuestion;
    }

    public void addAnswer(Answer answer) {
        answers.add(answer);
    }

    public void removeAnswer(Answer answer) {
        answers.remove(answer);
    }

    public Long getId() { return id; }
    public TestEntity getTest() { return test; }
    public QuestionType getQuestionType() { return questionType; }
    public String getTextQuestion() { return textQuestion; }
    public Set<Answer> getAnswers() { return answers; }

    public void setQuestionType(QuestionType questionType) { this.questionType = questionType; }
    public void setTextQuestion(String textQuestion) { this.textQuestion = textQuestion; }
}
