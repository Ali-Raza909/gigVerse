package gigverse.bl.controller;

import gigverse.bl.domain.Student;
import gigverse.bl.domain.StudentStatus;
import gigverse.bl.domain.University;
import gigverse.bl.dto.LoginResult;
import gigverse.bl.dto.RegistrationData;
import gigverse.bl.exception.AuthenticationException;
import gigverse.bl.exception.BusinessRuleException;
import gigverse.bl.exception.DuplicateException;
import gigverse.bl.exception.NotEnrolledException;
import gigverse.bl.exception.NotFoundException;
import gigverse.bl.exception.ValidationException;
import gigverse.bl.repository.StudentRepository;
import gigverse.bl.repository.UnitOfWork;
import gigverse.bl.repository.UniversityRepository;
import gigverse.bl.security.SessionContext;
import gigverse.bl.spi.EmailVerificationService;
import gigverse.bl.spi.EnrollmentService;
import gigverse.bl.spi.TokenService;
import gigverse.bl.validation.Validator;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class AuthController extends BaseController {

    private final StudentRepository students;
    private final UniversityRepository universities;
    private final EmailVerificationService emailService;
    private final EnrollmentService enrollmentService;
    private final TokenService tokenService;
    private final Clock clock;
    private final UnitOfWork uow;

    private RegistrationData pendingRegistration;
    private University pendingUniversity;

    public AuthController(SessionContext session,
                          StudentRepository students,
                          UniversityRepository universities,
                          EmailVerificationService emailService,
                          EnrollmentService enrollmentService,
                          TokenService tokenService,
                          Clock clock,
                          UnitOfWork uow) {
        super(session);
        this.students = students;
        this.universities = universities;
        this.emailService = emailService;
        this.enrollmentService = enrollmentService;
        this.tokenService = tokenService;
        this.clock = clock;
        this.uow = uow;
    }

    public void openRegistration() {
        pendingRegistration = null;
        pendingUniversity = null;
    }

    public void submitRegistration(RegistrationData regData) {
        if (regData == null) {
            throw new ValidationException("registration", "Registration data is required.");
        }

        validateRegistration(regData);

        String email = regData.universityEmail().trim();
        String rollNo = regData.universityRollNo().trim();
        if (students.existsByEmailOrId(email) || students.existsByEmailOrId(rollNo)) {
            throw new DuplicateException("An account with this email or ID already exists. Please log in.");
        }

        String domain = extractDomain(email);
        University university = universities.findByEmailDomain(domain)
                .orElseThrow(() -> new ValidationException("universityEmail", "University email domain is not recognized."));

        if (!email.toLowerCase(Locale.ROOT).endsWith("@" + university.getEmailDomain().toLowerCase(Locale.ROOT))) {
            throw new ValidationException("universityEmail", "Use your " + university.getEmailDomain() + " email.");
        }

        pendingRegistration = new RegistrationData(
                regData.name().trim(),
                email,
                university.getUniversityId(),
                rollNo,
                regData.program().trim(),
                regData.password()
        );
        pendingUniversity = university;

        emailService.sendVerificationCode(email);
    }

    public Student enterVerificationCode(String code) {
        if (pendingRegistration == null || pendingUniversity == null) {
            throw new BusinessRuleException("No pending registration. Please submit registration first.");
        }
        Validator.of().required("code", code).throwIfInvalid();

        boolean verified = emailService.verifyCode(pendingRegistration.universityEmail(), code.trim());
        if (!verified) {
            throw new ValidationException("code", "Invalid verification code.");
        }

        LocalDate semesterEnd = enrollmentService.confirmEnrollment(
                pendingUniversity.getUniversityId(),
                pendingRegistration.universityRollNo(),
                pendingRegistration.universityEmail()
        );
        if (semesterEnd == null) {
            throw new NotEnrolledException("Student is not enrolled for the current semester.");
        }

        Student student = uow.transactional(() -> {
            Student created = pendingUniversity.createStudent(pendingRegistration, semesterEnd);
            students.save(created);
            return created;
        });

        pendingRegistration = null;
        pendingUniversity = null;
        return student;
    }

    public LoginResult login(String emailOrId, String password) {
        Validator.of()
                .required("emailOrId", emailOrId)
                .required("password", password)
                .throwIfInvalid();

        String identifier = emailOrId.trim();
        Student student = students.findByEmailOrId(identifier)
                .orElseThrow(() -> new AuthenticationException("Invalid credentials."));

        if (!student.verifyPassword(password)) {
            throw new AuthenticationException("Invalid credentials.");
        }

        if (student.getStatus() == StudentStatus.INACTIVE) {
            throw new AuthenticationException("Your account is inactive. Please contact support.");
        }

        if (!student.isEnrollmentValid(clock)) {
            LocalDate semesterEnd = enrollmentService.confirmEnrollment(
                    student.getUniversityId(),
                    student.getUniversityRollNo(),
                    student.getUniversityEmail()
            );
            uow.transactional(() -> {
                student.extendValidity(semesterEnd);
                students.save(student);
                return null;
            });
        }

        String token = tokenService.issueToken(
                student.getUserId(),
                List.of("CLIENT", "FREELANCER"),
                student.getEnrollmentValidUntil()
        );
        session.start(token);
        return new LoginResult(student.getUserId(), student.getName());
    }

    private void validateRegistration(RegistrationData data) {
        Validator validator = Validator.of()
                .required("name", data.name())
                .maxLength("name", data.name(), 100)
                .required("universityEmail", data.universityEmail())
                .required("universityRollNo", data.universityRollNo())
                .maxLength("universityRollNo", data.universityRollNo(), 30)
                .required("program", data.program())
                .maxLength("program", data.program(), 80)
                .required("password", data.password());
        validator.throwIfInvalid();

        String password = data.password();
        if (password.length() < 8 || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new ValidationException("password", "Password must be at least 8 characters and include a letter and a digit.");
        }
    }

    private String extractDomain(String email) {
        if (email == null || !email.contains("@")) {
            throw new ValidationException("universityEmail", "Enter a valid university email address.");
        }
        return email.substring(email.indexOf('@') + 1);
    }
}
