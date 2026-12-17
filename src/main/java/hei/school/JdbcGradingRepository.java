package hei.school;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcGradingRepository implements GradingRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcGradingRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<SubmissionToGrade> find(long submissionId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT e.title, e.deadline, e.max_points, s.submitted_at, "
                        + "st.full_name, st.email, st.phone "
                        + "FROM submission s JOIN exercise e ON e.id = s.exercise_id "
                        + "JOIN student st ON st.id = s.student_id WHERE s.id = ?",
                submissionId);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        Map<String, Object> row = rows.getFirst();
        Date deadline = (Date) row.get("deadline");
        return Optional.of(new SubmissionToGrade(
                (BigDecimal) row.get("max_points"),
                deadline == null ? null : deadline.toLocalDate(),
                ((Timestamp) row.get("submitted_at")).toLocalDateTime(),
                (String) row.get("full_name"), (String) row.get("email"),
                (String) row.get("phone"), (String) row.get("title")));
    }

    @Override
    public void save(long submissionId, BigDecimal points, String feedback) {
        jdbcTemplate.update(
                "UPDATE submission SET raw_points = ?, feedback = ?, graded_at = now() WHERE id = ?",
                points, feedback, submissionId);
    }
}
