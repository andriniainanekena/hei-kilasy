package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class GradeViewsTest {

    @Test
    void detailTranscriptAndCsvUseTheSameGradeAndDeadline() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        GradingService service = new GradingService(new JdbcGradingRepository(jdbc), List.of());
        Map<String, Object> row = gradedRow();
        when(jdbc.queryForList(anyString(), eq(42L))).thenReturn(List.of(row));
        when(jdbc.queryForList(anyString(), eq(2L))).thenReturn(List.of(row));
        when(jdbc.queryForList(anyString(), eq(2L), eq(2L))).thenReturn(List.of(row));
        when(jdbc.queryForList(anyString())).thenReturn(List.of(row));

        Map<?, ?> details = (Map<?, ?>) new SubmissionController(jdbc, service).get(42L).getBody();
        Map<String, Object> report = new GradeReport(jdbc).build(2L);
        Map<?, ?> line = (Map<?, ?>) ((List<?>) report.get("exercises")).getFirst();
        String csv = new CsvExport(jdbc).export().getBody();

        assertEquals(new BigDecimal("13.5"), details.get("grade"));
        assertEquals(details.get("grade"), line.get("grade"));
        assertEquals(true, details.get("late"));
        assertEquals(details.get("late"), line.get("late"));
        assertTrue(csv.contains(";oui;13,5\n"));
    }

    private Map<String, Object> gradedRow() {
        Map<String, Object> row = new HashMap<>();
        row.put("id", 42L);
        row.put("submission_id", 42L);
        row.put("student_id", 2L);
        row.put("reference", "STU-2");
        row.put("full_name", "Alice Example");
        row.put("email", "alice@example.test");
        row.put("cohort", "L3");
        row.put("title", "Algorithms");
        row.put("deadline", Date.valueOf("2026-12-01"));
        row.put("submitted_at", Timestamp.valueOf("2026-12-02 00:00:00"));
        row.put("raw_points", new BigDecimal("15.00"));
        row.put("max_points", new BigDecimal("20.00"));
        row.put("feedback", "Good");
        return row;
    }
}
