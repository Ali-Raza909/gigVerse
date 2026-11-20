package gigverse.bl.domain;

import java.time.LocalDateTime;
import java.util.UUID;

public class Review {

    private Long reviewId;
    private final Contract contract;
    private final ReviewerRole reviewerRole;
    private final Profile reviewer;
    private final Profile reviewee;
    private final int rating;
    private final String comment;
    private final LocalDateTime createdAt;

    Review(Long reviewId, Contract contract, ReviewerRole reviewerRole, Profile reviewer, Profile reviewee,
           int rating, String comment, LocalDateTime createdAt) {
        this.reviewId = reviewId;
        this.contract = contract;
        this.reviewerRole = reviewerRole;
        this.reviewer = reviewer;
        this.reviewee = reviewee;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public static Review restore(Long reviewId, Contract contract, ReviewerRole reviewerRole, Profile reviewer,
                                 Profile reviewee, int rating, String comment, LocalDateTime createdAt) {
        return new Review(reviewId, contract, reviewerRole, reviewer, reviewee, rating, comment, createdAt);
    }

    public void assignId(Long reviewId) {
        if (this.reviewId == null) {
            this.reviewId = reviewId;
        }
    }

    public boolean isBy(UUID userId) {
        return reviewer != null && reviewer.getUserId() != null && reviewer.getUserId().equals(userId);
    }

    public Long getReviewId() {
        return reviewId;
    }

    public Contract getContract() {
        return contract;
    }

    public ReviewerRole getReviewerRole() {
        return reviewerRole;
    }

    public Profile getReviewer() {
        return reviewer;
    }

    public Profile getReviewee() {
        return reviewee;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
