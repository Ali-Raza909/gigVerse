package gigverse.bl.domain;

import gigverse.bl.exception.BusinessRuleException;
import org.mindrot.jbcrypt.BCrypt;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

public class Student {

    private final UUID userId;
    private final String name;
    private final String universityEmail;
    private final String universityId;
    private final String universityRollNo;
    private final String program;
    private final String passwordHash;
    private StudentStatus status;
    private LocalDate enrollmentValidUntil;
    private final ClientProfile clientProfile;
    private final FreelancerProfile freelancerProfile;

    Student(UUID userId, String name, String universityEmail, String universityId, String universityRollNo,
            String program, String passwordHash, StudentStatus status, LocalDate enrollmentValidUntil,
            ClientProfile clientProfile, FreelancerProfile freelancerProfile) {
        this.userId = userId;
        this.name = name;
        this.universityEmail = universityEmail;
        this.universityId = universityId;
        this.universityRollNo = universityRollNo;
        this.program = program;
        this.passwordHash = passwordHash;
        this.status = status;
        this.enrollmentValidUntil = enrollmentValidUntil;
        this.clientProfile = clientProfile;
        this.freelancerProfile = freelancerProfile;
    }

    public static Student restore(UUID userId, String name, String universityEmail, String universityId,
                                  String universityRollNo, String program, String passwordHash,
                                  StudentStatus status, LocalDate enrollmentValidUntil,
                                  ClientProfile clientProfile, FreelancerProfile freelancerProfile) {
        return new Student(userId, name, universityEmail, universityId, universityRollNo, program, passwordHash,
                status, enrollmentValidUntil, clientProfile, freelancerProfile);
    }

    public boolean verifyPassword(String password) {
        if (password == null || passwordHash == null) {
            return false;
        }
        return BCrypt.checkpw(password, passwordHash);
    }

    public boolean isEnrollmentValid(Clock clock) {
        return enrollmentValidUntil != null && !LocalDate.now(clock).isAfter(enrollmentValidUntil);
    }

    public void extendValidity(LocalDate newValidUntil) {
        if (newValidUntil == null) {
            throw new BusinessRuleException("Enrollment validity date is required.");
        }
        if (enrollmentValidUntil != null && newValidUntil.isBefore(enrollmentValidUntil)) {
            throw new BusinessRuleException("Enrollment validity date cannot move backwards.");
        }
        this.enrollmentValidUntil = newValidUntil;
        this.status = StudentStatus.VERIFIED;
    }

    public void deactivate() {
        this.status = StudentStatus.INACTIVE;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getUniversityEmail() {
        return universityEmail;
    }

    public String getUniversityId() {
        return universityId;
    }

    public String getUniversityRollNo() {
        return universityRollNo;
    }

    public String getProgram() {
        return program;
    }

    public StudentStatus getStatus() {
        return status;
    }

    public LocalDate getEnrollmentValidUntil() {
        return enrollmentValidUntil;
    }

    public ClientProfile getClientProfile() {
        return clientProfile;
    }

    public FreelancerProfile getFreelancerProfile() {
        return freelancerProfile;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
