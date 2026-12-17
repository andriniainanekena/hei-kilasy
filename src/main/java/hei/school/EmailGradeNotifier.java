package hei.school;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@Order(0)
public class EmailGradeNotifier implements GradeNotifier {

    private static final Logger LOG = LoggerFactory.getLogger(EmailGradeNotifier.class);
    private final JavaMailSender mailSender;

    public EmailGradeNotifier(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void gradePublished(GradeNotification notification) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("notes@kilasy.test");
        message.setTo(notification.email());
        message.setSubject("Kilasy : nouvelle note pour " + notification.exerciseTitle());
        String text = "Bonjour " + notification.fullName().split(" ")[0] + ",\n\n"
                + "Ta note pour « " + notification.exerciseTitle() + " » est disponible : "
                + notification.grade() + "/20.\n";
        if (notification.feedback() != null && !notification.feedback().isBlank()) {
            text += "\nCommentaire de l'enseignant : " + notification.feedback() + "\n";
        }
        message.setText(text + "\nL'équipe Kilasy");
        mailSender.send(message);
        LOG.info("Email de note envoyé à {}", notification.email());
    }
}
