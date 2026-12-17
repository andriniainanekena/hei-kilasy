package hei.school;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

public class GradingService {

    private final GradingRepository repository;
    private final List<GradeNotifier> notifiers;

    public GradingService(GradingRepository repository, List<GradeNotifier> notifiers) {
        this.repository = repository;
        this.notifiers = List.copyOf(notifiers);
    }

    public Optional<Result> grade(long submissionId, BigDecimal points, String feedback) {
        Optional<SubmissionToGrade> found = repository.find(submissionId);
        if (found.isEmpty()) {
            return Optional.empty();
        }

        SubmissionToGrade submission = found.get();
        BigDecimal max = submission.maxPoints();
        if (points.signum() < 0 || points.compareTo(max) > 0) {
            throw new InvalidPointsException(max);
        }

        // Match the NUMERIC(5, 2) column used by all the other views.
        BigDecimal rawPoints = points.setScale(2, RoundingMode.HALF_UP);
        BigDecimal grade = GradeCalculator.outOf20(
                rawPoints, max, submission.deadline(), submission.submittedAt());
        boolean late = submission.deadline() != null
                && submission.submittedAt().toLocalDate().isAfter(submission.deadline());

        repository.save(submissionId, rawPoints, feedback);
        GradeNotification notification = new GradeNotification(
                submissionId, submission.fullName(), submission.email(), submission.phone(),
                submission.exerciseTitle(), grade, feedback);
        notifiers.forEach(notifier -> notifier.gradePublished(notification));

        return Optional.of(new Result(submissionId, rawPoints, max, grade, late, feedback));
    }

    public record Result(
            long id, BigDecimal rawPoints, BigDecimal maxPoints, BigDecimal grade,
            boolean late, String feedback) {
    }

    public static final class InvalidPointsException extends IllegalArgumentException {
        public InvalidPointsException(BigDecimal maximum) {
            super("Les points doivent être entre 0 et " + maximum);
        }
    }
}
