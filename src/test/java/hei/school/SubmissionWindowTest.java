package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class SubmissionWindowTest {

    private final LocalDate date = LocalDate.of(2026, 12, 1);
    private final LocalDateTime start = date.atTime(23, 50);

    @Test
    void calendarDeadlineIncludesTheEntireDay() {
        SubmissionWindow window = new FixedDeadline(date);
        assertFalse(window.isLate(date.atTime(23, 59, 59)));
        assertTrue(window.isLate(date.plusDays(1).atStartOfDay()));
    }

    @Test
    void noCalendarDeadlineDoesNotMakeTimedExercisesLate() {
        FixedDeadline noDeadline = new FixedDeadline(null);
        assertFalse(noDeadline.isLate(start));
        assertEquals(0, noDeadline.daysLate(start));
    }

    @Test
    void timeLimitAcceptsTheExactEndButNotAfter() {
        TimeLimit window = new TimeLimit(start, 30);
        assertEquals(start.plusMinutes(30), window.endsAt());
        assertFalse(window.isLate(window.endsAt()));
        assertTrue(window.isLate(window.endsAt().plusNanos(1)));
    }

    @Test
    void bothConstraintsCanApplyIndependently() {
        SubmissionWindow deadline = new FixedDeadline(date);
        SubmissionWindow timeLimit = new TimeLimit(start, 30);
        // C3 permits submission after the calendar deadline if the timer is still open.
        LocalDateTime submittedAt = start.plusMinutes(15);
        assertTrue(deadline.isLate(submittedAt));
        assertFalse(timeLimit.isLate(submittedAt));
        assertTrue(timeLimit.isLate(start.plusMinutes(31)));
    }
}
