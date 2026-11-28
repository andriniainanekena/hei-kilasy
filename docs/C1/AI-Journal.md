# AI Journal - Kilasy

**Tool used:** OpenAI Codex

## C1 - Late penalty

### Exchange 1 - Analysis of the existing code

**Request:** Analyse the initial project and identify the changes needed to apply the late penalty without reorganising the code.

**Proposal:** The grade out of 20 is calculated in four places:

- `SubmissionController.java`: grading and submission details.
- `GradeReport.java`: grade report.
- `CsvExport.java`: grade export.

The calculations do not all use the same rounding method. For example, for 27.5 points out of 40, the grade report shows 13.8, while the CSV shows 13.7.

**Decision:** Update the four calculations while keeping the existing files.

**Why:** The penalty must be applied everywhere to get the same grade.

**Verification:** Review of the three files involved.

---

### Exchange 2 - Penalty calculation

**Request:** Find a simple way to apply the late penalty and use the same grade calculation everywhere.

**Proposal:** Use a shared method called `gradeOutOf20()` in `SubmissionController.java`.

- Apply a 10% penalty for each day of delay, including partial days, up to 50%.
- Treat a submission as late from midnight at the start of the day after the deadline.
- Use `BigDecimal` for the calculation and `HALF_UP` to round the grade to one decimal place.
- Keep the raw points in the database and round them to two decimal places before saving.

**Decision:** Use this method in all four places without creating a new class or changing the database schema.

**Why:** A shared calculation avoids different results. Keeping the raw points allows the grade to be recalculated without applying the penalty twice.

**Verification:** The examples from the assignment and edge cases are covered by the tests in the next exchange.

---

### Exchange 3 - Checking the penalty

**Request:** Check the C1 results and make sure they meet the assignment requirements.

**Proposal:** Compare the grades in the grading response, submission details, grade report and CSV. Also check the points saved in the database and test edge cases related to delays and rounding.

**Decision:** Check all four places for each test case.

**Why:** A correct grade in the grading response does not mean the grade is correct everywhere else.

**Verification:** All 11 test cases run on the application passed.

---

### C1 Summary

**Source files changed:**

- `SubmissionController.java`: added the shared calculation for the grade after the penalty.
- `GradeReport.java`: used the shared calculation in the grade report.
- `CsvExport.java`: used the shared calculation in the export.

**How the AI helped:** Identify repeated calculations, suggest a shared method and find edge cases to test.

**What I learned:** The main difficulty was the repeated grade calculation. Keeping this rule in one place reduces the risk of different results. The method stays in the controller to follow the structure required by the assignment.

**Result:** C1 successfully verified.
