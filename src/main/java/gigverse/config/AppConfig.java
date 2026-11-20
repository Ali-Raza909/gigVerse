package gigverse.config;

import gigverse.bl.controller.AuthController;
import gigverse.bl.repository.GigRepository;
import gigverse.bl.repository.ReviewRepository;
import gigverse.bl.repository.StudentRepository;
import gigverse.bl.repository.UniversityRepository;
import gigverse.bl.security.SessionContext;
import gigverse.bl.spi.EmailVerificationService;
import gigverse.bl.spi.EnrollmentService;
import gigverse.bl.spi.PaymentGateway;
import gigverse.bl.spi.TokenService;
import gigverse.db.Database;
import gigverse.db.OracleGigRepository;
import gigverse.db.OracleReviewRepository;
import gigverse.db.OracleStudentRepository;
import gigverse.db.OracleUniversityRepository;
import gigverse.integration.JwtTokenService;

import java.time.Clock;
import java.util.Properties;

public final class AppConfig {

    private final AuthController authController;
    private final SessionContext sessionContext;

    private AppConfig(AuthController authController, SessionContext sessionContext) {
        this.authController = authController;
        this.sessionContext = sessionContext;
    }

    public static AppConfig load() {
        Properties properties = PropertiesLoader.load("app.properties");
        Clock clock = Clock.systemDefaultZone();
        Database db = Database.init(properties);

        StudentRepository students = new OracleStudentRepository(db);
        GigRepository gigs = new OracleGigRepository(db);
        ReviewRepository reviews = new OracleReviewRepository(db);
        UniversityRepository universities = new OracleUniversityRepository(db);

        TokenService tokenService = new JwtTokenService(properties.getProperty("jwt.secret"), clock);
        EmailVerificationService emailService = ServiceFactory.email(properties);
        EnrollmentService enrollmentService = ServiceFactory.enrollment(properties, db);
        PaymentGateway paymentGateway = ServiceFactory.gateway(properties);

        SessionContext session = new SessionContext(tokenService);
        AuthController auth = new AuthController(
                session,
                students,
                universities,
                emailService,
                enrollmentService,
                tokenService,
                clock,
                db
        );

        return new AppConfig(auth, session);
    }

    public AuthController auth() {
        return authController;
    }

    public SessionContext session() {
        return sessionContext;
    }
}
