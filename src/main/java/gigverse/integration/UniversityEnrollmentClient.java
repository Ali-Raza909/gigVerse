package gigverse.integration;

import gigverse.bl.exception.ExternalServiceException;
import gigverse.bl.exception.NotEnrolledException;
import gigverse.bl.spi.EnrollmentService;
import gigverse.db.Database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class UniversityEnrollmentClient implements EnrollmentService {

    private final Database db;

    public UniversityEnrollmentClient(Database db) {
        this.db = db;
    }

    @Override
    public LocalDate confirmEnrollment(String universityId, String universityRollNo, String universityEmail) {
        String sql = "SELECT semester_end, enrolled FROM uni_enrollment_feed "
                + "WHERE university_id = ? AND university_roll_no = ? "
                + "AND LOWER(university_email) = LOWER(?) "
                + "AND enrolled = 1 AND semester_end >= TRUNC(SYSDATE)";
        return db.withConnection(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, universityId);
                ps.setString(2, universityRollNo);
                ps.setString(3, universityEmail);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new NotEnrolledException("Student is not enrolled for the current semester.");
                    }
                    int enrolled = rs.getInt("enrolled");
                    if (enrolled != 1) {
                        throw new NotEnrolledException("Student is not enrolled for the current semester.");
                    }
                    return rs.getObject("semester_end", LocalDate.class);
                }
            } catch (SQLException e) {
                throw new ExternalServiceException("Enrollment service is unavailable. Please try again later.", e);
            }
        });
    }
}
