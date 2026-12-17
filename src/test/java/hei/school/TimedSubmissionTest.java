package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

class TimedSubmissionTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final SubmissionController controller = new SubmissionController(
            jdbc, new GradingService(new JdbcGradingRepository(jdbc), List.of()));
    private final Map<String, Object> body = Map.of("studentId", 2L, "content", "answer",
            "repoUrl", "https://github.com/example/answer");

    @BeforeEach
    void prepareExercise() {
        when(jdbc.queryForList("SELECT * FROM exercise WHERE id = ?", 1L))
                .thenReturn(List.of(Map.of("deadline", Date.valueOf(LocalDate.now().minusDays(1)),
                        "duration_minutes", 30)));
        when(jdbc.queryForList("SELECT * FROM student WHERE id = ?", 2L))
                .thenReturn(List.of(Map.of("id", 2L)));
        when(jdbc.queryForObject(
                "SELECT count(*) FROM submission WHERE exercise_id = ? AND student_id = ?",
                Integer.class, 1L, 2L)).thenReturn(0);
        when(jdbc.queryForObject(anyString(), eq(Long.class), eq(1L), eq(2L),
                eq("answer"), eq("https://github.com/example/answer"), any(Timestamp.class)))
                .thenReturn(42L);
    }

    @Test
    void rejectsTimedSubmissionWithoutStart() {
        when(jdbc.queryForList(
                "SELECT started_at FROM exercise_start WHERE exercise_id = ? AND student_id = ?", 1L, 2L))
                .thenReturn(List.of());
        assertEquals(422, controller.submit(1L, body).getStatusCode().value());
    }

    @Test
    void rejectsSubmissionAfterTimerExpires() {
        startedAt(LocalDateTime.now().minusHours(2));
        assertEquals(422, controller.submit(1L, body).getStatusCode().value());
    }

    @Test
    void acceptsLateSubmissionIfTimerIsStillOpen() {
        startedAt(LocalDateTime.now().minusMinutes(1));
        ResponseEntity<?> response = controller.submit(1L, body);
        assertEquals(201, response.getStatusCode().value());
        assertEquals(true, ((Map<?, ?>) response.getBody()).get("late"));
    }

    private void startedAt(LocalDateTime time) {
        when(jdbc.queryForList(
                "SELECT started_at FROM exercise_start WHERE exercise_id = ? AND student_id = ?", 1L, 2L))
                .thenReturn(List.of(Map.of("started_at", Timestamp.valueOf(time))));
    }
}
