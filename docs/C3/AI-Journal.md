# AI Journal - Kilasy

**Tool used:** OpenAI Codex

## C3 - Timed exercises

### Exchange 1 - Adding a timer for each student

**Request:** Analyse how exercises and submissions work and find a way to add timed exercises without changing the project structure.

**Proposal:** Add an optional `durationMinutes` field to the exercise and create an `exercise_start` table to store the start time for each student and exercise.

The new `POST /exercises/{id}/start` endpoint saves the first start time. Calling it again returns the same time instead of restarting the timer.

Before saving a submission, check whether the student has started the exercise and whether the allowed time has passed. Return HTTP 422 if either check fails.

**Decision:** Store the start time separately from the submission and keep the first start time.

**Why:** Students can start the same exercise at different times, and opening it again should not give them extra time.

**Verification:** Two students had separate timers. Starting the same exercise twice did not reset the timer. Submissions without a start time or after the time limit were refused with HTTP 422.

---

### Exchange 2 - Keeping the existing grading rules

**Request:** Make the deadline optional while keeping the late penalty from C1 and showing the time used in the grade report.

**Proposal:** Update the parts of the code that read the deadline so they also work when it is missing.

- Without a deadline, no late penalty is applied.
- With a deadline, the existing penalty still applies, even for timed exercises.
- In the grade report, calculate the time used from the start time and the submission time.

**Decision:** Keep the shared grade calculation and handle missing deadlines in the existing files. Display the time used in whole minutes.

**Why:** The deadline and the timer are two different rules. An exercise can use either one or both without changing the way grades are calculated.

**Verification:** Classic and timed exercises worked correctly. The grade report showed 7 minutes for a timed submission. The mixed exercise received 12.8/20 after two days of delay, and the classic late exercise received 11.2/20. The grades matched in all four views.

The first mixed exercise test used a different date from the application. Using the application date for the test fixed the difference, and all automated checks passed.

---

### C3 Summary

**Source files changed:**

- `Exercise.java`: added the optional duration.
- `ExerciseController.java`: updated exercise creation and added the start endpoint.
- `SubmissionController.java`: added timer checks and handled missing deadlines.
- `GradeReport.java`: added the time used.
- `CsvExport.java`: handled exercises without deadlines.
- `schema.sql`: added the duration and the table for start times.

**How the AI helped:** Find where the deadline is used, suggest how to store individual start times and check that the late penalty still works.

**What I learned:** A small change to a business rule can affect several files when the same information is used in different places. Keeping the grading rule in one place makes it easier to adapt.

**Result:** Exercises can now have a deadline, a duration, or both. Each student has their own timer, and opening the exercise again does not reset it.
