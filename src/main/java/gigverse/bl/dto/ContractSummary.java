package gigverse.bl.dto;

import gigverse.bl.domain.Contract;
import gigverse.bl.domain.ContractStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ContractSummary(
        Long contractId,
        Long bidId,
        Long gigId,
        ContractStatus status,
        BigDecimal agreedAmount,
        LocalDate deadline,
        String title,
        java.util.UUID freelancerId,
        BigDecimal paidTotal
) {

    @Override public String toString() {
        return title + "  ·  Contract #" + contractId;
    }

    public static ContractSummary from(Contract contract) {
        Long bidId = contract.getBid() == null ? null : contract.getBid().getBidId();
        Long gigId = contract.getBid() == null || contract.getBid().getGig() == null
                ? null
                : contract.getBid().getGig().getGigId();
        return new ContractSummary(
                contract.getContractId(),
                bidId,
                gigId,
                contract.getStatus(),
                contract.getAgreedAmount(),
                contract.getDeadline(),
                gigId == null ? "Project" : contract.getBid().getGig().getTitle(),
                contract.getFreelancer().getUserId(),
                contract.getMilestones().stream().filter(m -> m.getStatus() == gigverse.bl.domain.MilestoneStatus.PAID)
                        .map(m -> m.getAmount()).reduce(BigDecimal.ZERO, BigDecimal::add)
        );
    }
}
