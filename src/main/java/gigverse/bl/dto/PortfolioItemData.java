package gigverse.bl.dto;

import java.time.LocalDate;
import java.util.Set;

public record PortfolioItemData(
        Long itemId,
        String title,
        String description,
        String category,
        String linkOrFile,
        LocalDate completionDate,
        Set<Long> skillIds
) {
}
