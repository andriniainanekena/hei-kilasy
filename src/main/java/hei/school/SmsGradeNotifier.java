package hei.school;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class SmsGradeNotifier implements GradeNotifier {

    private static final Logger LOG = LoggerFactory.getLogger(SmsGradeNotifier.class);
    private final boolean simulateFailure;

    public SmsGradeNotifier(@Value("${KILASY_SMS_FAIL:false}") String simulateFailure) {
        this.simulateFailure = Boolean.parseBoolean(simulateFailure);
    }

    @Override
    public void gradePublished(GradeNotification notification) {
        if (notification.phone() == null || notification.phone().isBlank()) {
            LOG.warn("SMS ignoré : numéro absent pour la soumission {}", notification.submissionId());
            return;
        }
        try {
            send(notification);
        } catch (RuntimeException ex) {
            // An optional SMS failure must not hide the already persisted grade.
            LOG.warn("Échec SMS pour la soumission {}", notification.submissionId(), ex);
        }
    }

    private void send(GradeNotification notification) {
        if (simulateFailure) {
            throw new IllegalStateException("Panne SMS simulée");
        }
        LOG.info("[SMS] {} : Votre note pour « {} » est disponible : {}/20.",
                notification.phone(), notification.exerciseTitle(),
                notification.grade().toPlainString().replace('.', ','));
    }
}
