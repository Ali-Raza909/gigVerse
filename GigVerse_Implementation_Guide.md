# GigVerse - Implementation Guide (Programming Phase)

Syed Fahad Nasir (25I-0984) and Ali Raza (25I-0656) - Software Design and Analysis, Fall 2026

> Purpose: everything you need to build the running JavaFX + Oracle application, with the **design decisions** (what the instructor will ask in the demo) explained in detail.
> Built from: your Deliverables 2-5, `SDA_Project_Rubric.pdf` and `SDA_Instructor_Evaluation_Sheet.pdf`.

---

## 0. Read this first (one page)

**What you are building:** a desktop app, Java 21 + JavaFX UI + Oracle (JDBC), in three layers: `ui` -> `bl` (business logic) -> `db`.

**Hard rules from the rubric (these decide your marks):**
1. UI must be **JavaFX** (not Swing). Every screen maps to an SSD / use case.
2. UI, BL and DB must be **separate packages** and fully integrated.
3. **All 12 use cases** implemented and demonstrable, and **each member is marked individually** on the use cases assigned to them (rubric asks for 4-5 per member; you have 12, so 6 each).
4. Completeness note: "**Login and registration are not the main use cases**" - the core flows (gigs, bids, contract, milestones, payment, review) must work end to end.
5. **Design = code.** The classes, responsibilities and interactions in your D5 class diagram and SDs must exist in the code (10 marks, 100% mapping = full marks).
6. OOP must be visible: **encapsulation, abstraction, inheritance, polymorphism (no `if`/`instanceof` on type)**.
7. GRASP (Controller, Information Expert, Creator, Low Coupling, High Cohesion, **Protected Variations**) **all** applied, and GoF "where applicable".
8. Database: correct table names, exception handling, full CRUD, **input validation for every value the user types**.

**Be honest about what is simulated.** Your D3 says the email verification, university enrollment check and payment gateway are third-party. In a weekend, the safe design is: each one is an **interface** (Protected Variations) with an **adapter class** (as in your D5 diagram). The demo uses a **sandbox/mock adapter** for each. Say this openly in the demo; it is a strength (it proves the design) and not a weakness. Real adapters (SMTP email, Stripe test mode) are optional stretch goals (section 15).

**Priority levels used below:** `P0` = must work for demo, `P1` = should, `P2` = nice to have, `P3` = stretch.

**One more thing the instructors will see:** your D4 `Employee / Faculty / Staff / ResearchAssistant` code must still be in the project (package `gigverse.employee`, see section 14).

---

## 1. Rubric -> what to build -> what to show

| Rubric criterion (marks) | What the instructor checks | What you build | Demo evidence |
|---|---|---|---|
| User Interface (10) | JavaFX, all screens/events work, maps to SSD | One JavaFX screen per use case + navigation shell (section 11) | Walk each UC through its screen, name the SSD event behind each button |
| BL Functionality (15) | Correct outputs, no runtime errors | Domain rules (expiry, matching, milestone totals, rating averages, payment) | Seed data + scripted run (section 17) |
| OOP in BL (15) | Encapsulation, abstraction, inheritance, polymorphism | `Profile` hierarchy, `MilestoneState` hierarchy, interfaces for services/repositories, enum with abstract methods, exception hierarchy | Section 6 checklist: open the file, point at the line |
| Database (10) | Table names, exceptions, CRUD, validation | Oracle schema (section 8), JDBC repositories with try-with-resources, `Validator` | Show tables, an insert, an update, a delete; show a rejected invalid input |
| Architecture and integration (10) | 3 separate layers, integrated | Packages `ui`, `bl`, `db` (+ `integration`) with one-way dependencies (section 3) | Show package tree; show that `bl` has no `javafx`/`java.sql` imports |
| Use Cases (10) | 4-5 UCs per member complete | Work split (section 13) | Each member demos own UCs live |
| Design vs code (10) | 100% mapping | Same class/method names as D5; deltas documented (section 12) | Side-by-side D5 diagram and code |
| Design patterns (10) | All six GRASP + GoF | Section 5 decisions D-02..D-15 | Pattern table with file names (section 5.3) |
| Documentation (10) | Template followed, readable images | Compile D2-D5 + updated diagrams + screenshots (section 18) | The PDF |

---

## 2. Stack and setup

| Item | Choice | Why |
|---|---|---|
| Language/JDK | Java 21 (LTS) | Records, switch expressions, `javafx` 21 compatible |
| UI | JavaFX 21, **programmatic** (no FXML) | See D-16 |
| Build | Maven | Dependencies + `javafx:run` in one command |
| DB | Oracle XE 21c, JDBC `ojdbc11` | Required by D2 (Oracle + JDBC) |
| JWT | `com.auth0:java-jwt` | D3 UC2 requires JWT (not server sessions) |
| Password hashing | `org.mindrot:jbcrypt` | D3 requires salted hash |
| Tests | JUnit 5 | Fast evidence for BL correctness |

`pom.xml` (key parts):

```xml
<properties>
  <maven.compiler.release>21</maven.compiler.release>
  <javafx.version>21.0.5</javafx.version>
</properties>
<dependencies>
  <dependency><groupId>org.openjfx</groupId><artifactId>javafx-controls</artifactId><version>${javafx.version}</version></dependency>
  <dependency><groupId>com.oracle.database.jdbc</groupId><artifactId>ojdbc11</artifactId><version>23.5.0.24.07</version></dependency>
  <dependency><groupId>com.auth0</groupId><artifactId>java-jwt</artifactId><version>4.4.0</version></dependency>
  <dependency><groupId>org.mindrot</groupId><artifactId>jbcrypt</artifactId><version>0.4</version></dependency>
  <dependency><groupId>org.junit.jupiter</groupId><artifactId>junit-jupiter</artifactId><version>5.10.2</version><scope>test</scope></dependency>
</dependencies>
<build><plugins>
  <plugin><groupId>org.openjfx</groupId><artifactId>javafx-maven-plugin</artifactId><version>0.0.8</version>
    <configuration><mainClass>gigverse.App</mainClass></configuration></plugin>
</plugins></build>
```
Run: `mvn clean javafx:run`. (Versions may have newer patch releases; any 21.x JavaFX and 23.x `ojdbc11` is fine.)

**Oracle XE setup (once, as SYSDBA in the pluggable DB):**
```sql
ALTER SESSION SET CONTAINER = XEPDB1;
CREATE USER gigverse IDENTIFIED BY gigverse_pw QUOTA UNLIMITED ON USERS;
GRANT CREATE SESSION, CREATE TABLE, CREATE SEQUENCE, CREATE VIEW TO gigverse;
```
JDBC URL: `jdbc:oracle:thin:@//localhost:1521/XEPDB1`. Keep credentials in `src/main/resources/app.properties` (never hard-code in classes).

`app.properties`:
```
db.url=jdbc:oracle:thin:@//localhost:1521/XEPDB1
db.user=gigverse
db.password=gigverse_pw
jwt.secret=change-me-to-a-long-random-string-at-least-32-chars
gateway=mock          # mock | stripe
email=mock            # mock | smtp
enrollment=feed       # feed | dev-email-only | api
milestone.minDays=2
gig.expiryDays=30
```

---

## 3. Architecture and packages

```
gigverse/
  App.java                       JavaFX entry; calls AppConfig (composition root)
  ui/                            LAYER 1 - presentation (JavaFX only)
    Navigator, Screen (abstract), ErrorHandler
    screens/  RegisterScreen, LoginScreen, ProfileScreen, PostGigScreen, BrowseGigsScreen,
              GigDetailsScreen, BidScreen, MyGigsScreen, BidsReviewScreen, ContractScreen,
              MilestonesScreen, SubmitWorkScreen, PaymentScreen, ReviewScreen, DashboardScreen
    components/  FormGrid, StatusBadge, DataTable helpers
  bl/                            LAYER 2 - business logic (NO javafx, NO java.sql)
    controller/  AuthController, ProfileController, GigController, BidController,
                 ContractController, PaymentController, ReviewController   (GRASP Controller)
    domain/      University, Student, Profile(abstract), ClientProfile, FreelancerProfile,
                 Skill, PortfolioItem, PayoutAccount, Gig, Bid, Contract, Milestone,
                 Submission, Payment, Review + enums + state/ (MilestoneState ...)
    repository/  StudentRepository, GigRepository, ContractRepository, ReviewRepository (INTERFACES)
    spi/         EmailVerificationService, EnrollmentService, PaymentGateway, TokenService (INTERFACES)
    dto/         records returned to the UI (the SSD return values)
    security/    SessionContext
    exception/   GigVerseException hierarchy
    validation/  Validator
  db/                            LAYER 3 - persistence (java.sql allowed only here)
    Database (Singleton + transactions), OracleStudentRepository, OracleGigRepository,
    OracleContractRepository, OracleReviewRepository, SchemaInstaller, DataSeeder
  integration/                   outbound adapters (implement bl.spi interfaces)
    ThirdPartyEmailVerifier, UniversityEnrollmentClient, GatewayAdapter, JwtTokenService
  config/    AppConfig (manual dependency injection), ServiceFactory
  employee/  Employee, Faculty, Staff, ResearchAssistant, EmployeeManager   (D4 code)
```

**Dependency rule (this is what "Low Coupling" and "Protected Variations" look like in code):**

```
ui  ---->  bl.controller, bl.dto, bl.exception        (ui never touches domain/repository/db)
bl.controller ---->  bl.domain, bl.repository, bl.spi (interfaces only)
db  ---->  bl.repository, bl.domain                   (implements the repository interfaces)
integration  ---->  bl.spi                            (implements the service interfaces)
config  ---->  everything (the only place that says "new Oracle...")
bl  ---->  nothing outside bl
```
Enforce by review: `grep -r "import javafx" src/main/java/gigverse/bl` and `grep -r "import java.sql" src/main/java/gigverse/bl` must return nothing. Do this before the demo and say so.

---
## 4. Class-by-class specification (maps 1:1 to your D5 class diagram)

Names, attributes and operations below are exactly those in D5 / D4. Types: `Long` ids are `null` until the row is saved (DB identity); `UUID` for `Student.userId`; money is `BigDecimal`; dates `LocalDate`/`LocalDateTime`.

### 4.1 Domain classes (`bl.domain`)

