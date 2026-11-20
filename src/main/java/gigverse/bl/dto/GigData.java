package gigverse.bl.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public record GigData(
        String title,
        String description,
        String category,
        BigDecimal budgetMin,
        BigDecimal budgetMax,
        LocalDate deadline,
        Set<Long> requiredSkillIds
) {
}
