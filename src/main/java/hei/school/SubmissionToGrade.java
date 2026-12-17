package hei.school;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record SubmissionToGrade(
        BigDecimal maxPoints, LocalDate deadline, LocalDateTime submittedAt,
        String fullName, String email, String phone, String exerciseTitle) {
}