| Class | Fields (all `private`) | Key operations (public) | Invariants it protects |
|---|---|---|---|
| `University` | universityId, name, emailDomain | `createStudent(data, validUntil) : Student` | email must end with `emailDomain` |
| `Student` | userId (UUID), name, universityEmail, universityId, program, passwordHash, status, enrollmentValidUntil, `clientProfile`, `freelancerProfile` | `verifyPassword(pw)`, `isEnrollmentValid(Clock)`, `extendValidity(LocalDate)` | no getter for passwordHash outside repository; validity date never moves backwards |
| `Profile` (**abstract**) | averageRating, ratingCount | `addRating(int)` (concrete, shared), `getAverageRating()` | rating 1-5; average recomputed from count (no negative count) |
| `ClientProfile extends Profile` | cancellationCount | `postGig(data) : Gig` (**Creator**), `recordCancellation()` | count only increases |
| `FreelancerProfile extends Profile` | skills `Set<Skill>`, portfolio `List<PortfolioItem>`, payoutAccount | `addPortfolioItem(data) : PortfolioItem` (**Creator**), `getSkills()`, `addSkill`, `hasPayoutAccount()` | at most one payout account |
| `Skill` | skillId, name | - | immutable value-like object, `equals` on id |
| `PortfolioItem` | itemId, title, description, category, linkOrFile, completionDate, skills | - | created only by `FreelancerProfile` |
| `PayoutAccount` | accountRef, accountTitle, provider | - | account ref never printed in full (mask) |
| `Gig` | gigId, client, universityId (derived), title, description, category, budgetMin, budgetMax, deadline, postedDate, expiryDate, status, requiredSkills, `bids` | `placeBid(fp, amount, days, msg) : Bid` (**Creator**), `acceptBid(bidId) : Bid`, `isOpen()`, `isExpired(Clock)`, `matches(Set<Skill>)`, `expire()`, `getBids()`, `getDetails()` | open + not expired to take bids; no bid by owner; one bid per freelancer; expiry = posted + 30 days |
| `Bid` | bidId, gig, freelancer, amount, deliveryDays, proposalMessage, status, placedDate | `accept()`, `reject()`, `expire()`, `createContract() : Contract` (**Creator**) | status transitions PENDING -> ACCEPTED/REJECTED/EXPIRED only |
| `Contract` | contractId, bid, client, freelancer, agreedAmount, deadline, createdDate, status, `milestones`, `reviews` | `addMilestone(data)`, `proposeMilestones()`, `agreeMilestones()`, `activate()`, `cancel()`, `submitWork(milestoneId, work)`, `approveMilestone(milestoneId, ref)`, `createReview(reviewer, rating, comment)`, `isCompleted()` | sum of milestones = agreedAmount; dates <= deadline; min duration; max 10 milestones |
| `Milestone` | milestoneId, contract (back-ref), title, description, dueDate, amount, `state : MilestoneState`, `submissions`, `payment` | `propose()`, `agree()`, `submitWork(work)`, `markPaid(ref)` (all delegate to `state`) | transitions only as allowed by the current state |
| `Submission` | submissionId, deliverable, notes, submittedAt, isLate | - | created only by `Milestone` |
| `Payment` | paymentId, amount, paidAt, gatewayTransactionRef, status | - | created only by `Milestone.markPaid`; immutable |
| `Review` | reviewId, rating, comment, reviewerRole, createdAt, reviewer, reviewee | - | created only by `Contract.createReview`; one per reviewer per contract |

Enums (implementation types for the `status : String` attributes): `StudentStatus {VERIFIED, INACTIVE}`, `GigStatus {OPEN, IN_PROGRESS, EXPIRED, CANCELLED, COMPLETED}`, `BidStatus {PENDING, ACCEPTED, REJECTED, EXPIRED}`, `ContractStatus {PENDING_AGREEMENT, ACTIVE, COMPLETED, CANCELLED}`, `MilestoneStatus {DRAFT, PROPOSED, COUNTER_PROPOSED, AGREED, SUBMITTED, REVISION_REQUESTED, PAID}`, `ReviewerRole {CLIENT, FREELANCER}`. `ContractStatus` also has `allowsReviewBy(ReviewerRole)` (COMPLETED: both roles; CANCELLED: freelancer only; others: nobody), used by `Contract.createReview`.

### 4.2 Use-case controllers (`bl.controller`) - system events from your SSDs

| Controller | Operations (exact SSD event names) | Collaborators |
|---|---|---|
| `AuthController` | `openRegistration`, `submitRegistration(regData)`, `enterVerificationCode(code)`, `openLogin`, `login(emailOrId, password)` | StudentRepository, EmailVerificationService, EnrollmentService, TokenService, University |
| `ProfileController` | `openPortfolio`, `startAddItem`, `saveItem(itemData)` (+ skills/payout edits) | StudentRepository |
| `GigController` | `startPostGig`, `submitGig(gigData)`, `browseGigs`, `searchGigs(criteria)`, `selectGig(gigId)` | StudentRepository, GigRepository |
| `BidController` | `startBid(gigId)`, `submitBid(bidData)`, `openMyGig(gigId)`, `viewBid(bidId)`, `acceptBid(bidId)` | StudentRepository, GigRepository, **ContractRepository** (delta, section 12) |
| `ContractController` | `confirmBidAcceptance(bidId)`, `confirmContract(contractId)`, `addMilestone`, `proposeMilestones`, `reviewProposedMilestones`, `agreeMilestones`, `openContract`, `startSubmission`, `submitWork` | ContractRepository |
| `PaymentController` | `openSubmittedMilestone(milestoneId)`, `approveAndPay(milestoneId)` (+ the charge/payout steps) | ContractRepository, PaymentGateway |
| `ReviewController` | `submitReview(contractId, rating, comment)` | ContractRepository, ReviewRepository |

All controllers extend an abstract `BaseController` (delta) that provides `requireCurrentUser()` (reads the JWT from `SessionContext`) so authentication is written once.

### 4.3 Repositories (`bl.repository` interfaces, `db.Oracle*` implementations)

| Interface | Operations |
|---|---|
| `StudentRepository` | `findById`, `findByEmailOrId`, `existsByEmailOrId`, `findClientProfile`, `findFreelancerProfile`, `save(Student)`; plus `findAllSkills()` (delta) |
| `GigRepository` | `findById`, `findOpenMatching(univId, skills)`, `search(skills, criteria)`, `save(Gig)`; plus `findOpenExpired(Clock)` (delta, for expiry job) |
| `ContractRepository` | `findById`, `findByBid`, `findByMilestone`, `save(Contract)`; plus `findForUser(userId)` (delta, "My Contracts") |
| `ReviewRepository` | `save(Review)` |

### 4.4 Service interfaces (`bl.spi`) and adapters (`integration`)

| Interface | Operations | Adapter (as in D5) | Demo implementation |
|---|---|---|---|
| `EmailVerificationService` | `sendVerificationCode(email)`, `verifyCode(email, code) : boolean` | `ThirdPartyEmailVerifier` | Mock: creates a 6-digit code, keeps it in memory, shows it in a "Demo inbox" dialog |
| `EnrollmentService` | `confirmEnrollment(universityId, rollNo, email) : LocalDate` (semester end; throws if no current matching enrollment) | `UniversityEnrollmentClient` | Reads the verified Oracle `UNI_ENROLLMENT_FEED` |
| `PaymentGateway` | `getFeeAndCheckoutUrl(amount)`, `createCharge(milestoneId, amount, key) : String`, `requestPayout(account, amount)` | `GatewayAdapter` | Sandbox: returns `TXN-<uuid>`; card number ending `0000` simulates decline |
| `TokenService` | `issueToken(userId, roles, validUntil) : String`, `validateToken(token) : UUID` | `JwtTokenService` | Real (java-jwt, HMAC256) |

---
## 5. Design decisions (the part the demo will test)

Each decision has: **Decision / Why / Rejected alternative / Where in code / Say this in the demo.** Learn these; the instructor will pick any of them and ask "why".

### 5.1 Structure and responsibility

**D-01 Three layers with a one-way dependency rule (`ui -> bl <- db`)**
- *Why:* rubric needs UI/BL/DB separation; also lets you test BL without JavaFX or Oracle. The BL **owns** the interfaces (repositories, services) and the DB/integration layers **implement** them (Dependency Inversion), so `bl` depends on nothing.
- *Rejected:* JavaFX screens calling JDBC directly (no separation, untestable, fails the architecture criterion).
- *Where:* package tree (section 3); `grep` check for imports.
- *Say:* "The BL has no `javafx` or `java.sql` import. Replace Oracle or the UI and the BL does not change."

**D-02 GRASP Controller: seven use-case controllers**
- *Why:* each system event from the SSDs (e.g. `submitGig`) needs one object that receives it from the UI and coordinates domain objects. We grouped events by use-case family (Auth, Profile, Gig, Bid, Contract, Payment, Review) so no controller is bloated (**High Cohesion**) and none is a "god object".
- *Rejected:* (a) one `GigVerseController` for everything (low cohesion); (b) putting logic in JavaFX event handlers (UI would be the controller - not testable, violates layering); (c) a controller per button (too fragmented).
- *Where:* `bl.controller.*`. Controllers **contain no business rules**: they load objects via repositories, call domain methods, save, and return DTOs.
- *Say:* "A controller is a coordinator. If you see an `if` about a business rule inside a controller, it is in the wrong place."

**D-03 Rich domain model + Information Expert**
- *Why:* behaviour lives in the class that has the data. `Gig` knows its bids, expiry and required skills so `Gig` decides `isOpen`, `isExpired`, `matches`, `placeBid`, `acceptBid`. `Contract` knows its milestones so it validates totals/dates/min-duration. `Student` knows enrollment validity. `Milestone` knows its state.
- *Rejected:* anemic entities (just getters/setters) with logic in controllers - that loses the OOP marks and is exactly what D5 avoided.
- *Where:* `bl.domain.*`. Examples: `Gig.placeBid`, `Contract.proposeMilestones`, `Student.isEnrollmentValid`.
- *Say:* "Show me an Information Expert" -> open `Gig.acceptBid`.

**D-04 GRASP Creator + package-private constructors**
- *Why:* creation follows containment/close use (matches D5): `University -> Student`, `ClientProfile -> Gig`, `Gig -> Bid`, `Bid -> Contract`, `Contract -> Milestone` and `Review`, `Milestone -> Submission` and `Payment`, `FreelancerProfile -> PortfolioItem`. Constructors of the created classes are **package-private**, so the *only* way to get a `Bid` is `Gig.placeBid(...)` (encapsulation enforces the design).
- *Trade-off (be ready to explain):* the DB layer is in a different package and must rebuild objects from rows, so each class has a clearly commented `static restore(...)` factory "for persistence only". Alternative: reflection or making constructors public; both are worse.
- *Where:* every constructor in `bl.domain`.
- *Say:* "Creator is enforced by the compiler, not by convention."

**D-05 Pure Fabrication: Repositories per aggregate root**
- *Why:* persistence logic does not belong to any domain class. Aggregate roots: `Student` (with profiles, skills, portfolio, payout), `Gig` (with its bids), `Contract` (with milestones, submissions, payments, reviews). Hence four repositories exactly as in D5.
- *Rejected:* one DAO per table (leaks table structure into BL and makes `Milestone` saveable without its `Contract`, breaking invariants).
- *Where:* `bl.repository` (interfaces), `db.Oracle*Repository`.

**D-06 Repository interfaces in BL, Oracle implementations in DB**
- *Why:* Protected Variations against a change of storage; enables in-memory fakes for unit tests. In D5 `StudentRepository` etc. are the interface types; `Oracle*Repository` classes are the realizations (add them to the diagram, section 12).
- *Where:* `bl.repository` and `db`.

### 5.2 External services, OOP structure and behaviour

**D-07 Protected Variations + Adapter (GoF) for third parties**
- *Why:* email verification, enrollment check, payment and JWT are the points most likely to change (provider, vendor, API). Each is a `bl.spi` interface; an adapter class in `integration` hides the vendor. The controllers only know the interface. Choosing mock/real is one line in `app.properties` read by `ServiceFactory`.
- *Rejected:* calling an HTTP API or SMTP from a controller (high coupling to a vendor; cannot demo without internet).
- *Where:* `bl.spi.*`, `integration.*`, `config.ServiceFactory`.
- *Say:* "To switch to a real gateway we write one new class that implements `PaymentGateway`; nothing in the BL changes."

**D-08 Inheritance: abstract `Profile` with `ClientProfile` and `FreelancerProfile`; roles by composition**
- *Why:* both roles are rated through the same behaviour (`addRating`, average) but have different data (cancellationCount vs skills/portfolio/payout) - a real parent/child hierarchy, not forced. A `Student` **has** one of each (composition) instead of being a subclass of both, because one person is client and freelancer at the same time and a Java object cannot change class at run time ("composition over inheritance").
- *Polymorphism:* `Contract.createReview` calls `reviewee.addRating(r)` on a `Profile` reference; no `instanceof`.
- *Where:* `bl.domain.Profile`, `ClientProfile`, `FreelancerProfile`.

**D-09 Composition vs aggregation (exactly as drawn in D5)**
- Composition (part cannot outlive whole, deleted with it): `Student*ClientProfile/FreelancerProfile`, `Gig*Bid`, `Contract*Milestone`, `Milestone*Submission/Payment`, `FreelancerProfile*PortfolioItem/PayoutAccount`, `Contract*Review`.
- Aggregation (part exists independently): `University o Student`, `FreelancerProfile o Skill`, `Gig o Skill`.
- *In code:* composition = the whole creates, owns and exposes parts only as unmodifiable views; `ON DELETE CASCADE` in DB. Aggregation = parts passed in by reference; no cascade.
- *Say:* "Delete a gig and its bids go with it (composition). Delete a gig and the skill stays (aggregation)."

