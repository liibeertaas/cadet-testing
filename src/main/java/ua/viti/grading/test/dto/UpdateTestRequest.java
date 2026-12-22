package ua.viti.grading.test.dto;

import jakarta.validation.constraints.Positive;

/** PATCH тесту: тільки поля таблиці tests, усі необов'язкові. */
public record UpdateTestRequest(
        String name,
        @Positive Integer maxMark
) {
}
