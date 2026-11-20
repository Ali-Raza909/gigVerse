package gigverse.bl.domain;

public enum ContractStatus {
    PENDING_AGREEMENT {
        @Override
        public boolean allowsReviewBy(ReviewerRole role) {
            return false;
        }
    },
    ACTIVE {
        @Override
        public boolean allowsReviewBy(ReviewerRole role) {
            return false;
        }
    },
    COMPLETED {
        @Override
        public boolean allowsReviewBy(ReviewerRole role) {
            return true;
        }
    },
    CANCELLED {
        @Override
        public boolean allowsReviewBy(ReviewerRole role) {
            return role == ReviewerRole.FREELANCER;
        }
    };

    public abstract boolean allowsReviewBy(ReviewerRole role);
}