**D-10 State pattern (GoF) for `Milestone`**
- *Why:* a milestone moves DRAFT -> PROPOSED -> (COUNTER_PROPOSED) -> AGREED -> SUBMITTED -> (REVISION_REQUESTED) -> PAID and allowed actions differ per state. Each state is a class implementing `MilestoneState`; illegal moves throw `IllegalStateTransitionException`. No `switch (status)` anywhere = **polymorphism without `if`/`instanceof`**.
- *Rejected:* a status string with `if/else` in `Milestone` (that is the exact smell the course teaches against). We apply State **only** to `Milestone` (rich transitions); `Bid`, `Gig`, `Contract` have 3-5 simple transitions guarded by small methods, so State there would be over-engineering.
- *Where:* `bl.domain.state.*` (code in section 7.3).

**D-11 Enums with constant-specific methods (polymorphism + Strategy)**
- `ReviewerRole.revieweeIn(contract)`: CLIENT returns the freelancer, FREELANCER returns the client. Removes an `if (role == CLIENT)`.
- `MilestoneStatus.createState()`: converts a DB string to the right `MilestoneState` object without `switch`.
- `GigSortOrder.orderByClause()` (Strategy): NEWEST/BUDGET/DEADLINE/MATCH_COUNT decide the SQL `ORDER BY` (fixed constants - no SQL injection).

**D-12 Transactions at the use-case level**
- *Why:* some use cases change two aggregates and must be atomic: UC7 saves the accepted `Gig` **and** the new `Contract`; UC11 saves the `Contract` (payment + status) and calls the gateway. `Database.transactional(() -> ...)` binds one JDBC connection to the thread; repositories use the bound connection if present (no commit inside them). Rollback on any exception.
- *Rejected:* each repository committing on its own (half-finished states; violates the "single database transaction" special requirement in D3).
- *Where:* `db.Database`, used in controllers via the `UnitOfWork` interface (section 7.1).

**D-13 JWT, no server session**
- *Why:* D3 UC2 says "JWT instead of sessions". `login` verifies password and enrollment validity, then asks `TokenService` for a signed JWT (subject = user UUID, claim roles, expiry = min(60 min, enrollmentValidUntil)). The UI stores only the token string in `SessionContext`. **Every** controller call starts with `requireCurrentUser()` -> `TokenService.validateToken` (signature + expiry) -> UUID. No user object is cached on the "server side".
- *Say:* "The token can never outlive the enrollment validity, so an expired student is locked out without any session cleanup."

**D-14 Singleton + manual dependency injection + factory**
- `Database` is a Singleton (one place that knows the DB URL). Everything else is created **once** in `AppConfig` (the composition root) via `ServiceFactory` and passed by constructor, never `new`-ed inside a controller. *Why:* Low Coupling, easy to swap mocks.
- *GoF used:* Singleton (Database), Adapter (4 adapters), State (Milestone), Strategy (GigSortOrder), Simple Factory (ServiceFactory), Template Method (`Screen`, `Profile.addRating`), Repository (not GoF, but a recognised pattern).

**D-15 DTO records as the SSD return values**
- *Why:* the SSDs/SDs list return values like `bidList(amount, deliveryDays, freelancerRating)`; each is a `record` in `bl.dto` (e.g. `BidView`, `GigDetails`, `ContractView`). The UI never receives a mutable domain object, so it cannot break invariants (encapsulation, Low Coupling).

**D-16 Programmatic JavaFX (no FXML) with a `Screen` base class**
- *Why:* two people building ~15 screens in a weekend: no FXML/controller wiring, no Scene Builder merge conflicts, layout in plain Java, easy to share helpers. `Screen` (abstract) is a Template Method: `show()` calls `buildContent()` then `onShow()`. `Navigator` swaps screens in one `BorderPane`.
- *Say if asked about FXML:* "FXML is fine; we chose code to keep layout and event handling in one reviewable place."

**D-17 Exceptions and validation placement**
- Hierarchy under `GigVerseException` (section 10). Validation happens twice: UI does quick format checks for feedback; the **BL `Validator` is authoritative** (a malicious or buggy UI cannot bypass it). The central `ErrorHandler` turns each exception into the message required by the matching use-case **extension** (e.g. `4b` "already bid").

**D-18 Injectable `Clock`**
- All time rules (`isExpired`, enrollment validity, late submission) take `java.time.Clock`. In production `Clock.systemDefaultZone()`; in tests/demo you can fast-forward (prove the 30-day expiry in 10 seconds).

**D-19 Persistence mapping choices**
- No `PROFILE` table: `CLIENT_PROFILES` and `FREELANCER_PROFILES` (concrete table per subclass) because they share only two numeric columns and have different relations.
- `GIGS.university_id` is **stored** (copied from the client at creation) even though it can be derived: D3 UC5 requires indexed same-university filtering.
- Oracle reserved words avoided: `comment` -> `comment_text`, `position` -> `seq_no`, `date` never used as a column name.

**D-20 Skill matching: SQL does the filtering, domain explains it**
- `GigRepository.findOpenMatching(univId, skills)` filters by status, expiry, university and `gig_skills` using indexes and ranks by number of matching skills; `Gig.matches(skills)` is the domain rule used when showing details (which of my skills matched) and in unit tests. Both implement the D3 rule: "at least one required skill is in the freelancer's skills".

### 5.3 Pattern evidence table (put this in the documentation and the demo)

| Pattern | Applied where | File(s) |
|---|---|---|
| GRASP Controller | 7 use-case controllers | `bl/controller/*` |
| GRASP Information Expert | `Gig`, `Contract`, `Student`, `Milestone` rules | `bl/domain/*` |
| GRASP Creator | Creator chain (D-04) | constructors in `bl/domain/*` |
| GRASP Low Coupling | layer rule; controllers use interfaces; DTOs | package imports |
| GRASP High Cohesion | 7 focused controllers; small domain classes; `Validator` separate | all |
| GRASP Protected Variations | `bl.spi` + `bl.repository` interfaces + adapters | `bl/spi`, `integration`, `db` |
| GRASP Pure Fabrication | Repositories, `Validator`, `Database` | `db`, `bl/validation` |
| GRASP Indirection | adapters between BL and third parties | `integration/*` |
| GRASP Polymorphism | `Profile.addRating`, `MilestoneState`, enums | `bl/domain/*` |
| GoF State | `Milestone` | `bl/domain/state` |
| GoF Strategy | `GigSortOrder` | `bl/domain/GigSortOrder` |
| GoF Adapter | `GatewayAdapter` etc. | `integration/*` |
| GoF Singleton | `Database` | `db/Database` |
| GoF Template Method | `Screen`, `Profile.addRating` | `ui/Screen`, `bl/domain/Profile` |

---

## 6. OOP checklist (tick each one before the demo; know the file and line)

| Principle | Concrete evidence in this project |
|---|---|
| **Encapsulation** | All fields `private`; collections returned as `List.copyOf/Collections.unmodifiableList`; invariants in methods (`Gig.placeBid`, `Contract.proposeMilestones`), no public setters for status/amount/rating; `passwordHash` never leaves `Student`/repository; package-private constructors; DTO records for the UI. |
| **Abstraction** | `abstract class Profile`; `abstract class Screen`; `abstract class BaseController`; interfaces `StudentRepository...`, `EmailVerificationService`, `EnrollmentService`, `PaymentGateway`, `TokenService`, `MilestoneState`. |
| **Inheritance** | `Profile -> ClientProfile, FreelancerProfile`; `GigVerseException -> ValidationException, ...`; `AbstractMilestoneState -> DraftState, ProposedState, ...`; `Screen -> every screen`; D4: `Employee -> Faculty, Staff, ResearchAssistant`. |
| **Polymorphism (no `if`/`instanceof`)** | `Profile reviewee = role.revieweeIn(contract); reviewee.addRating(r);` - `milestone.state.agree(this)` - `gateway.createCharge(...)` with mock or real - `List<Employee>` loop in D4 module - `GigSortOrder.orderByClause()`. |

**Rule for the team:** `grep -rn "instanceof" src/main/java/gigverse/bl` must show nothing; if `if (type == ...)` appears for behaviour, refactor it into a method on the type.

---
## 7. Core code skeletons (copy, then complete)

These are the pieces that carry the design. Everything else follows the same shape.

### 7.1 `Database` (Singleton) + transactions (D-12, D-14)

```java
package gigverse.bl.repository;
public interface UnitOfWork {                       // BL-owned abstraction
    <T> T transactional(java.util.function.Supplier<T> work);
    default void transactional(Runnable work) { transactional(() -> { work.run(); return null; }); }
}
```
```java
package gigverse.db;
public final class Database implements UnitOfWork {
    private static Database instance;
    private final String url, user, password;
    private final ThreadLocal<Connection> bound = new ThreadLocal<>();

    private Database(Properties p) { url = p.getProperty("db.url"); user = p.getProperty("db.user"); password = p.getProperty("db.password"); }
    public static synchronized Database init(Properties p) { if (instance == null) instance = new Database(p); return instance; }
    public static Database get() { return instance; }

    private Connection open() throws SQLException { return DriverManager.getConnection(url, user, password); }

    @FunctionalInterface public interface SqlWork<T> { T apply(Connection c) throws SQLException; }

    /** Used by every repository method: joins the running transaction if there is one. */
    public <T> T withConnection(SqlWork<T> work) {
        Connection tx = bound.get();
        try {
            if (tx != null) return work.apply(tx);
            try (Connection c = open()) { return work.apply(c); }
        } catch (SQLException e) { throw new RepositoryException("Database error: " + e.getMessage(), e); }
    }

    @Override public <T> T transactional(Supplier<T> work) {
        if (bound.get() != null) return work.get();                // nested call joins
        try (Connection c = open()) {
            c.setAutoCommit(false); bound.set(c);
            try { T r = work.get(); c.commit(); return r; }
            catch (RuntimeException e) { c.rollback(); throw e; }
            finally { bound.remove(); }
        } catch (SQLException e) { throw new RepositoryException("Transaction failed: " + e.getMessage(), e); }
    }
}
```
Rules: always `PreparedStatement` with `?` (no string concatenation of user input), try-with-resources everywhere, wrap `SQLException` into `RepositoryException`, never print stack traces to the UI.

### 7.2 Security: `SessionContext`, `BaseController`, `JwtTokenService` (D-13)

```java
public final class SessionContext {                     // bl.security - holds only the opaque token
    private final TokenService tokens; private volatile String token;
    public SessionContext(TokenService tokens) { this.tokens = tokens; }
    public void start(String jwt) { this.token = jwt; }
    public void end() { this.token = null; }
    public UUID currentUserId() {
        if (token == null) throw new AuthenticationException("Please log in.");
        return tokens.validateToken(token);              // signature + expiry checked EVERY call
    }
}
public abstract class BaseController {
    protected final SessionContext session;
    protected BaseController(SessionContext session) { this.session = session; }
    protected UUID requireCurrentUser() { return session.currentUserId(); }
}
```
```java
public class JwtTokenService implements TokenService {           // integration layer
    private final Algorithm alg; private final Clock clock;
    public JwtTokenService(String secret, Clock clock) { this.alg = Algorithm.HMAC256(secret); this.clock = clock; }
    @Override public String issueToken(UUID userId, List<String> roles, LocalDate validUntil) {
        Instant now = clock.instant();
        Instant enrollmentEnd = validUntil.plusDays(1).atStartOfDay(clock.getZone()).toInstant();
        Instant exp = now.plus(Duration.ofMinutes(60)).isBefore(enrollmentEnd) ? now.plus(Duration.ofMinutes(60)) : enrollmentEnd;
        return JWT.create().withSubject(userId.toString()).withClaim("roles", roles)
                  .withIssuedAt(Date.from(now)).withExpiresAt(Date.from(exp)).sign(alg);
    }
    @Override public UUID validateToken(String token) {
        try { return UUID.fromString(JWT.require(alg).build().verify(token).getSubject()); }
        catch (JWTVerificationException e) { throw new AuthenticationException("Session expired. Please log in again.", e); }
    }
}
```

