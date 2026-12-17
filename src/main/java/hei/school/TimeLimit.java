package hei.school;

import java.time.LocalDateTime;

public record TimeLimit(LocalDateTime startedAt, int durationMinutes) implements SubmissionWindow {

    public LocalDateTime endsAt() {
        return startedAt.plusMinutes(durationMinutes);
    }

    @Override
    public boolean isLate(LocalDateTime submittedAt) {
        return submittedAt.isAfter(endsAt());
    }
}
