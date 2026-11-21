package gigverse.bl.dto;

import gigverse.bl.domain.Milestone;
import gigverse.bl.domain.MilestoneStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record MilestoneView(long id, String title, String description, LocalDate due, BigDecimal amount, MilestoneStatus status) {
    public static MilestoneView from(Milestone m) {
        return new MilestoneView(m.getMilestoneId(), m.getTitle(), m.getDescription(), m.getDueDate(), m.getAmount(), m.getStatus());
    }

    @Override public String toString() {
        return "#" + id + "  " + title + " | due " + due + " | " + amount + " | " + status;
    }
}