### 7.3 State pattern for `Milestone` (D-10)

```java
public interface MilestoneState {                                  // bl.domain.state
    MilestoneStatus status();
    MilestoneState propose();
    MilestoneState counterPropose();
    MilestoneState agree();
    MilestoneState submitWork();
    MilestoneState requestRevision();
    MilestoneState markPaid();
}
public abstract class AbstractMilestoneState implements MilestoneState {
    private MilestoneState illegal(String action) {
        throw new IllegalStateTransitionException("Cannot " + action + " a milestone that is " + status());
    }
    public MilestoneState propose()         { return illegal("propose"); }
    public MilestoneState counterPropose()  { return illegal("counter-propose"); }
    public MilestoneState agree()           { return illegal("agree to"); }
    public MilestoneState submitWork()      { return illegal("submit work for"); }
    public MilestoneState requestRevision() { return illegal("request changes on"); }
    public MilestoneState markPaid()        { return illegal("pay"); }
}
public final class DraftState extends AbstractMilestoneState {
    public MilestoneStatus status() { return MilestoneStatus.DRAFT; }
    @Override public MilestoneState propose() { return new ProposedState(); }
}
public final class ProposedState extends AbstractMilestoneState {
    public MilestoneStatus status() { return MilestoneStatus.PROPOSED; }
    @Override public MilestoneState agree() { return new AgreedState(); }
    @Override public MilestoneState counterPropose() { return new CounterProposedState(); }
}
// CounterProposedState: propose() -> Proposed, agree() -> Agreed
// AgreedState: submitWork() -> Submitted
// SubmittedState: requestRevision() -> RevisionRequested, markPaid() -> Paid
// RevisionRequestedState: submitWork() -> Submitted
// PaidState: no transitions (every method throws)
```
```java
public enum MilestoneStatus {                                       // DB string -> state object, no switch
    DRAFT { public MilestoneState createState() { return new DraftState(); } },
    PROPOSED { public MilestoneState createState() { return new ProposedState(); } },
    COUNTER_PROPOSED { public MilestoneState createState() { return new CounterProposedState(); } },
    AGREED { public MilestoneState createState() { return new AgreedState(); } },
    SUBMITTED { public MilestoneState createState() { return new SubmittedState(); } },
    REVISION_REQUESTED { public MilestoneState createState() { return new RevisionRequestedState(); } },
    PAID { public MilestoneState createState() { return new PaidState(); } };
    public abstract MilestoneState createState();
}
public class Milestone {
    private MilestoneState state = new DraftState();
    public void propose() { state = state.propose(); }
    public void agree()   { state = state.agree(); }
    public void submitWork(String deliverable, String notes, Clock clock) {
        MilestoneState next = state.submitWork();                   // throws if illegal
        submissions.add(new Submission(this, deliverable, notes, LocalDateTime.now(clock), LocalDateTime.now(clock).toLocalDate().isAfter(dueDate)));  // Creator
        state = next;
    }
    public Payment markPaid(String gatewayRef, Clock clock) {
        MilestoneState next = state.markPaid();
        this.payment = new Payment(this, amount, LocalDateTime.now(clock), gatewayRef);               // Creator
        state = next; return payment;
    }
    public MilestoneStatus getStatus() { return state.status(); }
}
```

### 7.4 Domain examples (Expert, Creator, polymorphism)

```java
public abstract class Profile {
    private double averageRating; private int ratingCount;
    protected Profile(double avg, int count) { averageRating = avg; ratingCount = count; }
    public final void addRating(int rating) {                       // shared behaviour, written once
        if (rating < 1 || rating > 5) throw new ValidationException("rating", "Rating must be between 1 and 5.");
        averageRating = (averageRating * ratingCount + rating) / (ratingCount + 1);
        ratingCount++;
    }
    public double getAverageRating() { return averageRating; }
    public abstract String roleName();                              // "Client" / "Freelancer" (polymorphic label)
}

public enum ReviewerRole {                                          // replaces if(role == CLIENT)
    CLIENT     { public Profile actorIn(Contract c) { return c.getClient(); }     public Profile revieweeIn(Contract c) { return c.getFreelancer(); } },
    FREELANCER { public Profile actorIn(Contract c) { return c.getFreelancer(); } public Profile revieweeIn(Contract c) { return c.getClient(); } };
    public abstract Profile actorIn(Contract c);
    public abstract Profile revieweeIn(Contract c);
    public static ReviewerRole of(Contract c, UUID userId) {
        for (ReviewerRole r : values()) if (r.actorIn(c).getUserId().equals(userId)) return r;
        throw new AuthorizationException("You are not part of this contract.");
    }
}

// in ClientProfile  (Creator: ClientProfile creates Gig)
public Gig postGig(GigData d, Clock clock, int expiryDays) {
    Gig g = new Gig(this, universityId, d, LocalDateTime.now(clock), expiryDays);   // package-private ctor
    postedGigs.add(g); return g;
}

// in Gig  (Expert + Creator)
public Bid placeBid(FreelancerProfile fp, BigDecimal amount, int days, String msg, Clock clock) {
    requireOpen(clock);
    if (client.getUserId().equals(fp.getUserId())) throw new BusinessRuleException("You cannot bid on your own gig.");
    if (bids.stream().anyMatch(b -> b.isBy(fp)))   throw new BusinessRuleException("You have already placed a bid on this gig.");
    Bid b = new Bid(this, fp, amount, days, msg, LocalDateTime.now(clock));         // Creator
    bids.add(b); return b;
}
public Bid acceptBid(long bidId) {
    if (status != GigStatus.OPEN) throw new BusinessRuleException("This gig is not open.");
    Bid chosen = bids.stream().filter(b -> Objects.equals(b.getBidId(), bidId)).findFirst()
                     .orElseThrow(() -> new NotFoundException("Bid not found."));
    chosen.accept();
    bids.stream().filter(b -> b != chosen && b.isPending()).forEach(Bid::reject);
    status = GigStatus.IN_PROGRESS; return chosen;
}
public boolean isExpired(Clock c) { return status == GigStatus.OPEN && !LocalDateTime.now(c).isBefore(expiryDate); }
public void expire() { if (status == GigStatus.OPEN) { status = GigStatus.EXPIRED; bids.stream().filter(Bid::isPending).forEach(Bid::expire); } }
public boolean matches(Set<Skill> mine) { return requiredSkills.stream().anyMatch(mine::contains); }

// in Contract  (Expert: UC9 rules)
public BigDecimal addMilestone(MilestoneData d) {
    if (milestones.size() >= 10) throw new BusinessRuleException("A contract can have at most 10 milestones.");
    BigDecimal allocated = milestones.stream().map(Milestone::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    if (allocated.add(d.amount()).compareTo(agreedAmount) > 0) throw new BusinessRuleException("Amounts exceed the contract amount.");
    milestones.add(new Milestone(this, d));                                         // Creator
    return agreedAmount.subtract(allocated).subtract(d.amount());                   // remainingAmount
}
public void proposeMilestones(int minDays) {
    if (milestones.isEmpty()) throw new BusinessRuleException("Add at least one milestone.");
    BigDecimal total = milestones.stream().map(Milestone::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    if (total.compareTo(agreedAmount) != 0) throw new BusinessRuleException("Amounts must add up to " + agreedAmount + " (difference " + agreedAmount.subtract(total) + ").");
    LocalDate previous = createdDate.toLocalDate();
    for (Milestone m : milestonesByDueDate()) {
        if (m.getDueDate().isAfter(deadline)) throw new BusinessRuleException("'" + m.getTitle() + "' is after the contract deadline.");
        if (m.getDueDate().isBefore(previous.plusDays(minDays))) throw new BusinessRuleException("'" + m.getTitle() + "' needs at least " + minDays + " days after the previous milestone.");
        previous = m.getDueDate();
    }
    milestones.forEach(Milestone::propose);
}
public Review createReview(UUID reviewerId, int rating, String comment, Clock clock) {
    ReviewerRole role = ReviewerRole.of(this, reviewerId);
    if (!status.allowsReviewBy(role)) throw new BusinessRuleException("This contract cannot be reviewed yet.");   // enum method: COMPLETED -> both, CANCELLED -> FREELANCER only
    if (reviews.stream().anyMatch(r -> r.isBy(reviewerId))) throw new BusinessRuleException("You have already reviewed this contract.");
    Review r = new Review(this, role, role.actorIn(this), role.revieweeIn(this), rating, comment, LocalDateTime.now(clock));  // Creator
    role.revieweeIn(this).addRating(rating);                                         // polymorphic call on Profile
    reviews.add(r); return r;
}
```

### 7.5 A repository method (DB layer) - indexed search (D-20)

```java
public class OracleGigRepository implements GigRepository {
    private final Database db;
    public OracleGigRepository(Database db) { this.db = db; }

    @Override public List<Gig> findOpenMatching(String universityId, UUID excludeClient, Set<Skill> skills) {
        if (skills.isEmpty()) return List.of();
        String marks = String.join(",", Collections.nCopies(skills.size(), "?"));
        String sql = "SELECT g.gig_id, COUNT(*) AS match_count FROM gigs g JOIN gig_skills gs ON gs.gig_id = g.gig_id " +
                     "WHERE g.status = 'OPEN' AND g.expiry_date > SYSTIMESTAMP AND g.university_id = ? AND g.client_id <> ? " +
                     "AND gs.skill_id IN (" + marks + ") GROUP BY g.gig_id, g.posted_date ORDER BY match_count DESC, g.posted_date DESC";
        return db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                int i = 1; ps.setString(i++, universityId); ps.setString(i++, excludeClient.toString());
                for (Skill s : skills) ps.setLong(i++, s.getSkillId());
                List<Long> ids = new ArrayList<>();
                try (ResultSet rs = ps.executeQuery()) { while (rs.next()) ids.add(rs.getLong(1)); }
                return ids.stream().map(id -> loadGig(c, id)).toList();       // loadGig uses Gig.restore(...)
            }
        });
    }
}
```
(The `marks` string contains only `?` characters; user data is bound, so this is safe.)

### 7.6 Controller examples (coordination only)

```java
public class AuthController extends BaseController {              // UC2 login
    public LoginResult login(String emailOrId, String password) {
        Validator.of().required("emailOrId", emailOrId).required("password", password).throwIfInvalid();
        Student s = students.findByEmailOrId(emailOrId.trim()).orElseThrow(() -> new AuthenticationException("Invalid credentials."));
        if (!s.verifyPassword(password)) throw new AuthenticationException("Invalid credentials.");
        if (!s.isEnrollmentValid(clock)) {                        // extension 5a
            LocalDate until = enrollment.confirmEnrollment(
                s.getUniversityId(), s.getUniversityRollNo(), s.getUniversityEmail()
            );                                                                      // throws NotEnrolledException -> 5b
            s.extendValidity(until); students.save(s);
        }
        session.start(tokens.issueToken(s.getUserId(), List.of("CLIENT", "FREELANCER"), s.getEnrollmentValidUntil()));
        return new LoginResult(s.getUserId(), s.getName());
    }
}
public class BidController extends BaseController {               // UC7 acceptBid (transactional)
    public ContractSummary acceptBid(long bidId) {
        UUID user = requireCurrentUser();
        return uow.transactional(() -> {
            Gig gig = gigs.findById(currentGigId).orElseThrow(() -> new NotFoundException("Gig not found."));
            gig.requireOwnedBy(user);                              // Expert: Gig knows its client
            Bid accepted = gig.acceptBid(bidId);
            Contract contract = accepted.createContract();         // Creator: Bid creates Contract
            gigs.save(gig); contracts.save(contract);
            return ContractSummary.from(contract);                 // DTO
        });
    }
}
```
Note: `currentGigId` is use-case state kept by the controller after `openMyGig(gigId)` (classic Larman use-case controller).

