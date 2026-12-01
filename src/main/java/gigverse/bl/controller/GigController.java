package gigverse.bl.controller;

import gigverse.bl.domain.ClientProfile;
import gigverse.bl.domain.FreelancerProfile;
import gigverse.bl.domain.Gig;
import gigverse.bl.domain.GigSortOrder;
import gigverse.bl.domain.Skill;
import gigverse.bl.domain.Student;
import gigverse.bl.dto.GigData;
import gigverse.bl.dto.GigDetails;
import gigverse.bl.exception.BusinessRuleException;
import gigverse.bl.exception.NotFoundException;
import gigverse.bl.exception.ValidationException;
import gigverse.bl.repository.GigRepository;
import gigverse.bl.repository.StudentRepository;
import gigverse.bl.security.SessionContext;
import gigverse.bl.validation.Validator;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class GigController extends BaseController {

    private final StudentRepository students;
    private final GigRepository gigs;
    private final Clock clock;
    private final int expiryDays;
    private final gigverse.bl.repository.UnitOfWork uow;

    public GigController(SessionContext session,
                         StudentRepository students,
                         GigRepository gigs,
                         Clock clock,
                         int expiryDays, gigverse.bl.repository.UnitOfWork uow) {
        super(session);
        this.students = students;
        this.gigs = gigs;
        this.clock = clock;
        this.expiryDays = expiryDays;
        this.uow = uow;
    }

    public void startPostGig() {
        requireCurrentUser();
    }

    public void submitGig(GigData data) {
        UUID userId = requireCurrentUser();
        validateGigData(data);

        Student student = students.findById(userId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        ClientProfile client = student.getClientProfile();
        if (client == null) {
            throw new BusinessRuleException("Client profile not found.");
        }

        Set<Skill> requiredSkills = resolveSkills(data.requiredSkillIds());
        if (requiredSkills.isEmpty()) {
            throw new BusinessRuleException("At least one valid required skill must be selected.");
        }

        Gig gig = client.postGig(data, requiredSkills, clock, expiryDays);
        gigs.save(gig);
    }

    public List<GigDetails> myGigs() {
        UUID user = requireCurrentUser();
        expireOpenGigs();
        return gigs.findForClient(user).stream().map(this::toDetails).toList();
    }

    public List<String> myBids() {
        UUID user = requireCurrentUser();
        expireOpenGigs();
        return gigs.findForBidder(user).stream().flatMap(gig -> gig.getBids().stream()
                .filter(bid -> user.equals(bid.getFreelancer().getUserId()))
                .map(bid -> "Bid #" + bid.getBidId() + " on gig #" + gig.getGigId() + " " + gig.getTitle()
                        + " | " + bid.getAmount() + " | " + bid.getStatus())).toList();
    }

    public List<GigDetails> browseGigs() {
        UUID userId = requireCurrentUser();
        Student student = students.findById(userId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        FreelancerProfile freelancer = student.getFreelancerProfile();
        if (freelancer == null) {
            throw new BusinessRuleException("Freelancer profile not found.");
        }
        if (freelancer.getSkills() == null || freelancer.getSkills().isEmpty()) {
            throw new BusinessRuleException("Add skills first.");
        }

        expireOpenGigs();
        List<Gig> results = gigs.findOpenMatching(student.getUniversityId(), userId, freelancer.getSkills());
        return results.stream().map(this::toDetails).collect(Collectors.toList());
    }

    public List<GigDetails> searchGigs(String keyword,
                                       String category,
                                       BigDecimal budgetMin,
                                       BigDecimal budgetMax,
                                       GigSortOrder sortOrder) {
        UUID userId = requireCurrentUser();
        Student student = students.findById(userId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        FreelancerProfile freelancer = student.getFreelancerProfile();
        Set<Skill> skills = freelancer == null ? Set.of() : freelancer.getSkills();

        if (skills == null || skills.isEmpty()) {
            throw new BusinessRuleException("Add skills first.");
        }
        expireOpenGigs();
        List<Gig> results = gigs.search(
                student.getUniversityId(),
                userId,
                skills,
                keyword,
                category,
                budgetMin,
                budgetMax,
                sortOrder
        );
        return results.stream().map(this::toDetails).collect(Collectors.toList());
    }

    public GigDetails selectGig(Long gigId) {
        UUID user = requireCurrentUser();
        if (gigId == null) {
            throw new NotFoundException("Gig not found.");
        }
        Gig gig = gigs.findById(gigId)
                .orElseThrow(() -> new NotFoundException("Gig not found."));
        Student student = students.findById(user).orElseThrow(() -> new NotFoundException("Student not found."));
        FreelancerProfile profile = student.getFreelancerProfile();
        if (!student.getUniversityId().equals(gig.getUniversityId()) || user.equals(gig.getClient().getUserId())
                || profile == null || profile.getSkills().isEmpty() || !gig.matches(profile.getSkills())) {
            throw new NotFoundException("Gig not found.");
        }
        gig.requireOpen(clock);
        return toDetails(gig);
    }

    private void expireOpenGigs() {
        for (Gig expired : gigs.findOpenExpired(clock)) {
            uow.transactional(() -> gigs.findById(expired.getGigId()).filter(g -> g.isExpired(clock)).ifPresent(g -> {
                g.expire();
                gigs.save(g);
            }));
        }
    }

    private void validateGigData(GigData data) {
        if (data == null) {
            throw new ValidationException("gig", "Gig data is required.");
        }
        Validator.of()
                .required("title", data.title())
                .maxLength("title", data.title(), 100)
                .required("description", data.description())
                .maxLength("description", data.description(), 2000)
                .required("category", data.category())
                .positive("budgetMin", data.budgetMin())
                .positive("budgetMax", data.budgetMax())
                .futureDate("deadline", data.deadline(), clock)
                .throwIfInvalid();

        if (data.budgetMax() != null && data.budgetMin() != null
                && data.budgetMax().compareTo(data.budgetMin()) < 0) {
            throw new ValidationException("budgetMax", "Maximum budget must be greater than or equal to minimum budget.");
        }
        if (data.requiredSkillIds() == null || data.requiredSkillIds().isEmpty()) {
            throw new ValidationException("requiredSkills", "At least one required skill must be selected.");
        }
    }

    private Set<Skill> resolveSkills(Set<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return Set.of();
        }
        Set<Long> wanted = new LinkedHashSet<>(skillIds);
        Set<Skill> resolved = new LinkedHashSet<>();
        for (Skill skill : students.findAllSkills()) {
            if (skill != null && wanted.contains(skill.getSkillId())) {
                resolved.add(skill);
            }
        }
        return resolved;
    }

    private GigDetails toDetails(Gig gig) {
        String clientName = "";
        double avg = 0.0;
        int cancel = 0;
        if (gig.getClient() != null && gig.getClient().getUserId() != null) {
            Student clientStudent = students.findById(gig.getClient().getUserId()).orElse(null);
            if (clientStudent != null) {
                clientName = clientStudent.getName();
            }
            avg = gig.getClient().getAverageRating();
            cancel = gig.getClient().getCancellationCount();
        }
        Set<String> skillNames = gig.getRequiredSkills() == null ? Set.of()
                : gig.getRequiredSkills().stream()
                .map(Skill::getName)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return new GigDetails(
                gig.getGigId(),
                gig.getTitle(),
                gig.getDescription(),
                gig.getCategory(),
                gig.getBudgetMin(),
                gig.getBudgetMax(),
                gig.getDeadline(),
                gig.getStatus(),
                clientName,
                avg,
                cancel,
                skillNames,
                gig.getBids().size(),
                gig.getBids().stream().filter(b -> b.getStatus() == gigverse.bl.domain.BidStatus.PENDING).count()
        );
    }
}
