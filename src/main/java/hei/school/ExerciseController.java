package hei.school;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ExerciseController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/exercises")
    public List<Exercise> list() {
        return jdbcTemplate.query("SELECT * FROM exercise ORDER BY deadline", (rs, i) -> {
            Exercise e = new Exercise();
            e.setId(rs.getLong("id"));
            e.setTeacherId(rs.getLong("teacher_id"));
            e.setTitle(rs.getString("title"));
            e.setDescription(rs.getString("description"));
            e.setMaxPoints(rs.getDouble("max_points"));
            e.setDeadline(rs.getObject("deadline", LocalDate.class));
            e.setDurationMinutes(rs.getObject("duration_minutes", Integer.class));
            return e;
        });
    }

    @GetMapping("/exercises/{id}")
    public ResponseEntity<?> get(@PathVariable long id) {
        List<Exercise> found = jdbcTemplate.query("SELECT * FROM exercise WHERE id = ?", (rs, i) -> {
            Exercise e = new Exercise();
            e.setId(rs.getLong("id"));
            e.setTeacherId(rs.getLong("teacher_id"));
            e.setTitle(rs.getString("title"));
            e.setDescription(rs.getString("description"));
            e.setMaxPoints(rs.getDouble("max_points"));
            e.setDeadline(rs.getObject("deadline", LocalDate.class));
            e.setDurationMinutes(rs.getObject("duration_minutes", Integer.class));
            return e;
        }, id);
        if (found.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Exercice introuvable"));
        }
        return ResponseEntity.ok(found.get(0));
    }

    @PostMapping("/exercises")
    public ResponseEntity<?> create(@RequestBody Map<String, Object> body) {
        String title = (String) body.get("title");
        if (title == null || title.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Le titre est obligatoire"));
        }
        LocalDate deadline = null;
        if (body.get("deadline") != null) {
            if (!(body.get("deadline") instanceof String dateText)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Date attendue au format AAAA-MM-JJ"));
            }
            try {
                deadline = LocalDate.parse(dateText);
            } catch (DateTimeParseException ex) {
                return ResponseEntity.badRequest().body(Map.of("error", "Date attendue au format AAAA-MM-JJ"));
            }
            if (deadline.isBefore(LocalDate.now())) {
                return ResponseEntity.badRequest().body(Map.of("error", "L'échéance doit être dans le futur"));
            }
        }
        Integer durationMinutes = null;
        if (body.get("durationMinutes") != null) {
            try {
                if (!(body.get("durationMinutes") instanceof Number number)) {
                    throw new NumberFormatException();
                }
                durationMinutes = new BigDecimal(number.toString()).intValueExact();
                if (durationMinutes <= 0) {
                    throw new ArithmeticException();
                }
            } catch (NumberFormatException | ArithmeticException ex) {
                return ResponseEntity.badRequest().body(Map.of("error", "La durée doit être un entier positif"));
            }
        }
        if (deadline == null && durationMinutes == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Une échéance ou une durée est obligatoire"));
        }
        double maxPoints = 20;
        if (body.get("maxPoints") != null) {
            maxPoints = ((Number) body.get("maxPoints")).doubleValue();
        }
        if (maxPoints <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Le barème doit être positif"));
        }
        // TODO: get the logged-in teacher once authentication exists
        long teacherId = 1;
        if (body.get("teacherId") != null) {
            teacherId = ((Number) body.get("teacherId")).longValue();
        }

        Long id = jdbcTemplate.queryForObject(
                "INSERT INTO exercise (teacher_id, title, description, max_points, deadline, duration_minutes) "
                        + "VALUES (?, ?, ?, ?, ?, ?) RETURNING id", Long.class,
                teacherId, title, body.get("description"), maxPoints,
                deadline == null ? null : Date.valueOf(deadline), durationMinutes);

        Map<String, Object> result = new HashMap<>();
        result.put("id", id);
        result.put("title", title);
        result.put("maxPoints", maxPoints);
        result.put("deadline", deadline);
        if (durationMinutes != null) {
            result.put("durationMinutes", durationMinutes);
        }
        System.out.println("Nouvel exercice créé : " + title + " (id " + id + ")");
        return ResponseEntity.status(201).body(result);
    }

    @PostMapping("/exercises/{id}/start")
    public ResponseEntity<?> start(@PathVariable long id, @RequestBody Map<String, Object> body) {
        long studentId;
        try {
            if (!(body.get("studentId") instanceof Number number)) {
                throw new NumberFormatException();
            }
            studentId = new BigDecimal(number.toString()).longValueExact();
            if (studentId <= 0) {
                throw new ArithmeticException();
            }
        } catch (NumberFormatException | ArithmeticException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "studentId doit être un entier positif"));
        }
        List<Map<String, Object>> exercises = jdbcTemplate.queryForList(
                "SELECT duration_minutes FROM exercise WHERE id = ?", id);
        if (exercises.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Exercice introuvable"));
        }
        Integer duration = (Integer) exercises.get(0).get("duration_minutes");
        if (duration == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Cet exercice n'est pas minuté"));
        }
        if (jdbcTemplate.queryForList("SELECT id FROM student WHERE id = ?", studentId).isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Étudiant introuvable"));
        }

        // A second start must not reset the timer, even for simultaneous requests.
        int inserted = jdbcTemplate.update(
                "INSERT INTO exercise_start (exercise_id, student_id, started_at) VALUES (?, ?, ?) "
                        + "ON CONFLICT (exercise_id, student_id) DO NOTHING",
                id, studentId, Timestamp.valueOf(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS)));
        Timestamp storedStart = jdbcTemplate.queryForObject(
                "SELECT started_at FROM exercise_start WHERE exercise_id = ? AND student_id = ?",
                Timestamp.class, id, studentId);
        LocalDateTime startedAt = storedStart.toLocalDateTime();
        return ResponseEntity.status(inserted == 1 ? 201 : 200).body(Map.of(
                "exerciseId", id,
                "studentId", studentId,
                "startedAt", startedAt,
                "durationMinutes", duration,
                "endsAt", new TimeLimit(startedAt, duration).endsAt()));
    }
}
