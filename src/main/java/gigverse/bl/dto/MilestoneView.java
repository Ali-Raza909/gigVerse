package gigverse.bl.dto;

import gigverse.bl.domain.Milestone;
import gigverse.bl.domain.MilestoneStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record MilestoneView(long id, String title, String description, LocalDate due, BigDecimal amount, MilestoneStatus status, String deliverable, String notes, String paymentStatus) {
    public static MilestoneView from(Milestone m) {
        var latest = m.getSubmissions().isEmpty() ? null : m.getSubmissions().getLast();
        return new MilestoneView(m.getMilestoneId(), m.getTitle(), m.getDescription(), m.getDueDate(), m.getAmount(), m.getStatus(),
                latest == null ? null : latest.getDeliverable(), latest == null ? null : latest.getNotes(),
                m.getPayment() == null ? null : m.getPayment().getStatus());
    }

    @Override public String toString() {
        return "#" + id + "  " + title + " | due " + due + " | " + amount + " | " + status;
    }
}
