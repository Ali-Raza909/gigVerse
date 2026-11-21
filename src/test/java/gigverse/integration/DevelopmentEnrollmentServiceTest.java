package gigverse.integration;

import gigverse.bl.exception.NotEnrolledException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DevelopmentEnrollmentServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-21T00:00:00Z"), ZoneOffset.UTC);
    private final DevelopmentEnrollmentService service = new DevelopmentEnrollmentService(clock);

    @Test
    void grantsDemoValidityOnlyForNustAndFast() {
        LocalDate expectedValidity = LocalDate.now(clock).plusMonths(6);

        assertEquals(expectedValidity, service.confirmEnrollment("NUST", "any-roll", "person@nust.edu.pk"));
        assertEquals(expectedValidity, service.confirmEnrollment("fast", "any-roll", "person@nu.edu.pk"));
    }

    @Test
    void rejectsOtherUniversities() {
        assertThrows(
                NotEnrolledException.class,
                () -> service.confirmEnrollment("OTHER", "any-roll", "person@other.edu")
        );
    }
}
