package ua.viti.grading.question;

/**
 * Тип питання. Правила (розділ 6 документа):
 * SINGLE   — мінімум 2 відповіді, рівно одна правильна;
 * MULTIPLE — мінімум 2 відповіді, хоча б одна правильна;
 * TEXT     — хоча б одна правильна (з нею порівнюється введений текст).
 */
public enum QuestionType {
    SINGLE,
    MULTIPLE,
    TEXT
}
