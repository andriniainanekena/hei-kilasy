package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GradingServiceTest {

    private static final long ID = 42L;
    private static final BigDecimal MAX_POINTS = new BigDecimal("20.00");
    private final List<String> events = new ArrayList<>();
    private final List<GradeNotification> notifications = new ArrayList<>();
    private final RecordingRepository repository = new RecordingRepository();
    private final GradingService service = new GradingService(repository, List.of(
            notification -> { events.add("first"); notifications.add(notification); },
            notification -> { events.add("second"); notifications.add(notification); }));

    @Test
    void savesBeforeNotifyingEveryChannel() {
        GradingService.Result result = service.grade(ID, new BigDecimal("15.004"), "Good").orElseThrow();

        assertEquals(List.of("save", "first", "second"), events);
        assertEquals(new BigDecimal("15.00"), repository.savedPoints);
        assertEquals(new BigDecimal("13.5"), result.grade());
        assertTrue(result.late());
        assertEquals(2, notifications.size());
        assertEquals(result.grade(), notifications.getFirst().grade());
        assertEquals("Good", notifications.getFirst().feedback());
    }

    @Test
    void rejectsInvalidPointsWithoutWritingOrNotifying() {
        assertThrows(GradingService.InvalidPointsException.class,
                () -> service.grade(ID, new BigDecimal("20.01"), null));
        assertThrows(GradingService.InvalidPointsException.class,
                () -> service.grade(ID, new BigDecimal("-0.01"), null));
        assertTrue(events.isEmpty());
    }

    @Test
    void unknownSubmissionDoesNotWriteOrNotify() {
        assertTrue(service.grade(99L, BigDecimal.ONE, null).isEmpty());
        assertTrue(events.isEmpty());
    }

    private final class RecordingRepository implements GradingRepository {
        private BigDecimal savedPoints;

        @Override
        public Optional<SubmissionToGrade> find(long id) {
            return id == ID ? Optional.of(new SubmissionToGrade(
                    MAX_POINTS, LocalDate.of(2026, 12, 1), LocalDateTime.of(2026, 12, 2, 0, 0),
                    "Alice Example", "alice@example.test", null, "Algorithms")) : Optional.empty();
        }

        @Override
        public void save(long id, BigDecimal points, String feedback) {
            events.add("save");
            savedPoints = points;
        }
    }
}
