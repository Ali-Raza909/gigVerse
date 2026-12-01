package gigverse.bl.dto;

import gigverse.bl.domain.GigStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public record GigDetails(
        Long gigId,
        String title,
        String description,
        String category,
        BigDecimal budgetMin,
        BigDecimal budgetMax,
        LocalDate deadline,
        GigStatus status,
        String clientName,
        double clientAverageRating,
        int clientCancellationCount,
        Set<String> requiredSkills,
        int bidCount,
        long pendingBids
) {
}
