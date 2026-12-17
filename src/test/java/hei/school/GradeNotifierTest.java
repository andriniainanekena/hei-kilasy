package hei.school;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class GradeNotifierTest {

    @Test
    void emailContainsTheGradeAndFeedback() {
        JavaMailSender mail = mock(JavaMailSender.class);
        new EmailGradeNotifier(mail).gradePublished(notification("0340000000"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertEquals("alice@example.test", message.getTo()[0]);
        assertEquals("Kilasy : nouvelle note pour Algorithms", message.getSubject());
        assertTrue(message.getText().contains("13.5/20"));
        assertTrue(message.getText().contains("Good"));
    }

    @Test
    void missingPhoneDoesNotPreventNotificationFlow() {
        assertDoesNotThrow(() -> new SmsGradeNotifier("true").gradePublished(notification(null)));
    }

    @Test
    void simulatedSmsFailureDoesNotPropagate() {
        assertDoesNotThrow(() -> new SmsGradeNotifier("true").gradePublished(notification("0340000000")));
    }

    private GradeNotification notification(String phone) {
        return new GradeNotification(42L, "Alice Example", "alice@example.test",
                phone, "Algorithms", new BigDecimal("13.5"), "Good");
    }
}
