package hei.school;

import java.math.BigDecimal;
import java.util.Optional;

public interface GradingRepository {
    Optional<SubmissionToGrade> find(long submissionId);

    void save(long submissionId, BigDecimal points, String feedback);
}