### 7.7 UI skeleton (D-16) and `Validator`

```java
public abstract class Screen {                                     // Template Method
    protected final Navigator nav;
    protected Screen(Navigator nav) { this.nav = nav; }
    public final Parent show() { Parent root = buildContent(); onShow(); return root; }
    protected abstract Parent buildContent();
    protected void onShow() {}
    protected void run(Runnable action) {                          // every button handler goes through here
        try { action.run(); } catch (GigVerseException e) { ErrorHandler.show(e); }
    }
}
public final class Navigator {
    private final BorderPane root = new BorderPane();
    public void go(Screen s) { root.setCenter(s.show()); }
    public Parent root() { return root; }
}
```
```java
public final class Validator {                                     // bl.validation - authoritative input checks
    private final Map<String, String> errors = new LinkedHashMap<>();
    public static Validator of() { return new Validator(); }
    public Validator required(String f, String v) { if (v == null || v.isBlank()) errors.putIfAbsent(f, f + " is required."); return this; }
    public Validator maxLength(String f, String v, int max) { if (v != null && v.length() > max) errors.putIfAbsent(f, f + " must be at most " + max + " characters."); return this; }
    public Validator email(String f, String v, String domain) { if (v == null || !v.matches("^[\\w.+-]+@" + Pattern.quote(domain) + "$")) errors.putIfAbsent(f, "Use your " + domain + " email."); return this; }
    public Validator positive(String f, BigDecimal v) { if (v == null || v.signum() <= 0) errors.putIfAbsent(f, f + " must be greater than 0."); return this; }
    public Validator futureDate(String f, LocalDate d, Clock c) { if (d == null || !d.isAfter(LocalDate.now(c))) errors.putIfAbsent(f, f + " must be in the future."); return this; }
    public Validator range(String f, int v, int lo, int hi) { if (v < lo || v > hi) errors.putIfAbsent(f, f + " must be between " + lo + " and " + hi + "."); return this; }
    public void throwIfInvalid() { if (!errors.isEmpty()) throw new ValidationException(errors); }
}
```

---
## 8. Database (Oracle) - schema, mapping, CRUD proof

### 8.1 DDL (`src/main/resources/schema.sql`, run by `SchemaInstaller`)

```sql
CREATE TABLE universities (
  university_id  VARCHAR2(20)  PRIMARY KEY,
  name           VARCHAR2(120) NOT NULL,
  email_domain   VARCHAR2(80)  NOT NULL UNIQUE
);
CREATE TABLE students (
  user_id                 VARCHAR2(36)  PRIMARY KEY,               -- UUID (D3 requirement)
  university_id           VARCHAR2(20)  NOT NULL REFERENCES universities (university_id),
  name                    VARCHAR2(100) NOT NULL,
  university_email        VARCHAR2(120) NOT NULL,
  university_roll_no      VARCHAR2(30)  NOT NULL,                  -- Student.universityId in the domain model
  program                 VARCHAR2(80)  NOT NULL,
  password_hash           VARCHAR2(100) NOT NULL,
  status                  VARCHAR2(12)  DEFAULT 'VERIFIED' NOT NULL CHECK (status IN ('VERIFIED','INACTIVE')),
  enrollment_valid_until  DATE          NOT NULL,
  created_at              TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT uq_students_email UNIQUE (university_email),          -- unique indexes = fast duplicate/login lookup
  CONSTRAINT uq_students_roll  UNIQUE (university_id, university_roll_no)
);
CREATE TABLE client_profiles (
  user_id            VARCHAR2(36) PRIMARY KEY REFERENCES students (user_id) ON DELETE CASCADE,
  average_rating     NUMBER(3,2)  DEFAULT 0 NOT NULL,
  rating_count       NUMBER(6)    DEFAULT 0 NOT NULL,
  cancellation_count NUMBER(6)    DEFAULT 0 NOT NULL
);
CREATE TABLE freelancer_profiles (
  user_id        VARCHAR2(36) PRIMARY KEY REFERENCES students (user_id) ON DELETE CASCADE,
  average_rating NUMBER(3,2)  DEFAULT 0 NOT NULL,
  rating_count   NUMBER(6)    DEFAULT 0 NOT NULL
);
CREATE TABLE payout_accounts (
  user_id       VARCHAR2(36) PRIMARY KEY REFERENCES freelancer_profiles (user_id) ON DELETE CASCADE,
  account_ref   VARCHAR2(60) NOT NULL,
  account_title VARCHAR2(100) NOT NULL,
  provider      VARCHAR2(40) NOT NULL
);
CREATE TABLE skills (
  skill_id NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name     VARCHAR2(60) NOT NULL UNIQUE
);
CREATE TABLE freelancer_skills (
  user_id  VARCHAR2(36) REFERENCES freelancer_profiles (user_id) ON DELETE CASCADE,
  skill_id NUMBER       REFERENCES skills (skill_id),
  PRIMARY KEY (user_id, skill_id)
);
CREATE TABLE portfolio_items (
  item_id         NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id         VARCHAR2(36) NOT NULL REFERENCES freelancer_profiles (user_id) ON DELETE CASCADE,
  title           VARCHAR2(100) NOT NULL,
  description     VARCHAR2(1000),
  category        VARCHAR2(60)  NOT NULL,
  link_or_file    VARCHAR2(500) NOT NULL,
  completion_date DATE NOT NULL
);
CREATE TABLE portfolio_item_skills (
  item_id  NUMBER REFERENCES portfolio_items (item_id) ON DELETE CASCADE,
  skill_id NUMBER REFERENCES skills (skill_id),
  PRIMARY KEY (item_id, skill_id)
);
CREATE TABLE gigs (
  gig_id         NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  client_id      VARCHAR2(36)  NOT NULL REFERENCES client_profiles (user_id),
  university_id  VARCHAR2(20)  NOT NULL REFERENCES universities (university_id),   -- copied from client (D-19)
  title          VARCHAR2(100) NOT NULL,
  description    VARCHAR2(2000) NOT NULL,
  category       VARCHAR2(60)  NOT NULL,
  budget_min     NUMBER(10,2)  NOT NULL CHECK (budget_min > 0),
  budget_max     NUMBER(10,2)  NOT NULL,
  deadline       DATE          NOT NULL,
  posted_date    TIMESTAMP     NOT NULL,
  expiry_date    TIMESTAMP     NOT NULL,
  status         VARCHAR2(12)  NOT NULL CHECK (status IN ('OPEN','IN_PROGRESS','EXPIRED','CANCELLED','COMPLETED')),
  CONSTRAINT ck_gigs_budget CHECK (budget_max >= budget_min)
);
CREATE TABLE gig_skills (
  gig_id   NUMBER REFERENCES gigs (gig_id) ON DELETE CASCADE,
  skill_id NUMBER REFERENCES skills (skill_id),
  PRIMARY KEY (gig_id, skill_id)
);
CREATE TABLE bids (
  bid_id           NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  gig_id           NUMBER       NOT NULL REFERENCES gigs (gig_id) ON DELETE CASCADE,
  freelancer_id    VARCHAR2(36) NOT NULL REFERENCES freelancer_profiles (user_id),
  amount           NUMBER(10,2) NOT NULL CHECK (amount > 0),
  delivery_days    NUMBER(4)    NOT NULL CHECK (delivery_days > 0),
  proposal_message VARCHAR2(1000) NOT NULL,
  status           VARCHAR2(10) NOT NULL CHECK (status IN ('PENDING','ACCEPTED','REJECTED','EXPIRED')),
  placed_date      TIMESTAMP    NOT NULL,
  CONSTRAINT uq_bid_once UNIQUE (gig_id, freelancer_id)
);
CREATE TABLE contracts (
  contract_id    NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  bid_id         NUMBER       NOT NULL UNIQUE REFERENCES bids (bid_id),
  client_id      VARCHAR2(36) NOT NULL REFERENCES client_profiles (user_id),
  freelancer_id  VARCHAR2(36) NOT NULL REFERENCES freelancer_profiles (user_id),
  agreed_amount  NUMBER(10,2) NOT NULL,
  deadline       DATE         NOT NULL,
  created_date   TIMESTAMP    NOT NULL,
  status         VARCHAR2(20) NOT NULL CHECK (status IN ('PENDING_AGREEMENT','ACTIVE','COMPLETED','CANCELLED'))
);
CREATE TABLE milestones (
  milestone_id NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  contract_id  NUMBER       NOT NULL REFERENCES contracts (contract_id) ON DELETE CASCADE,
  seq_no       NUMBER(2)    NOT NULL,
  title        VARCHAR2(100) NOT NULL,
  description  VARCHAR2(500),
  due_date     DATE         NOT NULL,
  amount       NUMBER(10,2) NOT NULL CHECK (amount > 0),
  status       VARCHAR2(20) NOT NULL CHECK (status IN ('DRAFT','PROPOSED','COUNTER_PROPOSED','AGREED','SUBMITTED','REVISION_REQUESTED','PAID'))
);
CREATE TABLE submissions (
  submission_id NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  milestone_id  NUMBER NOT NULL REFERENCES milestones (milestone_id) ON DELETE CASCADE,
  deliverable   VARCHAR2(500) NOT NULL,
  notes         VARCHAR2(1000),
  submitted_at  TIMESTAMP NOT NULL,
  is_late       NUMBER(1) DEFAULT 0 NOT NULL
);
CREATE TABLE payments (
  payment_id               NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  milestone_id             NUMBER NOT NULL UNIQUE REFERENCES milestones (milestone_id) ON DELETE CASCADE,
  amount                   NUMBER(10,2) NOT NULL,
  paid_at                  TIMESTAMP NOT NULL,
  gateway_transaction_ref  VARCHAR2(80) NOT NULL,
  status                   VARCHAR2(20) NOT NULL          -- PAID / PAYOUT_PENDING
);
CREATE TABLE reviews (
  review_id     NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  contract_id   NUMBER       NOT NULL REFERENCES contracts (contract_id) ON DELETE CASCADE,
  reviewer_id   VARCHAR2(36) NOT NULL REFERENCES students (user_id),
  reviewee_id   VARCHAR2(36) NOT NULL REFERENCES students (user_id),
  reviewer_role VARCHAR2(10) NOT NULL CHECK (reviewer_role IN ('CLIENT','FREELANCER')),
  rating        NUMBER(1)    NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment_text  VARCHAR2(500),
  created_at    TIMESTAMP    NOT NULL,
  CONSTRAINT uq_review_once UNIQUE (contract_id, reviewer_id)
);
-- populated by an authorized administrator from verified university records;
-- read only by UniversityEnrollmentClient
CREATE TABLE uni_enrollment_feed (
  university_id VARCHAR2(20), university_roll_no VARCHAR2(30), university_email VARCHAR2(120),
  semester_end DATE NOT NULL, enrolled NUMBER(1) NOT NULL,
  PRIMARY KEY (university_id, university_roll_no)
);

-- indexes required by D3 ("search using indexes")
CREATE INDEX ix_gigs_search        ON gigs (status, university_id, expiry_date);
CREATE INDEX ix_gigs_filter        ON gigs (category, budget_min);
CREATE INDEX ix_gigs_client        ON gigs (client_id);
CREATE INDEX ix_gig_skills_skill   ON gig_skills (skill_id);
CREATE INDEX ix_bids_gig_status    ON bids (gig_id, status);
CREATE INDEX ix_bids_freelancer    ON bids (freelancer_id);
CREATE INDEX ix_contracts_client   ON contracts (client_id);
CREATE INDEX ix_contracts_freel    ON contracts (freelancer_id);
CREATE INDEX ix_milestones_contract ON milestones (contract_id);
CREATE INDEX ix_reviews_reviewee   ON reviews (reviewee_id);
```
**Demo tip:** run `EXPLAIN PLAN` (or `SELECT ... FROM table(DBMS_XPLAN.DISPLAY)`) on the browse query once to show it uses `ix_gigs_search`.

