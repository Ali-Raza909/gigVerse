package gigverse.bl.spi;

import java.time.LocalDate;

public interface EnrollmentService {

    LocalDate confirmEnrollment(String universityId, String universityRollNo, String universityEmail);
}
