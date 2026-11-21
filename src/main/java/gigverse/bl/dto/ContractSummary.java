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
        LocalDate deadline
) {

    @Override public String toString() {
        return "Contract #" + contractId + " | gig #" + gigId + " | " + agreedAmount + " | " + status;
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
                contract.getDeadline()
        );
    }
}
