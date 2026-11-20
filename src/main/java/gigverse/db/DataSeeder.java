package gigverse.db;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;

public final class DataSeeder {

    private DataSeeder() {
    }

    public static void seed(Database db) {
        db.withConnection(connection -> {
            seedUniversities(connection);
            seedEnrollmentFeed(connection);
            seedSkills(connection);
            return null;
        });
    }

    private static void seedUniversities(java.sql.Connection connection) throws SQLException {
        merge(connection,
                "MERGE INTO universities u "
                        + "USING (SELECT ? university_id, ? name, ? email_domain FROM dual) src "
                        + "ON (u.university_id = src.university_id) "
                        + "WHEN NOT MATCHED THEN INSERT (university_id, name, email_domain) "
                        + "VALUES (src.university_id, src.name, src.email_domain)",
                "NUST", "National University of Sciences and Technology", "nust.edu.pk");
        merge(connection,
                "MERGE INTO universities u "
                        + "USING (SELECT ? university_id, ? name, ? email_domain FROM dual) src "
                        + "ON (u.university_id = src.university_id) "
                        + "WHEN NOT MATCHED THEN INSERT (university_id, name, email_domain) "
                        + "VALUES (src.university_id, src.name, src.email_domain)",
                "FAST", "FAST National University", "nu.edu.pk");
    }

    private static void seedEnrollmentFeed(java.sql.Connection connection) throws SQLException {
        LocalDate semesterEnd = LocalDate.now().plusMonths(6);
        seedEnrollment(connection, "NUST", "CS-001", "alice@nust.edu.pk", semesterEnd, 1);
        seedEnrollment(connection, "NUST", "CS-002", "bob@nust.edu.pk", semesterEnd, 1);
        seedEnrollment(connection, "FAST", "SE-001", "charlie@nu.edu.pk", semesterEnd, 1);
    }

    private static void seedSkills(java.sql.Connection connection) throws SQLException {
        seedSkill(connection, "Java");
        seedSkill(connection, "JavaFX");
        seedSkill(connection, "SQL");
        seedSkill(connection, "Python");
        seedSkill(connection, "Web Development");
        seedSkill(connection, "Graphic Design");
    }

    private static void seedSkill(java.sql.Connection connection, String name) throws SQLException {
        String sql = "MERGE INTO skills s "
                + "USING (SELECT ? name FROM dual) src "
                + "ON (UPPER(s.name) = UPPER(src.name)) "
                + "WHEN NOT MATCHED THEN INSERT (name) VALUES (src.name)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.executeUpdate();
        }
    }

    private static void seedEnrollment(java.sql.Connection connection,
                                       String universityId,
                                       String rollNo,
                                       String email,
                                       LocalDate semesterEnd,
                                       int enrolled) throws SQLException {
        String sql = "MERGE INTO uni_enrollment_feed f "
                + "USING (SELECT ? university_id, ? university_roll_no, ? university_email, ? semester_end, ? enrolled FROM dual) src "
                + "ON (f.university_id = src.university_id AND f.university_roll_no = src.university_roll_no) "
                + "WHEN MATCHED THEN UPDATE SET f.university_email = src.university_email, "
                + "f.semester_end = src.semester_end, f.enrolled = src.enrolled "
                + "WHEN NOT MATCHED THEN INSERT (university_id, university_roll_no, university_email, semester_end, enrolled) "
                + "VALUES (src.university_id, src.university_roll_no, src.university_email, src.semester_end, src.enrolled)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, universityId);
            ps.setString(2, rollNo);
            ps.setString(3, email);
            ps.setDate(4, Date.valueOf(semesterEnd));
            ps.setInt(5, enrolled);
            ps.executeUpdate();
        }
    }

    private static void merge(java.sql.Connection connection, String sql, String... params) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }
}
