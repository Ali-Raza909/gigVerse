package gigverse.bl.dto;

import java.math.BigDecimal;

public record PaymentSummary(Long milestoneId, String milestoneTitle, BigDecimal amount,
                             String deliverable, String notes, String status) {}
