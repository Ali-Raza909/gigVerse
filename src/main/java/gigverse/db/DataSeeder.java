package gigverse.db;

import java.sql.PreparedStatement;
import java.sql.SQLException;

public final class DataSeeder {

    private DataSeeder() {
    }

    public static void seed(Database db) {
        db.withConnection(connection -> {
            seedUniversities(connection);
            seedSkills(connection);
            return null;
        });
    }

    public static void seedDemoStudents(Database db, String password, java.time.Clock clock) {
        if (password == null || password.isBlank()) return;
        if (password.length() < 8) throw new IllegalArgumentException("GIGVERSE_DEMO_PASSWORD must contain at least 8 characters.");
        var students = new OracleStudentRepository(db);
        var university = new gigverse.bl.domain.University("NUST", "NUST", "nust.edu.pk");
        var today = java.time.LocalDate.now(clock);
        db.transactional(() -> {
            for (String name : java.util.List.of("omar", "sara", "zain")) {
                String email = name + "@nust.edu.pk";
                if (students.existsByEmailOrId(email) || students.existsByEmailOrId(name)) continue;
                var data = new gigverse.bl.dto.RegistrationData(name, email, "NUST", name, "CS", password);
                var student = university.createStudent(data, name.equals("zain") ? today.minusDays(1) : today.plusMonths(6));
                if (name.equals("sara")) {
                    var fp = student.getFreelancerProfile();
                    students.findAllSkills().stream().filter(s -> s.getName().equals("Java")).forEach(fp::addSkill);
                    fp.setPayoutAccount(gigverse.bl.domain.PayoutAccount.restore("DEMO-SARA", "Sara", "Demo"));
                }
                students.save(student);
            }
        });
    }

    private static void seedUniversities(java.sql.Connection connection) throws SQLException {
        merge(connection,
                "MERGE INTO universities u "
                        + "USING (SELECT CAST(? AS VARCHAR2(20)) university_id, CAST(? AS VARCHAR2(120)) name, CAST(? AS VARCHAR2(80)) email_domain FROM dual) src "
                        + "ON (u.university_id = src.university_id) "
                        + "WHEN NOT MATCHED THEN INSERT (university_id, name, email_domain) "
                        + "VALUES (src.university_id, src.name, src.email_domain)",
                "NUST", "National University of Sciences and Technology", "nust.edu.pk");
        merge(connection,
                "MERGE INTO universities u "
                        + "USING (SELECT CAST(? AS VARCHAR2(20)) university_id, CAST(? AS VARCHAR2(120)) name, CAST(? AS VARCHAR2(80)) email_domain FROM dual) src "
                        + "ON (u.university_id = src.university_id) "
                        + "WHEN NOT MATCHED THEN INSERT (university_id, name, email_domain) "
                        + "VALUES (src.university_id, src.name, src.email_domain)",
                "FAST", "FAST National University", "nu.edu.pk");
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
                + "USING (SELECT CAST(? AS VARCHAR2(60)) name FROM dual) src "
                + "ON (UPPER(s.name) = UPPER(src.name)) "
                + "WHEN NOT MATCHED THEN INSERT (name) VALUES (src.name)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name);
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
