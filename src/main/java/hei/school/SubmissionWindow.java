package hei.school;

import java.time.LocalDateTime;

/** A time constraint; the caller decides what to do if it is exceeded. */
public interface SubmissionWindow {
    boolean isLate(LocalDateTime submittedAt);
}