### 8.2 Domain model -> table mapping (be ready for "where is X stored")

| Domain class | Table(s) | Notes |
|---|---|---|
| University | UNIVERSITIES | |
| Student | STUDENTS | `Student.universityId` -> `university_roll_no` (name clash with `University.universityId` in the domain model) |
| ClientProfile / FreelancerProfile | CLIENT_PROFILES / FREELANCER_PROFILES | abstract `Profile` has no table (D-19) |
| PayoutAccount, PortfolioItem | PAYOUT_ACCOUNTS, PORTFOLIO_ITEMS (+ PORTFOLIO_ITEM_SKILLS) | composition, cascade delete |
| Skill + the Skill associations | SKILLS, FREELANCER_SKILLS, GIG_SKILLS | aggregation: no cascade to SKILLS |
| Gig, Bid | GIGS, BIDS | |
| Contract, Milestone, Submission, Payment | CONTRACTS, MILESTONES, SUBMISSIONS, PAYMENTS | |
| Review | REVIEWS | |

### 8.3 CRUD evidence (rubric: "read, written, updated and deleted")

| Table | Create | Read | Update | Delete |
|---|---|---|---|---|
| STUDENTS | UC1 register | UC2 login | UC2 extend validity | - |
| PORTFOLIO_ITEMS | UC3 add | UC3 list | UC3 edit | **UC3 delete item** |
| FREELANCER_SKILLS | UC3 add skill | UC3/UC5 | - | **UC3 remove skill** |
| GIGS | UC4 post | UC5 browse | UC7 status, expiry job | (cancel = status; hard delete via "delete my open gig with no bids" P2) |
| BIDS | UC6 place | UC5/UC7 | UC7 accept/reject | **UC6 withdraw bid** (P1) |
| MILESTONES | UC9 add | UC9/UC10 | state transitions | **UC9 remove draft milestone** (P1) |
| SUBMISSIONS, PAYMENTS, REVIEWS | UC10, UC11, UC12 | contract screen | - | - |

### 8.4 Seed and enrollment data
- `DataSeeder` inserts the NUST and FAST university/domain records and the skill catalog. It does not create student enrollment records.
- `uni_enrollment_feed` must be populated by an authorized administrator from verified NUST/FAST records. Registration and enrollment renewal match university ID, exact roll number, case-insensitive university email, `enrolled = 1`, and a semester end date that has not passed.
- `enrollment=dev-email-only` is a development-only bypass limited to NUST and FAST. It accepts any non-empty roll number after the configured email code check and assigns a six-month demo validity. The current mock email adapter displays its code in the UI, so this mode does not verify student status or real email ownership and must not be used with production data.
- Example for one verified record (replace every placeholder with authoritative data):

```sql
INSERT INTO uni_enrollment_feed
  (university_id, university_roll_no, university_email, semester_end, enrolled)
VALUES
  ('NUST', '<verified-roll-number>', '<verified-email@nust.edu.pk>', DATE '2027-06-30', 1);
COMMIT;
```

For FAST, use university ID `FAST` and an official `@nu.edu.pk` address. Do not insert records based only on a supplied email domain; confirm enrollment with the university first. Existing records are not deleted by the seeder.

---

## 9. Use-case implementation recipes

Legend: **SSD event** = first column of your SSD (same name = same method). **UI** = screen. **Done when** = acceptance test.
Owners: **A** = Member A, **B** = Member B (section 13). Priority P0 unless stated.

| UC | Owner | Core mapping |
|---|---|---|
| UC1 Register | A | `RegisterScreen` -> `AuthController.openRegistration/submitRegistration/enterVerificationCode` |
| UC2 Login | A | `LoginScreen` -> `AuthController.login` |
| UC3 Portfolio | A | `ProfileScreen` -> `ProfileController.openPortfolio/startAddItem/saveItem` |
| UC4 Post gig | A | `PostGigScreen` -> `GigController.startPostGig/submitGig` |
| UC5 Browse/search | A | `BrowseGigsScreen`, `GigDetailsScreen` -> `GigController.browseGigs/searchGigs/selectGig` |
| UC6 Place bid | A | `BidScreen` -> `BidController.startBid/submitBid` |
| UC7 Review/accept bids | B | `BidsReviewScreen` -> `BidController.openMyGig/viewBid/acceptBid` |
| UC8 Generate contract | B | `ContractScreen` -> `ContractController.confirmBidAcceptance/confirmContract` |
| UC9 Milestones | B | `MilestonesScreen` -> `ContractController.addMilestone/proposeMilestones/reviewProposedMilestones/agreeMilestones` |
| UC10 Submit work | B | `SubmitWorkScreen` -> `ContractController.openContract/startSubmission/submitWork` |
| UC11 Approve and pay | B | `PaymentScreen` -> `PaymentController.openSubmittedMilestone/approveAndPay` |
| UC12 Review | B | `ReviewScreen` -> `ReviewController.submitReview` |

### UC1 Register and verify (A)
- **Flow (D5 SD):** `submitRegistration(regData)` -> `Validator` (name, university email on `emailDomain`, roll no pattern, program, password strength >= 8 with letter+digit) -> `students.existsByEmailOrId` -> `emailService.sendVerificationCode(email)` -> screen shows code field. `enterVerificationCode(code)` -> `emailService.verifyCode` -> `enrollment.confirmEnrollment(universityId, rollNo, email)` checks the verified Oracle feed -> `university.createStudent(data, semesterEnd)` (**Creator**; hashes password with BCrypt, `UUID.randomUUID()`, creates both profiles) -> `students.save(s)` in one transaction.
- **Extensions -> exceptions:** 4a `ValidationException`; 5a `DuplicateException` (offer Login); 6a/8a `ExternalServiceException` / wrong code (allow resend); 9a `NotEnrolledException`; 9b `ExternalServiceException`; 10a UUID collision (loop once); 10b `RepositoryException` (rollback).
- **Email behaviour:** with `email=mock`, the UI shows the development verification code. The enrollment check is not mocked in `enrollment=feed`; it requires a current row matching university, roll number, and email.
- **Done when:** a student with a verified current feed row appears in `STUDENTS` + both profile tables with a BCrypt hash and UUID; absent, mismatched, inactive, or expired enrollment rows are rejected.

### UC2 Login and validate enrollment (A)
- Code in 7.6. Add `LoginAttemptTracker` (in-memory, 3 fails -> 5-minute lock, extension 4a) as P1.
- **Extensions:** 5a re-confirm and extend (use seeded `zain`), 5b `NotEnrolledException` -> set `INACTIVE`, 5c service down, 5d inactive.
- **Done when:** token present in `SessionContext`; changing one character of the token makes the next screen throw "Session expired".

### UC3 Manage portfolio and profile (A)
- Screens: tabs for Portfolio, Skills, Payout. `saveItem` -> `freelancerProfile.addPortfolioItem(data)` (**Creator**) -> `students.save`. Edit/delete use the same repository method (the aggregate is saved as a whole; removed children are deleted).
- **Validation:** title/category/link required, lengths, completion date not in the future.
- **Payout details** are stored as a `PayoutAccount` (account reference masked in the UI) to stay with D5; note in the documentation that a real gateway would tokenise it.
- **Done when:** add, edit, delete item and add/remove skill all persist and reload.

### UC4 Post gig (A)
- `submitGig(gigData)` -> `Validator` (title, description <= 2000, budget > 0 and max >= min, deadline in the future, >= 1 required skill) -> `students.findClientProfile(user)` -> `clientProfile.postGig(data, clock, 30)` (**Creator**, expiry = now + 30 days) -> `gigs.save`.
- **Done when:** gig row has status OPEN, correct `university_id`, expiry 30 days ahead, and skills in `gig_skills`.

### UC5 Browse and search (A)
- `browseGigs` -> freelancer skills -> `gigs.findOpenMatching(univ, skills)`. `searchGigs(criteria)` -> `gigs.search(skills, criteria)` where `criteria.sort` is a `GigSortOrder` (Strategy, D-11). `selectGig` -> `gig.getDetails()` DTO (client name, rating, cancellation count).
- **Extensions:** no skills -> `BusinessRuleException("Add skills first")` + button to UC3; no match -> empty state message.
- **Done when:** a freelancer never sees gigs outside their skills, other universities, expired gigs or their own gigs.

### UC6 Place bid (A)
- `submitBid(bidData)` -> `Validator` -> `gigs.findById` -> `gig.placeBid(fp, amount, days, msg, clock)` (**Creator + Expert**) -> `gigs.save(gig)`.
- **Extensions:** 4b duplicate -> offer edit/withdraw (withdraw = DELETE), 4c gig closed/expired, 4d bid above budget -> confirmation dialog (UI asks, BL accepts a `confirmedAboveBudget` flag).
- **Done when:** unique constraint `(gig_id, freelancer_id)` never throws a raw SQL error to the user (BL checks first).

### UC7 Review bids and accept (B)
- Code in 7.6. `openMyGig` stores `currentGigId`; `viewBid` returns bid + freelancer portfolio DTO. Rejected bids stay visible in the freelancer's "My Bids" with status.
- **Expiry job (extension 2b):** `GigExpiryService` (ScheduledExecutor at start-up + every 24h; menu item "Run expiry check now" for the demo): `gigs.findOpenExpired(clock)` -> `gig.expire()` -> `gigs.save` inside a transaction.
- **Extensions:** 6a freelancer inactive or no payout details -> `BusinessRuleException`; client chooses not to confirm -> UI only.
- **Done when:** after accept: 1 ACCEPTED, others REJECTED, gig IN_PROGRESS, contract row created - all or nothing.

### UC8 Generate contract (B)
- Included in UC7 (`Bid.createContract`, status PENDING_AGREEMENT, amount = bid amount, deadline = gig deadline). `ContractController.confirmBidAcceptance(bidId)` returns the draft DTO and starts UC9; after the freelancer agrees, `confirmContract(contractId)` calls `contract.activate()` (requires all milestones AGREED) -> ACTIVE.
- **Extension 5a/5b (client cancels):** `contract.cancel()` -> bid back to PENDING, gig OPEN (if no freelancer agreement yet) and `clientProfile.recordCancellation()`; if the freelancer already agreed -> contract CANCELLED + freelancer may rate the client. P1.
- **Done when:** cancellation count shows on the client's gig details (UC5 step 6).

### UC9 Define and agree milestones (B)
- Client: `addMilestone(contractId, data)` repeatedly (shows `remainingAmount`) -> `proposeMilestones` (7.4 rules incl. min days, <= deadline, total = amount; state DRAFT -> PROPOSED). Freelancer: `reviewProposedMilestones` -> `agreeMilestones` (PROPOSED -> AGREED).
- **Extensions:** 7a counter-propose (freelancer edits due date/amount -> COUNTER_PROPOSED -> client re-proposes) P2; 7b reject -> back to DRAFT P2; single milestone allowed.
- **Done when:** impossible schedules (e.g. due date 1 day after previous) are rejected with the clear message.

### UC10 Submit milestone work (B)
- `submitWork(milestoneId, work)` -> `contract.submitWork(...)` -> `milestone.submitWork(...)` (state AGREED/REVISION_REQUESTED -> SUBMITTED; creates `Submission`; marks late) -> `contracts.save`.
- **Validation:** deliverable (link or file path) required and <= 500 chars; if file, size <= 10 MB (store the path).
- **Done when:** submitting twice in a row is refused by the State pattern ("Cannot submit work for a milestone that is SUBMITTED").

