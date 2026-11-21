package gigverse.bl.controller;

import gigverse.bl.domain.Bid;
import gigverse.bl.domain.Contract;
import gigverse.bl.domain.FreelancerProfile;
import gigverse.bl.domain.Gig;
import gigverse.bl.domain.Student;
import gigverse.bl.dto.BidData;
import gigverse.bl.dto.BidView;
import gigverse.bl.dto.ContractSummary;
import gigverse.bl.exception.BusinessRuleException;
import gigverse.bl.exception.NotFoundException;
import gigverse.bl.exception.ValidationException;
import gigverse.bl.repository.ContractRepository;
import gigverse.bl.repository.GigRepository;
import gigverse.bl.repository.StudentRepository;
import gigverse.bl.repository.UnitOfWork;
import gigverse.bl.security.SessionContext;
import gigverse.bl.validation.Validator;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class BidController extends BaseController {

    private final StudentRepository students;
    private final GigRepository gigs;
    private final ContractRepository contracts;
    private final UnitOfWork uow;
    private final Clock clock;

    private Long currentGigId;

    public BidController(SessionContext session,
                         StudentRepository students,
                         GigRepository gigs,
                         ContractRepository contracts,
                         UnitOfWork uow,
                         Clock clock) {
        super(session);
        this.students = students;
        this.gigs = gigs;
        this.contracts = contracts;
        this.uow = uow;
        this.clock = clock;
    }

    public void startBid(Long gigId) {
        requireCurrentUser();
        if (gigId == null) {
            throw new NotFoundException("Gig not found.");
        }
        this.currentGigId = gigId;
    }

    public void submitBid(BidData data) {
        UUID userId = requireCurrentUser();
        if (currentGigId == null) {
            throw new BusinessRuleException("No gig selected.");
        }
        if (data == null) {
            throw new ValidationException("bid", "Bid data is required.");
        }
        Validator.of()
                .positive("amount", data.amount())
                .range("deliveryDays", data.deliveryDays(), 1, 365)
                .required("proposalMessage", data.proposalMessage())
                .maxLength("proposalMessage", data.proposalMessage(), 1000)
                .throwIfInvalid();

        uow.transactional(() -> placeBid(userId, data));
    }

    private void placeBid(UUID userId, BidData data) {
        Gig gig = gigs.findById(currentGigId)
                .orElseThrow(() -> new NotFoundException("Gig not found."));
        Student student = students.findById(userId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        FreelancerProfile freelancer = student.getFreelancerProfile();
        if (freelancer == null) {
            throw new BusinessRuleException("Freelancer profile not found.");
        }

        if (!student.getUniversityId().equals(gig.getUniversityId()) || !gig.matches(freelancer.getSkills())) {
            throw new BusinessRuleException("This gig is outside your university or skills.");
        }
        if (data.amount() != null && gig.getBudgetMax() != null
                && data.amount().compareTo(gig.getBudgetMax()) > 0 && !data.confirmedAboveBudget()) {
            throw new BusinessRuleException("Bid amount is above the gig budget. Please confirm to continue.");
        }

        gig.placeBid(freelancer, data.amount(), data.deliveryDays(), data.proposalMessage(), clock);
        gigs.save(gig);
    }

    public List<BidView> openMyGig(Long gigId) {
        UUID userId = requireCurrentUser();
        if (gigId == null) {
            throw new NotFoundException("Gig not found.");
        }
        Gig gig = gigs.findById(gigId)
                .orElseThrow(() -> new NotFoundException("Gig not found."));
        gig.requireOwnedBy(userId);
        this.currentGigId = gigId;
        return gig.getBids().stream().map(this::toView).collect(Collectors.toList());
    }

    public BidView viewBid(Long bidId) {
        UUID userId = requireCurrentUser();
        Gig gig = requireCurrentOwnedGig(userId);
        Bid bid = gig.getBids().stream()
                .filter(b -> bidId != null && bidId.equals(b.getBidId()))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Bid not found."));
        return toView(bid);
    }

    public ContractSummary acceptBid(Long bidId) {
        UUID userId = requireCurrentUser();
        if (bidId == null) {
            throw new NotFoundException("Bid not found.");
        }
        return uow.transactional(() -> {
            Gig gig = requireCurrentOwnedGig(userId);
            Bid accepted = gig.acceptBid(bidId, clock);
            Student bidder = students.findById(accepted.getFreelancer().getUserId())
                    .orElseThrow(() -> new NotFoundException("Bidder no longer exists."));
            if (bidder.getStatus() != gigverse.bl.domain.StudentStatus.VERIFIED || !bidder.isEnrollmentValid(clock)) {
                throw new BusinessRuleException("The bidder must have active enrollment.");
            }
            if (bidder.getFreelancerProfile() == null || !bidder.getFreelancerProfile().hasPayoutAccount()) {
                throw new BusinessRuleException("The bidder must add a payout account before acceptance.");
            }
            Contract contract = accepted.createContract(clock);
            gigs.save(gig);
            contracts.save(contract);
            return ContractSummary.from(contract);
        });
    }

    private Gig requireCurrentOwnedGig(UUID userId) {
        if (currentGigId == null) {
            throw new BusinessRuleException("No gig selected.");
        }
        Gig gig = gigs.findById(currentGigId)
                .orElseThrow(() -> new NotFoundException("Gig not found."));
        gig.requireOwnedBy(userId);
        return gig;
    }

    private BidView toView(Bid bid) {
        String name = "";
        double rating = 0.0;
        if (bid.getFreelancer() != null) {
            rating = bid.getFreelancer().getAverageRating();
            if (bid.getFreelancer().getUserId() != null) {
                Student s = students.findById(bid.getFreelancer().getUserId()).orElse(null);
                if (s != null) {
                    name = s.getName();
                }
            }
        }
        return new BidView(
                bid.getBidId(),
                bid.getAmount(),
                bid.getDeliveryDays(),
                rating,
                name,
                bid.getStatus()
        );
    }
}
