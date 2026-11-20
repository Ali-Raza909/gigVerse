package gigverse.bl.dto;

import gigverse.bl.domain.BidStatus;

import java.math.BigDecimal;

public record BidView(
        Long bidId,
        BigDecimal amount,
        int deliveryDays,
        double freelancerRating,
        String freelancerName,
        BidStatus status
) {
}
