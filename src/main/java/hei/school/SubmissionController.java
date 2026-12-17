package hei.school;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SubmissionController {

    private final JdbcTemplate jdbcTemplate;
    private final GradingService gradingService;

    public SubmissionController(JdbcTemplate jdbcTemplate, GradingService gradingService) {
        this.jdbcTemplate = jdbcTemplate;
        this.gradingService = gradingService;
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
            SubmissionWindow timeLimit = new TimeLimit(startedAt, duration);
            if (timeLimit.isLate(now)) {
                return ResponseEntity.status(422).body(Map.of("error", "Durée de l'exercice dépassée"));
            }
        }
        SubmissionWindow fixedDeadline = new FixedDeadline(deadline);
        boolean late = fixedDeadline.isLate(now);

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
        result.put("late", new FixedDeadline(deadline).isLate(submittedAt));
        if (row.get("raw_points") != null) {
            BigDecimal raw = (BigDecimal) row.get("raw_points");
            BigDecimal max = (BigDecimal) row.get("max_points");
            result.put("rawPoints", raw);
            result.put("grade", GradeCalculator.outOf20(raw, max, deadline, submittedAt));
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

        Optional<GradingService.Result> graded;
        try {
            graded = gradingService.grade(id, points, feedback);
        } catch (GradingService.InvalidPointsException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
        if (graded.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Soumission introuvable"));
        }

        GradingService.Result grade = graded.get();
        Map<String, Object> result = new HashMap<>();
        result.put("id", grade.id());
        result.put("rawPoints", grade.rawPoints());
        result.put("maxPoints", grade.maxPoints());
        result.put("grade", grade.grade());
        result.put("late", grade.late());
        result.put("feedback", grade.feedback());
        return ResponseEntity.ok(result);
    }
}
