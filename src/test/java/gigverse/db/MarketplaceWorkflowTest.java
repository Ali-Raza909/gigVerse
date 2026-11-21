package gigverse.db;

import gigverse.bl.controller.*;
import gigverse.bl.domain.*;
import gigverse.bl.dto.*;
import gigverse.bl.exception.*;
import gigverse.bl.security.SessionContext;
import gigverse.bl.spi.PaymentGateway;
import gigverse.integration.*;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class MarketplaceWorkflowTest {
    private final Clock clock = Clock.systemUTC();
    private final LocalDate today = LocalDate.now(clock);
    private final BigDecimal ten = BigDecimal.TEN;
    private Database db;
    private OracleStudentRepository students;
    private GigController gigs;
    private BidController bids;
    private ContractController contracts;
    private AuthController auth;
    private PaymentController payments;
    private ReviewController reviews;
    private final TestGateway gateway = new TestGateway();
    private long javaSkill;
    private final String password = "DemoPass42";

    @BeforeEach void prepare() {
        Properties props = new Properties();
        props.setProperty("db.url", "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=Oracle;DB_CLOSE_DELAY=-1");
        props.setProperty("db.user", "sa");
        props.setProperty("db.password", "");
        db = new Database(props);
        SchemaInstaller.install(db);
        DataSeeder.seed(db);
        DataSeeder.seedDemoStudents(db, password, clock);
        students = new OracleStudentRepository(db);
        var gigRepo = new OracleGigRepository(db);
        var contractRepo = new OracleContractRepository(db);
        var tokens = new JwtTokenService("a-test-secret-for-workflow-tests-only", clock);
        var session = new SessionContext(tokens);
        auth = new AuthController(session, students, new OracleUniversityRepository(db), new MockEmailVerificationService(),
                new DevelopmentEnrollmentService(clock), tokens, clock, db);
        gigs = new GigController(session, students, gigRepo, clock, 30, db);
        bids = new BidController(session, students, gigRepo, contractRepo, db, clock);
        contracts = new ContractController(session, contractRepo, db, clock, 2);
        payments = new PaymentController(session, contractRepo, gateway, clock, db, new OracleCheckoutRepository(db));
        reviews = new ReviewController(session, contractRepo, new OracleReviewRepository(db), clock, db);
        javaSkill = students.findAllSkills().stream().filter(s -> s.getName().equals("Java")).findFirst().orElseThrow().getSkillId();
    }

    private void login(String name) { auth.login(name, password); }

    private long postAndBid() {
        login("omar");
        gigs.submitGig(new GigData("Java project", "Design a screen", "Software", ten, ten, today.plusDays(14), Set.of(javaSkill)));
        long id = gigs.myGigs().getFirst().gigId();
        login("sara");
        assertEquals(id, gigs.browseGigs().getFirst().gigId());
        bids.startBid(id);
        bids.submitBid(new BidData(ten, 5, "Ready to help", false));
        login("omar");
        bids.openMyGig(id);
        return id;
    }

    @Test void twoStudentsCanCompleteWorkAndRetryPayoutWithoutAnotherCharge() {
        long gig = postAndBid();
        var summary = bids.acceptBid(bids.openMyGig(gig).getFirst().bidId());
        long contract = summary.contractId();
        login("zain");
        assertThrows(AuthorizationException.class, () -> contracts.confirmBidAcceptance(summary.bidId()));
        login("omar");
        assertThrows(BusinessRuleException.class, () -> contracts.addMilestone(contract,
                new MilestoneData("Invalid", "", today.plusDays(15), ten)));
        contracts.addMilestone(contract, new MilestoneData("Draft", "", today.plusDays(5), ten));
        contracts.removeDraft(contract, contracts.milestones(contract).getFirst().id());
        contracts.addMilestone(contract, new MilestoneData("Delivery", "Source and tests", today.plusDays(5), ten));
        contracts.proposeMilestones(contract);
        login("sara");
        assertTrue(gigs.myBids().getFirst().contains("ACCEPTED"));
        long id = contracts.milestones(contract).getFirst().id();
        contracts.agreeMilestones(contract);
        contracts.confirmContract(contract);
        login("omar");
        assertThrows(BusinessRuleException.class, () -> payments.startCheckout(id));
        assertEquals(0, gateway.started);
        login("sara");
        contracts.submitWork(id, "v1.zip", "Initial version");
        login("omar");
        assertEquals("v1.zip", payments.openSubmittedMilestone(id).deliverable());
        payments.requestRevision(id);
        login("sara");
        contracts.submitWork(id, "v2.zip", "Requested changes");
        login("omar");
        assertEquals("v2.zip", payments.openSubmittedMilestone(id).deliverable());
        assertEquals(payments.startCheckout(id), payments.startCheckout(id));
        assertEquals(1, gateway.started);
        assertThrows(ExternalServiceException.class, () -> payments.approveAndPay(id, true));
        assertEquals(MilestoneStatus.SUBMITTED, contracts.milestones(contract).getFirst().status());
        gateway.failPayout = true;
        assertThrows(ExternalServiceException.class, () -> payments.approveAndPay(id, false));
        assertEquals("PAYOUT_PENDING", payments.openSubmittedMilestone(id).status());
        gateway.failPayout = false;
        payments.approveAndPay(id, false);
        payments.approveAndPay(id, false);
        assertEquals(1, gateway.confirmed);
        assertEquals(1, gateway.paidOut);
        assertEquals("PAID", payments.openSubmittedMilestone(id).status());
        assertEquals(ContractStatus.COMPLETED, contracts.myContracts().getFirst().status());
        reviews.submitReview(contract, 5, "Good work");
        login("sara");
        reviews.submitReview(contract, 4, "Clear brief");
        assertEquals(5, students.findByEmailOrId("sara").orElseThrow().getFreelancerProfile().getAverageRating());
        assertEquals(4, students.findByEmailOrId("omar").orElseThrow().getClientProfile().getAverageRating());
    }

    @Test void acceptanceRechecksEligibilityAndExpiryWithoutBrowsing() {
        long gig = postAndBid();
        long bid = bids.openMyGig(gig).getFirst().bidId();
        sql("DELETE FROM payout_accounts");
        assertThrows(BusinessRuleException.class, () -> bids.acceptBid(bid));
        sql("INSERT INTO payout_accounts SELECT user_id, 'Demo', 'Sara', 'Mock' FROM students WHERE university_roll_no='sara'");
        sql("UPDATE students SET status='INACTIVE' WHERE university_roll_no='sara'");
        assertThrows(BusinessRuleException.class, () -> bids.acceptBid(bid));
        sql("UPDATE students SET status='VERIFIED' WHERE university_roll_no='sara'");
        sql("UPDATE gigs SET expiry_date=TIMESTAMP '2000-01-01 00:00:00'");
        assertThrows(BusinessRuleException.class, () -> bids.acceptBid(bid));
        assertTrue(contracts.myContracts().isEmpty());
    }

    @Test void reusedGatewayReferenceCannotPayAnotherMilestone() {
        long gig = postAndBid();
        long contract = bids.acceptBid(bids.openMyGig(gig).getFirst().bidId()).contractId();
        contracts.addMilestone(contract, new MilestoneData("Design", "", today.plusDays(3), BigDecimal.valueOf(4)));
        contracts.addMilestone(contract, new MilestoneData("Build", "", today.plusDays(7), BigDecimal.valueOf(6)));
        contracts.proposeMilestones(contract);
        login("sara");
        contracts.agreeMilestones(contract);
        contracts.confirmContract(contract);
        var stages = contracts.milestones(contract);
        long first = stages.getFirst().id();
        long second = stages.getLast().id();
        contracts.submitWork(first, "design.zip", "");
        contracts.submitWork(second, "build.zip", "");
        login("omar");
        gateway.fixedTracker = "duplicate-reference";
        payments.startCheckout(first);
        payments.approveAndPay(first, false);
        assertThrows(RepositoryException.class, () -> payments.startCheckout(second));
        assertThrows(BusinessRuleException.class, () -> payments.approveAndPay(second, false));
        assertEquals("SUBMITTED", payments.openSubmittedMilestone(second).status());
        assertEquals(1, gateway.confirmed);
    }

    @Test void inactiveExpiredAccountStaysInactiveAndSearchRequiresSkills() {
        login("omar");
        assertThrows(BusinessRuleException.class, () -> gigs.searchGigs("", "", null, null, GigSortOrder.NEWEST));
        sql("UPDATE students SET status='INACTIVE' WHERE university_roll_no='zain'");
        assertThrows(AuthenticationException.class, () -> login("zain"));
        assertEquals(StudentStatus.INACTIVE, students.findByEmailOrId("zain").orElseThrow().getStatus());
    }

    @Test void failedProfileSavePreservesOldPayoutDetails() {
        Student sara = students.findByEmailOrId("sara").orElseThrow();
        sara.getFreelancerProfile().setPayoutAccount(PayoutAccount.restore("x".repeat(61), "New", "Demo"));
        assertThrows(RepositoryException.class, () -> students.save(sara));
        assertEquals("DEMO-SARA", students.findByEmailOrId("sara").orElseThrow().getFreelancerProfile().getPayoutAccount().getAccountRef());
    }

    private void sql(String statement) {
        db.withConnection(c -> { try (var s = c.createStatement()) { s.executeUpdate(statement); } return null; });
    }

    static final class TestGateway implements PaymentGateway {
        private final MockPaymentGateway mock = new MockPaymentGateway();
        int started, confirmed, paidOut;
        boolean failPayout;
        String fixedTracker;
        public String provider() { return mock.provider(); }
        public String createTracker(long id, BigDecimal amount) {
            started++;
            return fixedTracker == null ? mock.createTracker(id, amount) : fixedTracker;
        }
        public String checkoutInfo(String tracker, BigDecimal amount) { return tracker; }
        public void confirmPayment(String tracker, BigDecimal amount, boolean decline) {
            mock.confirmPayment(tracker, amount, decline);
            confirmed++;
        }
        public void requestPayout(String tracker, PayoutAccount account, BigDecimal amount) {
            if (failPayout) throw new ExternalServiceException("Simulated payout failure");
            paidOut++;
        }
    }
}
