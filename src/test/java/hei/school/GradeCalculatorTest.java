package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Characterizes the C1 penalty, including the deadline boundaries. */
class GradeCalculatorTest {
    @ParameterizedTest
    @CsvSource({
        "15, 20, 2026-12-01, 2026-12-01T23:59:59, 15.0",
        "15, 20, 2026-12-01, 2026-12-02T00:00:00, 13.5",
        "15, 20, 2026-12-01, 2026-12-03T00:00:00, 13.5",
        "15, 20, 2026-12-01, 2026-12-03T00:00:01, 12.0",
        "15, 20, 2026-12-01, 2026-12-20T00:00:00, 7.5",
        "7, 10, 2026-12-01, 2026-12-01T09:00:00, 14.0",
        "1, 3, 2026-12-01, 2026-12-01T09:00:00, 6.7",
        "0, 20, 2026-12-01, 2026-12-20T00:00:00, 0.0",
        "20, 20, , 2026-12-20T00:00:00, 20.0"
    })
    void preservesGradeAndPenalty(
            String points, String maxPoints, String deadline, String submittedAt, String expected) {
        LocalDate date = deadline == null ? null : LocalDate.parse(deadline);
        assertEquals(new BigDecimal(expected), SubmissionController.gradeOutOf20(
                new BigDecimal(points), new BigDecimal(maxPoints), date,
                LocalDateTime.parse(submittedAt)));
    }
}
