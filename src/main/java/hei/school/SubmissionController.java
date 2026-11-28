package hei.school;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SubmissionController {

    private static final Logger LOG = LoggerFactory.getLogger(SubmissionController.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JavaMailSender mailSender;

    // Shared by the correction, transcript and CSV until the architecture is refactored.
    static BigDecimal gradeOutOf20(BigDecimal points, BigDecimal maxPoints,
                                  LocalDate deadline, LocalDateTime submittedAt) {
        long daysLate = 0;
        if (deadline != null && submittedAt.toLocalDate().isAfter(deadline)) {
            LocalDateTime limit = deadline.plusDays(1).atStartOfDay();
            Duration delay = Duration.between(limit, submittedAt);
            daysLate = delay.toDays();
            if (!delay.minusDays(daysLate).isZero()) {
                daysLate++;
            }
            // Midnight is already outside the deadline day.
            daysLate = Math.max(1, daysLate);
        }
        BigDecimal kept = BigDecimal.ONE.subtract(BigDecimal.valueOf(Math.min(daysLate, 5), 1));
        return points.multiply(BigDecimal.valueOf(20)).multiply(kept)
                .divide(maxPoints, 1, RoundingMode.HALF_UP);
    }

    @PostMapping("/exercises/{id}/submissions")
    public ResponseEntity<?> submit(@PathVariable long id, @RequestBody Map<String, Object> body) {
        if (body.get("studentId") == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "studentId est obligatoire"));
        }
        long studentId = ((Number) body.get("studentId")).longValue();
        String content = (String) body.get("content");
        String repoUrl = (String) body.get("repoUrl");
        if ((content == null || content.isBlank()) && (repoUrl == null || repoUrl.isBlank())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Il faut du code ou un lien vers un dépôt GitHub"));
        }
        if (repoUrl != null && !repoUrl.isBlank() && !repoUrl.startsWith("https://github.com/")) {
            return ResponseEntity.badRequest().body(Map.of("error", "Le lien doit pointer vers GitHub"));
        }

        List<Map<String, Object>> exercises = jdbcTemplate.queryForList("SELECT * FROM exercise WHERE id = ?", id);
        if (exercises.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Exercice introuvable"));
        }
        List<Map<String, Object>> students = jdbcTemplate.queryForList("SELECT * FROM student WHERE id = ?", studentId);
        if (students.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Étudiant introuvable"));
        }
        Integer already = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM submission WHERE exercise_id = ? AND student_id = ?", Integer.class, id, studentId);
        if (already != null && already > 0) {
            return ResponseEntity.status(409).body(Map.of("error", "Cet étudiant a déjà soumis cet exercice"));
        }

        java.sql.Date storedDeadline = (java.sql.Date) exercises.get(0).get("deadline");
        LocalDate deadline = storedDeadline == null ? null : storedDeadline.toLocalDate();
        Integer duration = (Integer) exercises.get(0).get("duration_minutes");
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        if (duration != null) {
            List<Map<String, Object>> starts = jdbcTemplate.queryForList(
                    "SELECT started_at FROM exercise_start WHERE exercise_id = ? AND student_id = ?", id, studentId);
            if (starts.isEmpty()) {
                return ResponseEntity.status(422).body(Map.of("error", "Démarrez l'exercice avant de soumettre"));
            }
            LocalDateTime startedAt = ((Timestamp) starts.get(0).get("started_at")).toLocalDateTime();
            if (now.isAfter(startedAt.plusMinutes(duration))) {
                return ResponseEntity.status(422).body(Map.of("error", "Durée de l'exercice dépassée"));
            }
        }
        boolean late = deadline != null && now.toLocalDate().isAfter(deadline);

        Long submissionId = jdbcTemplate.queryForObject(
                "INSERT INTO submission (exercise_id, student_id, content, repo_url, submitted_at) "
                        + "VALUES (?, ?, ?, ?, ?) RETURNING id", Long.class,
                id, studentId, content, repoUrl, Timestamp.valueOf(now));

        Map<String, Object> result = new HashMap<>();
        result.put("id", submissionId);
        result.put("submittedAt", now);
        result.put("late", late);
        result.put("message", late ? "Soumission enregistrée, mais en retard" : "Soumission enregistrée");
        return ResponseEntity.status(201).body(result);
    }

    @GetMapping("/submissions/{id}")
    public ResponseEntity<?> get(@PathVariable long id) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT s.*, e.title, e.deadline, e.max_points FROM submission s JOIN exercise e ON e.id = s.exercise_id WHERE s.id = ?",
                id);
        if (rows.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Soumission introuvable"));
        }
        Map<String, Object> row = rows.get(0);
        java.sql.Date storedDeadline = (java.sql.Date) row.get("deadline");
        LocalDate deadline = storedDeadline == null ? null : storedDeadline.toLocalDate();
        LocalDateTime submittedAt = ((Timestamp) row.get("submitted_at")).toLocalDateTime();

        Map<String, Object> result = new HashMap<>();
        result.put("id", row.get("id"));
        result.put("exercise", row.get("title"));
        result.put("studentId", row.get("student_id"));
        result.put("content", row.get("content"));
        result.put("repoUrl", row.get("repo_url"));
        result.put("submittedAt", submittedAt);
        result.put("late", deadline != null && submittedAt.toLocalDate().isAfter(deadline));
        if (row.get("raw_points") != null) {
            BigDecimal raw = (BigDecimal) row.get("raw_points");
            BigDecimal max = (BigDecimal) row.get("max_points");
            result.put("rawPoints", raw);
            result.put("grade", gradeOutOf20(raw, max, deadline, submittedAt));
            result.put("feedback", row.get("feedback"));
        }
        return ResponseEntity.ok(result);
    }

    @PutMapping("/submissions/{id}/grade")
    public ResponseEntity<?> grade(@PathVariable long id, @RequestBody Map<String, Object> body) {
        if (!(body.get("points") instanceof Number number)) {
            return ResponseEntity.badRequest().body(Map.of("error", "points doit être un nombre"));
        }
        BigDecimal points;
        try {
            points = new BigDecimal(number.toString());
        } catch (NumberFormatException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "points doit être un nombre fini"));
        }
        String feedback = (String) body.get("feedback");

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT s.*, e.title, e.deadline, e.max_points, st.full_name, st.email, st.phone "
                        + "FROM submission s JOIN exercise e ON e.id = s.exercise_id JOIN student st ON st.id = s.student_id "
                        + "WHERE s.id = ?",
                id);
        if (rows.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Soumission introuvable"));
        }
        Map<String, Object> row = rows.get(0);
        BigDecimal max = (BigDecimal) row.get("max_points");
        if (points.signum() < 0 || points.compareTo(max) > 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Les points doivent être entre 0 et " + max));
        }

        // Match the NUMERIC(5, 2) column so every view uses the persisted points.
        points = points.setScale(2, RoundingMode.HALF_UP);
        java.sql.Date storedDeadline = (java.sql.Date) row.get("deadline");
        LocalDate deadline = storedDeadline == null ? null : storedDeadline.toLocalDate();
        LocalDateTime submittedAt = ((Timestamp) row.get("submitted_at")).toLocalDateTime();
        boolean late = deadline != null && submittedAt.toLocalDate().isAfter(deadline);
        BigDecimal grade = gradeOutOf20(points, max, deadline, submittedAt);

        jdbcTemplate.update("UPDATE submission SET raw_points = ?, feedback = ?, graded_at = now() WHERE id = ?",
                points, feedback, id);

        // notify the student by email
        String fullName = (String) row.get("full_name");
        String firstName = fullName.split(" ")[0];
        String title = (String) row.get("title");
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("notes@kilasy.test");
        message.setTo((String) row.get("email"));
        message.setSubject("Kilasy : nouvelle note pour " + title);
        String text = "Bonjour " + firstName + ",\n\n"
                + "Ta note pour « " + title + " » est disponible : " + grade + "/20.\n";
        if (feedback != null && !feedback.isBlank()) {
            text += "\nCommentaire de l'enseignant : " + feedback + "\n";
        }
        text += "\nL'équipe Kilasy";
        message.setText(text);
        mailSender.send(message);
        System.out.println("Email de note envoyé à " + row.get("email"));
        notifyBySms((String) row.get("phone"), title, grade, id);

        Map<String, Object> result = new HashMap<>();
        result.put("id", id);
        result.put("rawPoints", points);
        result.put("maxPoints", max);
        result.put("grade", grade);
        result.put("late", late);
        result.put("feedback", feedback);
        return ResponseEntity.ok(result);
    }

    private void notifyBySms(String phone, String title, BigDecimal grade, long submissionId) {
        if (phone == null || phone.isBlank()) {
            LOG.warn("SMS ignoré : numéro absent pour la soumission {}", submissionId);
            return;
        }
        try {
            sendSms(phone, title, grade);
        } catch (RuntimeException ex) {
            // The grade is already persisted; an optional notification must not hide it.
            LOG.warn("Échec SMS pour la soumission {}", submissionId, ex);
        }
    }

    private void sendSms(String phone, String title, BigDecimal grade) {
        if (Boolean.parseBoolean(System.getenv("KILASY_SMS_FAIL"))) {
            throw new IllegalStateException("Panne SMS simulée");
        }
        LOG.info("[SMS] {} : Votre note pour « {} » est disponible : {}/20.",
                phone, title, grade.toPlainString().replace('.', ','));
    }
}
