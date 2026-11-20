package gigverse.bl.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MilestoneData(
        String title,
        String description,
        LocalDate dueDate,
        BigDecimal amount
) {
}
