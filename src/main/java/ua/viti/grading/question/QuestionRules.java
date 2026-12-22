package ua.viti.grading.question;

import static ua.viti.grading.common.ApiErrors.badRequest;

import java.util.List;

/**
 * Валідація питання за типом (розділ 6). Спільна для операцій 1, 5, 6, 7, 8, 9.
 * Приймає список прапорців is_correct так, як вони виглядатимуть ПІСЛЯ змін,
 * тож сервіс спочатку «приміряє» зміну, а потім уже пише в базу.
 */
public final class QuestionRules {
    private QuestionRules() {
    }

    public static void validate(QuestionType type, List<Boolean> correctFlags) {
        long correct = correctFlags.stream().filter(Boolean::booleanValue).count();
        int total = correctFlags.size();

        switch (type) {
            case SINGLE -> {
                if (total < 2) throw badRequest("Питання SINGLE має мінімум 2 відповіді");
                if (correct != 1) throw badRequest("Питання SINGLE має рівно 1 правильну відповідь");
            }
            case MULTIPLE -> {
                if (total < 2) throw badRequest("Питання MULTIPLE має мінімум 2 відповіді");
                if (correct < 1) throw badRequest("Питання MULTIPLE має хоча б 1 правильну відповідь");
            }
            case TEXT -> {
                if (correct < 1) throw badRequest("Питання TEXT має хоча б 1 правильну відповідь (еталон)");
            }
        }
    }
}
