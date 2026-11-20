package gigverse.bl.domain;

import gigverse.bl.exception.AuthorizationException;
import gigverse.bl.exception.BusinessRuleException;
import gigverse.bl.exception.NotFoundException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class Gig {

    private Long gigId;
    private final ClientProfile client;
    private final String universityId;
    private String title;
    private String description;
    private String category;
    private BigDecimal budgetMin;
    private BigDecimal budgetMax;
    private LocalDate deadline;
    private final LocalDateTime postedDate;
    private final LocalDateTime expiryDate;
    private GigStatus status;
    private final Set<Skill> requiredSkills = new LinkedHashSet<>();
    private final List<Bid> bids = new ArrayList<>();

    Gig(Long gigId, ClientProfile client, String universityId, String title, String description, String category,
        BigDecimal budgetMin, BigDecimal budgetMax, LocalDate deadline, LocalDateTime postedDate,
        LocalDateTime expiryDate, GigStatus status, Set<Skill> requiredSkills) {
        this.gigId = gigId;
        this.client = client;
        this.universityId = universityId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.budgetMin = budgetMin;
        this.budgetMax = budgetMax;
        this.deadline = deadline;
        this.postedDate = postedDate;
        this.expiryDate = expiryDate;
        this.status = status == null ? GigStatus.OPEN : status;
        if (requiredSkills != null) {
            this.requiredSkills.addAll(requiredSkills);
        }
    }

    public static Gig restore(Long gigId, ClientProfile client, String universityId, String title, String description,
                              String category, BigDecimal budgetMin, BigDecimal budgetMax, LocalDate deadline,
                              LocalDateTime postedDate, LocalDateTime expiryDate, GigStatus status,
                              Set<Skill> requiredSkills, List<Bid> bids) {
        Gig gig = new Gig(gigId, client, universityId, title, description, category, budgetMin, budgetMax, deadline,
                postedDate, expiryDate, status, requiredSkills);
        if (bids != null) {
            gig.bids.addAll(bids);
        }
        return gig;
    }

    public Bid placeBid(FreelancerProfile freelancer, BigDecimal amount, int deliveryDays, String proposalMessage,
                        Clock clock) {
        requireOpen(clock);
        if (client != null && Objects.equals(client.getUserId(), freelancer.getUserId())) {
            throw new BusinessRuleException("You cannot bid on your own gig.");
        }
        boolean alreadyBid = bids.stream().anyMatch(b -> b.isBy(freelancer));
        if (alreadyBid) {
            throw new BusinessRuleException("You have already placed a bid on this gig.");
        }
        Bid bid = new Bid(null, this, freelancer, amount, deliveryDays, proposalMessage, BidStatus.PENDING,
                LocalDateTime.now(clock));
        bids.add(bid);
        return bid;
    }

    public Bid acceptBid(long bidId) {
        if (status != GigStatus.OPEN) {
            throw new BusinessRuleException("This gig is not open.");
        }
        Bid chosen = bids.stream()
                .filter(b -> Objects.equals(b.getBidId(), bidId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Bid not found."));
        chosen.accept();
        for (Bid bid : bids) {
            if (bid != chosen && bid.isPending()) {
                bid.reject();
            }
        }
        status = GigStatus.IN_PROGRESS;
        return chosen;
    }

    public boolean isOpen() {
        return status == GigStatus.OPEN;
    }

    public boolean isExpired(Clock clock) {
        return status == GigStatus.OPEN && expiryDate != null && !LocalDateTime.now(clock).isBefore(expiryDate);
    }

    public void expire() {
        if (status == GigStatus.OPEN) {
            status = GigStatus.EXPIRED;
            for (Bid bid : bids) {
                if (bid.isPending()) {
                    bid.expire();
                }
            }
        }
    }

    public boolean matches(Set<Skill> mySkills) {
        if (mySkills == null || mySkills.isEmpty() || requiredSkills.isEmpty()) {
            return false;
        }
        for (Skill required : requiredSkills) {
            if (mySkills.contains(required)) {
                return true;
            }
        }
        return false;
    }

    public void requireOwnedBy(UUID userId) {
        if (client == null || client.getUserId() == null || !client.getUserId().equals(userId)) {
            throw new AuthorizationException("You are not allowed to manage this gig.");
        }
    }

    public void requireOpen(Clock clock) {
        if (isExpired(clock)) {
            expire();
            throw new BusinessRuleException("This gig has expired.");
        }
        if (status != GigStatus.OPEN) {
            throw new BusinessRuleException("This gig is not open.");
        }
    }

    public void assignId(Long gigId) {
        if (this.gigId == null) {
            this.gigId = gigId;
        }
    }

    public Long getGigId() {
        return gigId;
    }

    public ClientProfile getClient() {
        return client;
    }

    public String getUniversityId() {
        return universityId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getBudgetMin() {
        return budgetMin;
    }

    public BigDecimal getBudgetMax() {
        return budgetMax;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public LocalDateTime getPostedDate() {
        return postedDate;
    }

    public LocalDateTime getExpiryDate() {
        return expiryDate;
    }

    public GigStatus getStatus() {
        return status;
    }

    public Set<Skill> getRequiredSkills() {
        return Collections.unmodifiableSet(requiredSkills);
    }

    public List<Bid> getBids() {
        return Collections.unmodifiableList(bids);
    }

    void markCompleted() {
        if (status == GigStatus.IN_PROGRESS) {
            status = GigStatus.COMPLETED;
        }
    }

    void markCancelled() {
        if (status == GigStatus.OPEN || status == GigStatus.IN_PROGRESS) {
            status = GigStatus.CANCELLED;
        }
    }

    void reopen() {
        if (status == GigStatus.IN_PROGRESS) {
            status = GigStatus.OPEN;
        }
    }
}