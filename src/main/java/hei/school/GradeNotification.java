package hei.school;

import java.math.BigDecimal;

public record GradeNotification(
        long submissionId, String fullName, String email, String phone,
        String exerciseTitle, BigDecimal grade, String feedback) {
}
