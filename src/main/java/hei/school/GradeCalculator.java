package hei.school;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class GradeCalculator {
    private GradeCalculator() {
    }

    public static BigDecimal outOf20(BigDecimal points, BigDecimal maxPoints,
                                  LocalDate deadline, LocalDateTime submittedAt) {
        long daysLate = 0;
        if (deadline != null && submittedAt.toLocalDate().isAfter(deadline)) {
            LocalDateTime limit = deadline.plusDays(1).atStartOfDay();
            Duration delay = Duration.between(limit, submittedAt);
            daysLate = delay.toDays();
            if (!delay.minusDays(daysLate).isZero()) {
                daysLate++;
            }
            // Midnight is already outside the deadline day.
            daysLate = Math.max(1, daysLate);
        }
        BigDecimal kept = BigDecimal.ONE.subtract(BigDecimal.valueOf(Math.min(daysLate, 5), 1));
        return points.multiply(BigDecimal.valueOf(20)).multiply(kept)
                .divide(maxPoints, 1, RoundingMode.HALF_UP);
    }
}