### UC11 Approve and pay via gateway (B)
- `openSubmittedMilestone` -> DTO. `approveAndPay(milestoneId)` -> `gateway.getFeeAndCheckoutUrl(amount)` -> UI shows summary and a **payment dialog** (card number, expiry, CVV fields - mock gateway only validates format; the real one would use its hosted page). Then inside one transaction: `gateway.createCharge(milestoneId, amount, idempotencyKey)` -> `contract.approveMilestone(milestoneId, ref)` (milestone -> PAID, creates `Payment`) -> `gateway.requestPayout(freelancerAccount, amount)` -> `contracts.save(c)`; if the last milestone is paid, the contract becomes COMPLETED.
- **Extensions:** 3a "Request changes" -> `milestone.requestRevision()` (SUBMITTED -> REVISION_REQUESTED); 7a declined card (`ExternalServiceException`, milestone stays SUBMITTED); 7b timeout: query status by idempotency key before retry; 9a payout fails -> payment status `PAYOUT_PENDING`.
- **Done when:** a declined card leaves the DB unchanged; an approved one creates exactly one `PAYMENTS` row; double-clicking "Pay" cannot charge twice (idempotency key + `UNIQUE(milestone_id)`).

### UC12 Submit review and rating (B)
- `submitReview(contractId, rating, comment)` -> `contract.createReview(user, rating, comment, clock)` (7.4: `ReviewerRole`, Profile polymorphism) -> `reviews.save(r)` + `contracts.save(c)` (updated average) in one transaction.
- **Rules:** one review per reviewer per contract; client can review when COMPLETED; freelancer can review when COMPLETED or client-cancelled (`ContractStatus.allowsReviewBy(role)`).
- **Done when:** the freelancer's and the client's averages change independently and show on profile and gig details.

---
## 10. Exceptions and input validation

### 10.1 Exception hierarchy (`bl.exception`, all unchecked, all extend `GigVerseException`)

| Exception | Thrown when | Matching use-case extension (examples) | UI reaction |
|---|---|---|---|
| `ValidationException` (field -> message map) | any input rule fails | UC1 4a, UC4 4a, UC6 4a, UC12 4a | highlight fields, list messages |
| `AuthenticationException` | bad credentials, missing/expired JWT | UC2 4a, 7a | go to Login |
| `AuthorizationException` | user not allowed on that object (not the gig owner, not in the contract) | - | error dialog |
| `BusinessRuleException` | domain rule broken (own gig, duplicate bid, gig not open, totals mismatch) | UC6 4b/4c, UC9 5a-5c, UC12 1a | show message |
| `IllegalStateTransitionException` (extends BusinessRule) | State pattern refuses a move | UC10 3a | show message |
| `NotFoundException` | id does not exist | - | refresh list |
| `DuplicateException` (extends BusinessRule) | email/ID already registered | UC1 5a | offer Login |
| `NotEnrolledException` (extends BusinessRule) | enrollment service says not enrolled | UC1 9a, UC2 5b | explain, no account |
| `ExternalServiceException` | email/enrollment/gateway failure or decline | UC1 6a/9b, UC2 5c, UC11 7a | message + retry |
| `RepositoryException` | SQL failure (wrapped `SQLException`) | UC1 10b, UC4 5a | generic "try again", log details |

`ErrorHandler.show(e)` (UI) maps the exception **type to a message style** with a polymorphic method `e.userMessage()` (each subclass overrides) - no `instanceof` chain.

### 10.2 Validation rules (rubric: "input validation for all values taken from the user")

| Screen | Field | Rule |
|---|---|---|
| Register | name | required, <= 100, letters/spaces |
| | university email | required, ends with university domain |
| | roll no (universityId) | required, <= 30, pattern e.g. `\d{2}[A-Z]-\d{4}` |
| | program | required, <= 80 |
| | password | >= 8 chars, letter + digit |
| | verification code | exactly 6 digits |
| Login | email/ID, password | required |
| Portfolio item | title | required, <= 100 |
| | description | <= 1000 |
| | category, link/file | required; link `http(s)://` or existing file path; file <= 5 MB |
| | completion date | required, not in the future |
| Payout | ref, title, provider | required, <= 60/100/40 |
| Post gig | title | required, <= 100 |
| | description | required, <= 2000 |
| | budget min/max | decimals > 0, max >= min |
| | deadline | required, future |
| | skills | at least 1 |
| Search | keyword | <= 60; budget range min <= max |
| Bid | amount | decimal > 0 (warn if above budget) |
| | delivery days | integer 1-365 |
| | message | required, <= 1000 |
| Milestone | title | required, <= 100 |
| | due date | required, <= contract deadline, min days rule |
| | amount | decimal > 0, total = contract amount |
| Submit work | deliverable | required, <= 500; file <= 10 MB |
| | notes | <= 1000 |
| Payment | card number | 16 digits (Luhn), expiry future, CVV 3 digits |
| Review | rating | integer 1-5 |
| | comment | <= 500 |

Parse numbers/dates in the UI with safe helpers (`NumberFormatException` -> `ValidationException`); never let a raw parse exception reach the user.

---

## 11. UI plan (JavaFX)

### 11.1 Screens (each maps to an SSD; keep names identical in code and in the demo)

| Screen | UC | Main controls |
|---|---|---|
| `RegisterScreen` | UC1 | form + "Send code" + code field + "Verify" |
| `LoginScreen` | UC2 | email/ID, password, Login, link to Register |
| `DashboardScreen` | - | role switch (Freelancer / Client), cards to each area, logout |
| `ProfileScreen` | UC3 | TabPane: Portfolio (TableView + Add/Edit/Delete), Skills (ListView + add/remove), Payout |
| `PostGigScreen`, `MyGigsScreen` | UC4 | form with skills multi-select; table of my gigs with status + expiry date |
| `BrowseGigsScreen` | UC5 | search bar, filters, sort ComboBox (GigSortOrder), results TableView |
| `GigDetailsScreen` | UC5/UC6 | details, client rating + cancellation count, "Place bid" |
| `BidScreen`, `MyBidsScreen` | UC6 | bid form; list with status (Pending/Accepted/Rejected/Expired) |
| `BidsReviewScreen` | UC7 | bids table, view bid + portfolio, Accept / Reject |
| `ContractScreen` | UC8 | contract summary, status, final confirm / cancel |
| `MilestonesScreen` | UC9 | editable list + remaining amount + Propose (client) / Agree (freelancer) |
| `SubmitWorkScreen` | UC10 | milestone list, deliverable field/file chooser, notes |
| `PaymentScreen` | UC11 | milestone review, fee summary, card dialog, Request changes |
| `ReviewScreen` | UC12 | star rating (5 toggle buttons), comment |
| `EmployeesScreen` | D4 | TextArea with `EmployeeManager` report (section 14) |

### 11.2 Rules
- Every handler: `button.setOnAction(e -> run(() -> { ... controller.method(...) ... }))` so exceptions reach `ErrorHandler`.
- Screens call **controllers only** and use **DTO records**. No domain imports in `ui`.
- Show status with `StatusBadge` (colour by status string). Keep one consistent layout helper (`FormGrid`).
- DB calls are quick on a local Oracle; call them on the FX thread. If a screen is slow, wrap in `javafx.concurrent.Task` (P2).
- The window title and a footer show the logged-in student and role (proves JWT-based identity).
- Add a hidden **Developer menu**: "Run expiry check now", "Advance clock +31 days" (swap a mutable `Clock`), "Show demo inbox". These make the demo smooth and show D-18.

### 11.3 Composition root

```java
public class App extends Application {
    @Override public void start(Stage stage) {
        AppConfig cfg = AppConfig.load();                    // builds Database, repositories, adapters, controllers
        Navigator nav = new Navigator();
        nav.go(new LoginScreen(nav, cfg.auth()));
        stage.setScene(new Scene(nav.root(), 1100, 720));
        stage.setTitle("GigVerse"); stage.show();
        cfg.expiryService().start();                         // daily gig-expiry job (UC7 ext 2b)
    }
    public static void main(String[] a) { launch(a); }
}
public final class AppConfig {                               // the ONLY class that writes "new Oracle..."
    public static AppConfig load() {
        Properties p = PropertiesLoader.load("app.properties");
        Clock clock = Clock.systemDefaultZone();
        Database db = Database.init(p);
        StudentRepository students = new OracleStudentRepository(db);
        GigRepository gigs = new OracleGigRepository(db);
        ContractRepository contracts = new OracleContractRepository(db);
        ReviewRepository reviews = new OracleReviewRepository(db);
        TokenService tokens = new JwtTokenService(p.getProperty("jwt.secret"), clock);
        EmailVerificationService email = ServiceFactory.email(p);
        EnrollmentService enrollment = ServiceFactory.enrollment(p, db);
        PaymentGateway gateway = ServiceFactory.gateway(p);
        SessionContext session = new SessionContext(tokens);
        AuthController auth = new AuthController(session, students, email, enrollment, tokens, clock, db);
        // ... build the other six controllers the same way, store them in fields with accessors
    }
}
```

---

## 12. Design deltas: update D5 (diagram and SDs) so design = code

The code needs a few things the D5 diagram does not show. Add them to the Mermaid diagram (and to the listed SD) **before the demo**; then "100% mapping" is true.

| # | Delta | Reason | Where to add |
|---|---|---|---|
| 1 | `BidController ..> ContractRepository` and `save(c)` message after `createContract` | UC7 must persist the new contract (D5 SD7 only saved the gig) | class diagram + SD7 |
| 2 | Realization classes `OracleStudentRepository`, `OracleGigRepository`, `OracleContractRepository`, `OracleReviewRepository` implementing the four repository interfaces | D-06 | class diagram |
| 3 | `BaseController` (abstract) and `SessionContext`; controllers extend it | JWT identity per call (D-13) | class diagram |
| 4 | `UnitOfWork` interface + `Database` (Singleton) | D-12 | class diagram |
| 5 | `MilestoneState` interface + 7 state classes; `MilestoneStatus` enum | D-10 | class diagram |
| 6 | Enums (`GigStatus`, `BidStatus`, ...) typed in place of `status : String`; `ReviewerRole`, `GigSortOrder` | D-11, D-19 | class diagram note: "status stored as String in DB" |
| 7 | DTO records (`BidView`, `GigDetails`, `ContractSummary`, ...) as return types | D-15 | note on the diagram: "DTOs = SSD return values" |
| 8 | `Validator` and exception hierarchy | D-17 | class diagram (small box) |
| 9 | `GigExpiryService` (system timer actor) calling `GigRepository.findOpenExpired` + `Gig.expire` | UC7 extension 2b | class diagram + one extra mini-SD |
| 10 | `StudentRepository.findAllSkills()`, `ContractRepository.findForUser()`, `GigRepository.findOpenExpired()` | list screens | class diagram operations |
| 11 | `AppConfig` / `ServiceFactory` (composition root) | D-14 | optional, one box |
| 12 | UI layer: `Screen`, `Navigator` | rubric asks for an SSD-to-UI mapping | optional box or the table in section 11 |

Also keep a **traceability table** (SSD event -> controller method -> screen) in the documentation: sections 4.2 and 9 already contain it.

---

## 13. Work split, schedule and team rules

### 13.1 Split (12 UCs, 6 per member; each member must be able to demo and explain theirs)

| | Member A | Member B |
|---|---|---|
| Use cases | UC1, UC2, UC3, UC4, UC5, UC6 | UC7, UC8, UC9, UC10, UC11, UC12 |
| Layers owned | Schema, `Database`, `DataSeeder`, `JwtTokenService`, `SessionContext`, `Validator`, exceptions, `Navigator`/`Screen`, `StudentRepository`, `GigRepository` | `ContractRepository`, `ReviewRepository`, State classes, `PaymentGateway` adapter, `GigExpiryService`, `EmployeesScreen` |
| Domain classes | University, Student, Profile family, Skill, PortfolioItem, PayoutAccount, Gig, Bid | Contract, Milestone (+states), Submission, Payment, Review |
| Patterns to explain | Controller (Auth/Gig/Bid), Creator (Student, Gig, Bid), Singleton, Adapter (Email/Enrollment/JWT), Strategy | State, Information Expert (Contract/Milestone), Creator chain from Bid, Adapter (Gateway), transactions |

