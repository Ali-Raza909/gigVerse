package gigverse.bl.domain;

import gigverse.bl.dto.MilestoneData;
import gigverse.bl.exception.AuthorizationException;
import gigverse.bl.exception.BusinessRuleException;
import gigverse.bl.exception.NotFoundException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Contract {

    private Long contractId;
    private final Bid bid;
    private final ClientProfile client;
    private final FreelancerProfile freelancer;
    private final BigDecimal agreedAmount;
    private final LocalDate deadline;
    private final LocalDateTime createdDate;
    private ContractStatus status;
    private final List<Milestone> milestones = new ArrayList<>();
    private final List<Review> reviews = new ArrayList<>();

    Contract(Long contractId, Bid bid, ClientProfile client, FreelancerProfile freelancer,
             BigDecimal agreedAmount, LocalDate deadline, LocalDateTime createdDate, ContractStatus status) {
        this.contractId = contractId;
        this.bid = bid;
        this.client = client;
        this.freelancer = freelancer;
        this.agreedAmount = agreedAmount;
        this.deadline = deadline;
        this.createdDate = createdDate;
        this.status = status == null ? ContractStatus.PENDING_AGREEMENT : status;
    }

    public static Contract restore(Long contractId, Bid bid, ClientProfile client, FreelancerProfile freelancer,
                                   BigDecimal agreedAmount, LocalDate deadline, LocalDateTime createdDate,
                                   ContractStatus status, List<Milestone> milestones, List<Review> reviews) {
        Contract contract = new Contract(contractId, bid, client, freelancer, agreedAmount, deadline, createdDate, status);
        if (milestones != null) {
            contract.milestones.addAll(milestones);
        }
        if (reviews != null) {
            contract.reviews.addAll(reviews);
        }
        return contract;
    }

    public BigDecimal addMilestone(MilestoneData data, int minDays) {
        if (status != ContractStatus.PENDING_AGREEMENT) {
            throw new BusinessRuleException("Milestones can only be changed before the contract is active.");
        }
        if (milestones.size() >= 10) {
            throw new BusinessRuleException("A contract can have at most 10 milestones.");
        }
        if (milestones.stream().anyMatch(m -> m.getStatus() != MilestoneStatus.DRAFT)) {
            throw new BusinessRuleException("Only a draft schedule can be changed.");
        }
        if (data == null || data.amount() == null || data.amount().signum() <= 0
                || data.amount().stripTrailingZeros().scale() > 2) {
            throw new BusinessRuleException("Enter a positive milestone amount with at most two decimal places.");
        }
        if (data.title() == null || data.title().isBlank() || data.title().length() > 100
                || (data.description() != null && data.description().length() > 500)) {
            throw new BusinessRuleException("Enter a title (up to 100 characters) and a description of up to 500 characters.");
        }
        LocalDate due = data.dueDate();
        if (due == null || due.isAfter(deadline) || due.isBefore(createdDate.toLocalDate().plusDays(minDays))
                || milestones.stream().anyMatch(m -> Math.abs(m.getDueDate().toEpochDay() - due.toEpochDay()) < minDays)) {
            throw new BusinessRuleException("Choose a date within the deadline and at least " + minDays
                    + " days from contract creation and other milestones.");
        }
        BigDecimal allocated = allocatedAmount();
        BigDecimal remaining = agreedAmount.subtract(allocated);
        if (allocated.add(data.amount()).compareTo(agreedAmount) > 0) {
            throw new BusinessRuleException("Amounts exceed the contract amount.");
        }
        Milestone milestone = new Milestone(null, this, milestones.stream().mapToInt(Milestone::getSeqNo).max().orElse(0) + 1, data.title(), data.description(),
                data.dueDate(), data.amount());
        milestones.add(milestone);
        return remaining.subtract(data.amount());
    }

    public void removeDraft(long milestoneId) {
        Milestone m = findMilestone(milestoneId);
        if (status != ContractStatus.PENDING_AGREEMENT || m.getStatus() != MilestoneStatus.DRAFT) {
            throw new BusinessRuleException("Only draft milestones can be removed.");
        }
        milestones.remove(m);
    }

    public void proposeMilestones(int minDays) {
        if (milestones.isEmpty()) {
            throw new BusinessRuleException("Add at least one milestone.");
        }
        BigDecimal total = allocatedAmount();
        if (total.compareTo(agreedAmount) != 0) {
            throw new BusinessRuleException("Amounts must add up to " + agreedAmount
                    + " (difference " + agreedAmount.subtract(total) + ").");
        }
        List<Milestone> ordered = milestonesByDueDate();
        LocalDate previous = createdDate == null ? LocalDate.now() : createdDate.toLocalDate();
        for (Milestone milestone : ordered) {
            if (milestone.getDueDate() == null) {
                throw new BusinessRuleException("Milestone due date is required.");
            }
            if (deadline != null && milestone.getDueDate().isAfter(deadline)) {
                throw new BusinessRuleException("'" + milestone.getTitle() + "' is after the contract deadline.");
            }
            if (milestone.getDueDate().isBefore(previous.plusDays(minDays))) {
                throw new BusinessRuleException("'" + milestone.getTitle() + "' needs at least " + minDays
                        + " days after the previous milestone.");
            }
            previous = milestone.getDueDate();
        }
        for (Milestone milestone : milestones) {
            milestone.propose();
        }
    }

    public void agreeMilestones() {
        if (milestones.isEmpty()) {
            throw new BusinessRuleException("No milestones to agree to.");
        }
        for (Milestone milestone : milestones) {
            milestone.agree();
        }
    }

    public void activate() {
        if (status != ContractStatus.PENDING_AGREEMENT) {
            throw new BusinessRuleException("Only a pending contract can be activated.");
        }
        if (milestones.isEmpty()) {
            throw new BusinessRuleException("Milestones must be agreed before activation.");
        }
        boolean allAgreed = milestones.stream().allMatch(m -> m.getStatus() == MilestoneStatus.AGREED);
        if (!allAgreed) {
            throw new BusinessRuleException("All milestones must be agreed before activation.");
        }
        status = ContractStatus.ACTIVE;
    }

    public void cancel() {
        if (status == ContractStatus.COMPLETED) {
            throw new BusinessRuleException("A completed contract cannot be cancelled.");
        }
        status = ContractStatus.CANCELLED;
    }

    public void submitWork(long milestoneId, String deliverable, String notes, Clock clock) {
        requireActiveForWork();
        Milestone milestone = findMilestone(milestoneId);
        milestone.submitWork(deliverable, notes, clock);
    }

    public void requestRevision(long milestoneId) {
        requireActiveForWork();
        Milestone milestone = findMilestone(milestoneId);
        milestone.requestRevision();
    }

    public Payment approveMilestone(long milestoneId, String gatewayRef, Clock clock) {
        requireActiveForWork();
        Milestone milestone = findMilestone(milestoneId);
        Payment payment = milestone.markPaid(gatewayRef, clock);
        if (isAllMilestonesPaid()) {
            status = ContractStatus.COMPLETED;
            if (bid != null && bid.getGig() != null) {
                bid.getGig().markCompleted();
            }
        }
        return payment;
    }

    public Review createReview(UUID reviewerId, int rating, String comment, Clock clock) {
        ReviewerRole role;
        Profile reviewer;
        Profile reviewee;
        if (client != null && Objects.equals(reviewerId, client.getUserId())) {
            role = ReviewerRole.CLIENT;
            reviewer = client;
            reviewee = freelancer;
        } else if (freelancer != null && Objects.equals(reviewerId, freelancer.getUserId())) {
            role = ReviewerRole.FREELANCER;
            reviewer = freelancer;
            reviewee = client;
        } else {
            throw new AuthorizationException("You are not part of this contract.");
        }

        if (!status.allowsReviewBy(role)) {
            throw new BusinessRuleException("This contract cannot be reviewed yet.");
        }
        if (reviews.stream().anyMatch(r -> r.isBy(reviewerId))) {
            throw new BusinessRuleException("You have already reviewed this contract.");
        }

        Review review = new Review(null, this, role, reviewer, reviewee, rating, comment, LocalDateTime.now(clock));
        if (reviewee != null) {
            reviewee.addRating(rating);
        }
        reviews.add(review);
        return review;
    }

    public boolean isCompleted() {
        return status == ContractStatus.COMPLETED;
    }

    public void assignId(Long contractId) {
        if (this.contractId == null) {
            this.contractId = contractId;
        }
    }

    public Long getContractId() {
        return contractId;
    }

    public Bid getBid() {
        return bid;
    }

    public ClientProfile getClient() {
        return client;
    }

    public FreelancerProfile getFreelancer() {
        return freelancer;
    }

    public BigDecimal getAgreedAmount() {
        return agreedAmount;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public ContractStatus getStatus() {
        return status;
    }

    public List<Milestone> getMilestones() {
        return Collections.unmodifiableList(milestones);
    }

    public List<Review> getReviews() {
        return Collections.unmodifiableList(reviews);
    }

    private Milestone findMilestone(long milestoneId) {
        return milestones.stream()
                .filter(m -> Objects.equals(m.getMilestoneId(), milestoneId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Milestone not found."));
    }

    private BigDecimal allocatedAmount() {
        return milestones.stream()
                .map(Milestone::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<Milestone> milestonesByDueDate() {
        List<Milestone> ordered = new ArrayList<>(milestones);
        ordered.sort(Comparator.comparing(Milestone::getDueDate, Comparator.nullsLast(Comparator.naturalOrder())));
        return ordered;
    }

    private boolean isAllMilestonesPaid() {
        return !milestones.isEmpty() && milestones.stream().allMatch(m -> m.getStatus() == MilestoneStatus.PAID);
    }

    private void requireActiveForWork() {
        if (status != ContractStatus.ACTIVE) {
            throw new BusinessRuleException("Contract is not active.");
        }
    }
}
