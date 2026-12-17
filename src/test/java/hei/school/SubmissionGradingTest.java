package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

class SubmissionGradingTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final JavaMailSender mail = mock(JavaMailSender.class);
    private final SubmissionController controller = new SubmissionController();

    SubmissionGradingTest() {
        ReflectionTestUtils.setField(controller, "jdbcTemplate", jdbc);
        ReflectionTestUtils.setField(controller, "mailSender", mail);
    }

    @Test
    void persistsPointsBeforeSendingTheGrade() {
        givenSubmission();
        ResponseEntity<?> response = controller.grade(42L, Map.of("points", 15.0, "feedback", "Good"));
        assertEquals(200, response.getStatusCode().value());
        assertEquals(new BigDecimal("13.5"), ((Map<?, ?>) response.getBody()).get("grade"));

        InOrder order = inOrder(jdbc, mail);
        order.verify(jdbc).update(anyString(), eq(new BigDecimal("15.00")), eq("Good"), eq(42L));
        order.verify(mail).send(any(SimpleMailMessage.class));
    }

    @Test
    void rejectsPointsAboveTheMaximum() {
        givenSubmission();
        assertEquals(400, controller.grade(42L, Map.of("points", 21)).getStatusCode().value());
        verifyNoInteractions(mail);
    }

    @Test
    void rejectsAnUnknownSubmission() {
        when(jdbc.queryForList(anyString(), eq(42L))).thenReturn(List.of());
        assertEquals(404, controller.grade(42L, Map.of("points", 10)).getStatusCode().value());
        verifyNoInteractions(mail);
    }

    private void givenSubmission() {
        Map<String, Object> row = new HashMap<>();
        row.put("max_points", new BigDecimal("20.00"));
        row.put("deadline", Date.valueOf("2026-12-01"));
        row.put("submitted_at", Timestamp.valueOf("2026-12-02 00:00:00"));
        row.put("title", "Algorithms");
        row.put("full_name", "Alice Example");
        row.put("email", "alice@example.test");
        row.put("phone", null);
        when(jdbc.queryForList(anyString(), eq(42L))).thenReturn(List.of(row));
    }
}
