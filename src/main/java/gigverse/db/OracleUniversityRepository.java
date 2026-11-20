package gigverse.db;

import gigverse.bl.domain.University;
import gigverse.bl.repository.UniversityRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class OracleUniversityRepository implements UniversityRepository {

    private final Database db;

    public OracleUniversityRepository(Database db) {
        this.db = db;
    }

    @Override
    public Optional<University> findById(String universityId) {
        String sql = "SELECT university_id, name, email_domain FROM universities WHERE university_id = ?";
        return db.withConnection(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, universityId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(map(rs));
                }
            }
        });
    }

    @Override
    public Optional<University> findByEmailDomain(String emailDomain) {
        String sql = "SELECT university_id, name, email_domain FROM universities WHERE LOWER(email_domain) = LOWER(?)";
        return db.withConnection(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, emailDomain);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(map(rs));
                }
            }
        });
    }

    private University map(ResultSet rs) throws SQLException {
        return new University(
                rs.getString("university_id"),
                rs.getString("name"),
                rs.getString("email_domain")
        );
    }
}
