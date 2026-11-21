package gigverse.config;

import gigverse.bl.controller.AuthController;
import gigverse.bl.controller.BidController;
import gigverse.bl.controller.ContractController;
import gigverse.bl.controller.GigController;
import gigverse.bl.controller.PaymentController;
import gigverse.bl.controller.ProfileController;
import gigverse.bl.controller.ReviewController;
import gigverse.bl.repository.ContractRepository;
import gigverse.bl.repository.GigRepository;
import gigverse.bl.repository.ReviewRepository;
import gigverse.bl.repository.StudentRepository;
import gigverse.bl.repository.UniversityRepository;
import gigverse.bl.security.SessionContext;
import gigverse.bl.spi.EmailVerificationService;
import gigverse.bl.spi.EnrollmentService;
import gigverse.bl.spi.PaymentGateway;
import gigverse.bl.spi.TokenService;
import gigverse.db.DataSeeder;
import gigverse.db.Database;
import gigverse.db.SchemaInstaller;
import gigverse.db.OracleContractRepository;
import gigverse.db.OracleGigRepository;
import gigverse.db.OracleReviewRepository;
import gigverse.db.OracleStudentRepository;
import gigverse.db.OracleUniversityRepository;
import gigverse.integration.JwtTokenService;

import java.time.Clock;
import java.util.Properties;

public final class AppConfig {

    private final AuthController authController;
    private final ProfileController profileController;
    private final GigController gigController;
    private final BidController bidController;
    private final ContractController contractController;
    private final PaymentController paymentController;
    private final ReviewController reviewController;
    private final SessionContext sessionContext;
    private final gigverse.integration.MockEmailVerificationService mockEmailService;
    private final boolean developmentEnrollment;

    private AppConfig(AuthController authController,
                      ProfileController profileController,
                      GigController gigController,
                      BidController bidController,
                      ContractController contractController,
                      PaymentController paymentController,
                      ReviewController reviewController,
                      SessionContext sessionContext,
                      gigverse.integration.MockEmailVerificationService mockEmailService,
                      boolean developmentEnrollment) {
        this.authController = authController;
        this.profileController = profileController;
        this.gigController = gigController;
        this.bidController = bidController;
        this.contractController = contractController;
        this.paymentController = paymentController;
        this.reviewController = reviewController;
        this.sessionContext = sessionContext;
        this.mockEmailService = mockEmailService;
        this.developmentEnrollment = developmentEnrollment;
    }

    public static AppConfig load() {
        Properties properties = PropertiesLoader.load("app.properties");
        Clock clock = Clock.systemDefaultZone();
        Database db = Database.init(properties);
        SchemaInstaller.install(db);
        DataSeeder.seed(db);

        StudentRepository students = new OracleStudentRepository(db);
        GigRepository gigs = new OracleGigRepository(db);
        ContractRepository contracts = new OracleContractRepository(db);
        ReviewRepository reviews = new OracleReviewRepository(db);
        UniversityRepository universities = new OracleUniversityRepository(db);

        TokenService tokenService = new JwtTokenService(properties.getProperty("jwt.secret"), clock);
        EmailVerificationService emailService = ServiceFactory.email(properties);
        gigverse.integration.MockEmailVerificationService mockEmailService =
                emailService instanceof gigverse.integration.MockEmailVerificationService m ? m : null;
        boolean developmentEnrollment = "dev-email-only".equalsIgnoreCase(properties.getProperty("enrollment", ""));
        if (developmentEnrollment && "mock".equalsIgnoreCase(properties.getProperty("gateway"))) {
            DataSeeder.seedDemoStudents(db, System.getenv("GIGVERSE_DEMO_PASSWORD"), clock);
        }
        EnrollmentService enrollmentService = ServiceFactory.enrollment(properties, db, clock);
        PaymentGateway paymentGateway = ServiceFactory.gateway(properties);

        SessionContext session = new SessionContext(tokenService);

        int expiryDays = Integer.parseInt(properties.getProperty("gig.expiryDays", "30"));
        int milestoneMinDays = Integer.parseInt(properties.getProperty("milestone.minDays", "2"));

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
        ProfileController profileController = new ProfileController(session, students, clock);
        GigController gigController = new GigController(session, students, gigs, clock, expiryDays, db);
        BidController bidController = new BidController(session, students, gigs, contracts, db, clock);
        ContractController contractController = new ContractController(session, contracts, db, clock, milestoneMinDays);
        PaymentController paymentController = new PaymentController(session, contracts, paymentGateway, clock, db, new gigverse.db.OracleCheckoutRepository(db));
        ReviewController reviewController = new ReviewController(session, contracts, reviews, clock, db);

        return new AppConfig(auth, profileController, gigController, bidController, contractController, paymentController, reviewController, session, mockEmailService, developmentEnrollment);
    }

    public AuthController auth() {
        return authController;
    }

    public ProfileController profile() {
        return profileController;
    }

    public GigController gigs() {
        return gigController;
    }

    public BidController bids() {
        return bidController;
    }

    public ContractController contracts() {
        return contractController;
    }

    public PaymentController payments() {
        return paymentController;
    }

    public ReviewController reviews() {
        return reviewController;
    }

    public SessionContext session() {
        return sessionContext;
    }

    public gigverse.integration.MockEmailVerificationService email() {
        return mockEmailService;
    }

    public boolean isDevelopmentEnrollment() {
        return developmentEnrollment;
    }
}
