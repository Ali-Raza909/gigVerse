package gigverse.integration;

import gigverse.bl.exception.NotEnrolledException;
import gigverse.bl.spi.EnrollmentService;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;

public final class DevelopmentEnrollmentService implements EnrollmentService {

    private static final Set<String> SUPPORTED_UNIVERSITIES = Set.of("NUST", "FAST");

    private final Clock clock;

    public DevelopmentEnrollmentService(Clock clock) {
        this.clock = clock;
    }

    @Override
    public LocalDate confirmEnrollment(String universityId, String universityRollNo, String universityEmail) {
        if (universityId == null || !SUPPORTED_UNIVERSITIES.contains(universityId.toUpperCase())) {
            throw new NotEnrolledException("Development enrollment is enabled only for NUST and FAST.");
        }
        return LocalDate.now(clock).plusMonths(6);
    }
}
