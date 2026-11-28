# AI Journal - Kilasy

**Tool used:** OpenAI Codex

## C2 - SMS notification

### Exchange 1 - Adding the SMS notification

**Request:** Analyse how a grade is published and find a simple way to add an SMS notification without reorganising the code.

**Proposal:** The student's phone number is already loaded in `SubmissionController.java`. Keep the existing email and add two methods:

- `notifyBySms()`: check the phone number and handle sending errors.
- `sendSms()`: display the SMS in the application logs using the grade after the late penalty.

If the phone number is missing, skip the SMS.

**Decision:** Keep both methods in the existing controller without adding a new class or changing the database.

**Why:** A separate sending method makes it possible to change the SMS provider without changing the grading method.

**Verification:** Review of the notification code and the changes in `SubmissionController.java`.

---

### Exchange 2 - Handling SMS failures

**Request:** Make sure an SMS failure does not affect the published grade or the late penalty from C1.

**Proposal:** Send the SMS after saving the grade and sending the email. Use a `try/catch` to log sending errors without stopping the grading request. Use `KILASY_SMS_FAIL` to simulate a provider failure.

**Decision:** Keep the grade calculation unchanged and handle SMS errors separately.

**Why:** A failed SMS should not make a successful grading request fail.

**Verification:** The grading test passed. The grade was 14.4/20 in the grading response, submission details, grade report and CSV. The database kept the original 16 points. The email, SMS log and failure test still need to be confirmed.

---

### C2 Summary

**Source file changed:**

- `SubmissionController.java`: added SMS notification and error handling.

**How the AI helped:** Find where to add the SMS, separate the sending code and suggest a way to simulate a failure.

**What I learned:** Sending a notification and saving a grade are two different actions. Keeping them separate makes errors easier to handle and the sending code easier to change.

**Result:** The grading test passed.