Why this split: B's use cases are the richest (rubric: "login and registration are not the main use cases"), A owns the foundation everyone needs first. Swap names as you like. Each member should also **read the other's** classes once, because instructors ask "who wrote this" and then "explain that class".

### 13.2 Schedule (today is Friday 20 Nov 2026; demos start next week)

| When | A | B | Checkpoint |
|---|---|---|---|
| **Fri night (3-4 h)** | Create Maven project, GitHub repo, `app.properties`, DB user, `schema.sql`, `Database`, exceptions, `Validator`, `Navigator`/`Screen`, `DataSeeder` | Domain skeletons for Contract family + State classes with unit tests; `ContractRepository` interface; DTO names | **Freeze**: schema, domain class signatures, DTO names, controller method names (from D5). Both push to `main`. |
| **Sat morning** | UC1, UC2 end to end (screen -> controller -> repo -> DB) | UC7, UC8 (use seeded gigs/bids) | Demo to each other |
| **Sat afternoon** | UC3, UC4 | UC9, UC10 | |
| **Sat evening** | UC5, UC6 | UC11 | Full happy path: register -> post -> bid -> accept -> milestones -> submit -> pay |
| **Sun morning** | Extensions + validation for UC1-UC6 | UC12, extensions for UC7-UC11 | All P0 done |
| **Sun afternoon** | Unit tests, `grep` rules, package-dependency check, polish UI | Same for B; D4 `Employee` screen | Code freeze for features |
| **Sun evening** | Update D5 diagrams (section 12), screenshots | Documentation draft | |
| **Mon** | Rehearse demo twice, fix only bugs | Final doc | Tag `v1.0-demo` |

If you fall behind: **drop P2/P3, never drop P0 extensions that a demo will show** (login failure, duplicate bid, declined payment, illegal state).

### 13.3 Git and collaboration rules
- One private repo; `main` always runs. Branch per use case (`uc7-accept-bid`), merge by small PRs, pull before you push.
- Avoid conflicts: shared files (`AppConfig`, `schema.sql`, `Navigator`, `pom.xml`) are changed only by announcing it in chat first.
- Commit messages name the UC (`UC9: validate minimum milestone duration`).
- Do not commit passwords: use `app.properties.example`.

---

## 14. D4 `Employee` module inside the project

- Keep your D4 classes but put them in `gigverse.employee` (your D4 PDF used `package gigVerse;`; change the package line and fix imports).
- Add `public String report()` to `EmployeeManager` that returns the text of `displayAll()` (a StringBuilder joining `e.display()`), so the UI can show it.
- `EmployeesScreen` (Help menu -> "University Employees (D4)") loads the 9 sample employees and shows the report in a read-only `TextArea`. Time: 30 minutes. Priority P2, but it shows the D4 polymorphism (`List<Employee>`, overridden methods, caps in setters) and costs little.

---

## 15. Optional real adapters (P3 - only after every P0/P1 item works)

| Adapter | Real implementation | Effort | Notes |
|---|---|---|---|
| Email | `SmtpEmailVerifier` with Jakarta Mail + a Gmail app password; send a real code to the university email | 1-2 h | set `email=smtp` in `app.properties`; keep mock as default |
| Payment | `StripeGatewayAdapter` using Java `HttpClient` against Stripe **test mode** (PaymentIntents) | 3-4 h | needs API key and a test card; payouts need Connect - keep payout simulated and say so |
| Enrollment | `ApiEnrollmentClient` against a tiny local REST stub | 1 h | only to show the second implementation of the interface |

Even one real adapter is excellent evidence for Protected Variations, but a **working demo with mocks beats a broken real integration**.

---

## 16. Testing (cheap, high value)

JUnit tests on the BL only (no DB, no JavaFX; use fake in-memory repositories and a fixed `Clock`):

| Test | Proves |
|---|---|
| `GigTest.expiresAfter30Days`, `acceptBidRejectsOthers`, `cannotBidOnOwnGig`, `duplicateBidRefused` | Information Expert / Creator rules |
| `ContractTest.milestoneTotalMustMatch`, `minimumDurationEnforced`, `afterDeadlineRejected`, `max10Milestones` | UC9 rules |
| `MilestoneStateTest.illegalTransitionsThrow`, `happyPathDraftToPaid` | State pattern |
| `ProfileTest.runningAverage`, `ratingOutsideRangeRejected` | Inheritance/polymorphism |
| `ReviewTest.freelancerCanRateClientAfterCancel`, `onlyOneReviewPerParty` | UC12 rules |
| `StudentTest.enrollmentValidity`, `JwtTokenServiceTest.expiresAtEnrollmentEnd`, `tamperedTokenRejected` | UC2 |
| `EmployeeTest.caps` | D4 |

**Manual test script** (also your demo script, section 17). Tick every extension you plan to show.

---

## 17. Demo plan and question bank

### 17.1 Demo script (10 minutes, rehearse twice)
1. (30 s) Show the package tree and the D5 class diagram side by side. State the layer rule; run the two `grep` checks.
2. (1 min) Register `newstudent` (show demo inbox code), show the row in `STUDENTS` (UUID, hash).
3. (1 min) Log in as `zain` (expired enrollment) -> extension 5a, show new validity date, show JWT claims decoded.
4. (1 min) As `sara`: add a skill and a portfolio item (edit + delete too).
5. (1 min) As `omar`: post a gig (30-day expiry) -> show `GIGS` and `GIG_SKILLS`.
6. (1 min) As `sara`: browse (only matching gigs), place a bid; try a second bid (refused).
7. (1 min) As `omar`: review bids, accept one -> contract created; show others REJECTED; as `sara` see "Rejected".
8. (2 min) Define milestones (show an impossible one rejected), propose; as `sara` agree.
9. (1 min) `sara` submits work; submit again -> State pattern refuses.
10. (1 min) `omar` approves and pays: declined card first (no DB change), then success; show `PAYMENTS` and payout.
11. (30 s) Both rate each other; show the two different averages.
12. (30 s) Developer menu: advance clock +31 days, run expiry, show an EXPIRED gig and its EXPIRED bids.
Finish with the pattern table (5.3).

### 17.2 Likely questions and the answer you give

| Question | Answer |
|---|---|
| Why layers? | Separation of concerns; BL has no JavaFX/JDBC imports, replaceable UI/DB; rubric criterion; unit-testable. Show the grep. |
| Where is GRASP Controller? | Seven use-case controllers in `bl.controller`; they coordinate, contain no rules. JavaFX handlers only call them. |
| Why not one controller? | Low cohesion / bloated. We grouped by use-case family. |
| Show Information Expert | `Gig.acceptBid`, `Gig.isExpired`, `Contract.proposeMilestones`: the class holding the data decides. |
| Show Creator | `Gig.placeBid` creates `Bid`; constructor is package-private so no one else can. |
| Why are constructors package-private? What about the DB? | Enforces Creator; DB layer uses documented `restore(...)` factories. Trade-off accepted. |
| Low Coupling evidence? | UI -> controllers/DTOs only; controllers -> interfaces; DB/adapters implement BL interfaces; wiring only in `AppConfig`. |
| High Cohesion? | Each controller one use-case family; domain classes small; `Validator`, repositories separate. |
| Protected Variations? | Four SPI interfaces (email, enrollment, payment, token) and repository interfaces; swapping mock to real is one class + one config line. |
| Is your payment/email real? | The adapters are sandbox implementations behind the interfaces; design supports real providers (show `ServiceFactory`). Optional real adapter if built. |
| Where is inheritance? | `Profile` -> `ClientProfile`/`FreelancerProfile`; exception hierarchy; milestone states; `Screen`; D4 `Employee`. |
| Why is Student not a subclass of Client and Freelancer? | One person has both roles at once; composition over inheritance. |
| Where is polymorphism without `if`? | `reviewee.addRating(r)` on `Profile`; `milestone.state.agree()`; `gateway.createCharge`; `List<Employee>` loop; enum constant methods. |
| Why State pattern only for Milestone? | Rich transition rules; other statuses have few simple transitions, State would be over-engineering. |
| Composition vs aggregation? | Show D5: Contract owns Milestones (cascade), Gig only references Skills (no cascade). |
| How do you keep data consistent? | `UnitOfWork`/`Database.transactional`; UC7 and UC11 are single transactions; DB constraints as second line of defence (UNIQUE, CHECK, FK). |
| How is JWT used? | Issued at login (user UUID + roles, expiry <= enrollment validity), kept in `SessionContext`, validated on every controller call. No server session. |
| Where is validation? | UI quick checks; authoritative `Validator` + domain invariants in BL; DB CHECK constraints. |
| SQL injection? | Only `PreparedStatement` with bound parameters; the only dynamic SQL is placeholder lists and fixed `ORDER BY` constants. |
| Why DTOs? | SSD return values; stop the UI from mutating domain objects. |
| How do searches use indexes? | `ix_gigs_search (status, university_id, expiry_date)`, `gig_skills` PK/index; show the explain plan. |
| How does your design match D5? | Same class and method names; deltas listed in section 12 and the diagram is updated. |
| What would you change with more time? | Real adapters, notifications, pagination, withdraw/counter-propose polish, admin role. |

---

## 18. Documentation checklist (10 marks - "follow the given template")

The rubric says "following given template" - open the template your instructor shared on Classroom and map these items to its headings. Typical content:
- [ ] Cover, group members, UC-to-member assignment (section 13.1).
- [ ] D2 proposal summary (note what changed: simulated third parties, JavaFX).
- [ ] D3 use case diagram + fully dressed UCs (use the current versions).
- [ ] D4 domain model + SSDs + code integration.
- [ ] **Updated D5** class diagram (with section 12 deltas), 12 SDs, GRASP explanation.
- [ ] Database: ERD (draw it from section 8.1), table list, CRUD table (8.3), index list.
- [ ] Design decisions (copy section 5 and 5.3).
- [ ] Traceability table: SSD event -> controller -> screen -> table.
- [ ] Screenshots of **every screen** with a one-line caption; images must be readable.
- [ ] Test evidence: JUnit run + manual script results.
- [ ] How to build and run, `app.properties.example`, seed accounts.
- [ ] Known limitations (what is simulated, what is out of scope).

---

## 19. Pitfalls and quick fixes

| Problem | Fix |
|---|---|
| `ORA-00904 invalid identifier` / reserved words | do not name columns `comment`, `date`, `level`, `position`; use the names in 8.1 |
| IDENTITY not supported | Oracle 12c+ required (XE 21c is fine) |
| JavaFX "missing runtime components" | run with `mvn javafx:run`, not by double-clicking the jar; keep `javafx-controls` dependency |
| `NoClassDefFoundError: oracle...` | driver missing from the classpath -> `ojdbc11` dependency in the POM |
| Listener not reachable | start `OracleServiceXE` and `OracleXETNSListener`; use the service name `XEPDB1` |
| Dates off by one | store `DATE` for deadlines (no time), `TIMESTAMP` for events; always pass `java.sql.Date/Timestamp` via `setObject(LocalDate)` |
| Money as `double` | always `BigDecimal` / `NUMBER(10,2)` |
| UI freezes | long call on FX thread -> `Task` |
| "It works on my machine" | seed script + `app.properties.example`, test a fresh clone on the other laptop on Saturday night |
| Tempted to add features | no: finish P0 extensions, tests and documentation first |

---
*End of guide.* Section 5 (decisions), 5.3 (pattern table), 12 (design deltas) and 17.2 (question bank) are the four parts to study before the demo.
