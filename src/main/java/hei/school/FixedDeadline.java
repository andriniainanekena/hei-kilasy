package hei.school;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A null deadline means that the exercise has no calendar deadline. */
public record FixedDeadline(LocalDate date) implements SubmissionWindow {

    @Override
    public boolean isLate(LocalDateTime submittedAt) {
        return isPast(submittedAt.toLocalDate());
    }

    public boolean isPast(LocalDate day) {
        return date != null && day.isAfter(date);
    }

    public long daysLate(LocalDateTime submittedAt) {
        if (!isLate(submittedAt)) {
            return 0;
        }
        Duration delay = Duration.between(date.plusDays(1).atStartOfDay(), submittedAt);
        long days = delay.toDays();
        if (!delay.minusDays(days).isZero()) {
            days++;
        }
        // Midnight is already outside the deadline day.
        return Math.max(1, days);
    }
}
