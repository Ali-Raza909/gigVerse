package gigverse.bl.domain;

import gigverse.bl.exception.BusinessRuleException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

public class Bid {

    private Long bidId;
    private final Gig gig;
    private final FreelancerProfile freelancer;
    private final BigDecimal amount;
    private final int deliveryDays;
    private final String proposalMessage;
    private BidStatus status;
    private final LocalDateTime placedDate;

    Bid(Long bidId, Gig gig, FreelancerProfile freelancer, BigDecimal amount, int deliveryDays,
        String proposalMessage, BidStatus status, LocalDateTime placedDate) {
        this.bidId = bidId;
        this.gig = gig;
        this.freelancer = freelancer;
        this.amount = amount;
        this.deliveryDays = deliveryDays;
        this.proposalMessage = proposalMessage;
        this.status = status == null ? BidStatus.PENDING : status;
        this.placedDate = placedDate;
    }

    public static Bid restore(Long bidId, Gig gig, FreelancerProfile freelancer, BigDecimal amount, int deliveryDays,
                              String proposalMessage, BidStatus status, LocalDateTime placedDate) {
        return new Bid(bidId, gig, freelancer, amount, deliveryDays, proposalMessage, status, placedDate);
    }

    public void accept() {
        if (status != BidStatus.PENDING) {
            throw new BusinessRuleException("Only a pending bid can be accepted.");
        }
        status = BidStatus.ACCEPTED;
    }

    public void reject() {
        if (status != BidStatus.PENDING) {
            throw new BusinessRuleException("Only a pending bid can be rejected.");
        }
        status = BidStatus.REJECTED;
    }

    public void expire() {
        if (status == BidStatus.PENDING) {
            status = BidStatus.EXPIRED;
        }
    }

    public Contract createContract(Clock clock) {
        if (status != BidStatus.ACCEPTED) {
            throw new BusinessRuleException("Only an accepted bid can create a contract.");
        }
        if (gig == null) {
            throw new BusinessRuleException("Bid is not associated with a gig.");
        }
        return new Contract(null, this, gig.getClient(), freelancer, amount,
                gig.getDeadline(), LocalDateTime.now(clock), ContractStatus.PENDING_AGREEMENT);
    }

    public boolean isPending() {
        return status == BidStatus.PENDING;
    }

    public boolean isBy(FreelancerProfile profile) {
        return freelancer != null && profile != null
                && Objects.equals(freelancer.getUserId(), profile.getUserId());
    }

    public void assignId(Long bidId) {
        if (this.bidId == null) {
            this.bidId = bidId;
        }
    }

    public Long getBidId() {
        return bidId;
    }

    public Gig getGig() {
        return gig;
    }

    public FreelancerProfile getFreelancer() {
        return freelancer;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public int getDeliveryDays() {
        return deliveryDays;
    }

    public String getProposalMessage() {
        return proposalMessage;
    }

    public BidStatus getStatus() {
        return status;
    }

    public LocalDateTime getPlacedDate() {
        return placedDate;
    }
}
