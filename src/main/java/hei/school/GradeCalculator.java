package hei.school;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class GradeCalculator {
    private static final BigDecimal GRADE_SCALE = BigDecimal.valueOf(20);
    private static final int MAX_PENALTY_DAYS = 5;

    private GradeCalculator() {
    }

    public static BigDecimal outOf20(BigDecimal points, BigDecimal maxPoints,
                                  LocalDate deadline, LocalDateTime submittedAt) {
        long daysLate = new FixedDeadline(deadline).daysLate(submittedAt);
        BigDecimal kept = BigDecimal.ONE.subtract(BigDecimal.valueOf(Math.min(daysLate, MAX_PENALTY_DAYS), 1));
        return points.multiply(GRADE_SCALE).multiply(kept)
                .divide(maxPoints, 1, RoundingMode.HALF_UP);
    }
}
