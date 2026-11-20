package gigverse.bl.dto;

import java.math.BigDecimal;

public record BidData(
        BigDecimal amount,
        int deliveryDays,
        String proposalMessage,
        boolean confirmedAboveBudget
) {
}
