package gigverse.bl.domain;

import gigverse.bl.dto.RegistrationData;
import gigverse.bl.exception.ValidationException;
import org.mindrot.jbcrypt.BCrypt;

import java.time.LocalDate;
import java.util.UUID;

public class University {

    private final String universityId;
    private final String name;
    private final String emailDomain;

    public University(String universityId, String name, String emailDomain) {
        this.universityId = universityId;
        this.name = name;
        this.emailDomain = emailDomain;
    }

    public Student createStudent(RegistrationData data, LocalDate enrollmentValidUntil) {
        String email = data.universityEmail();
        if (email == null || emailDomain == null
                || !email.toLowerCase().endsWith("@" + emailDomain.toLowerCase())) {
            throw new ValidationException("universityEmail", "Use your " + emailDomain + " email.");
        }

        UUID userId = UUID.randomUUID();
        String passwordHash = BCrypt.hashpw(data.password(), BCrypt.gensalt());
        ClientProfile clientProfile = new ClientProfile(userId, universityId);
        FreelancerProfile freelancerProfile = new FreelancerProfile(userId);

        return new Student(
                userId,
                data.name(),
                email,
                universityId,
                data.universityRollNo(),
                data.program(),
                passwordHash,
                StudentStatus.VERIFIED,
                enrollmentValidUntil,
                clientProfile,
                freelancerProfile
        );
    }

    public String getUniversityId() {
        return universityId;
    }

    public String getName() {
        return name;
    }

    public String getEmailDomain() {
        return emailDomain;
    }
}
