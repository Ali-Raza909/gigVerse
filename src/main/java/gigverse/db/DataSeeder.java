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

    private static void merge(java.sql.Connection connection, String sql, String... params) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }
}
