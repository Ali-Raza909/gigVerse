package gigverse.bl.controller;

import gigverse.bl.domain.Contract;
import gigverse.bl.dto.ContractSummary;
import gigverse.bl.dto.MilestoneData;
import gigverse.bl.exception.AuthorizationException;
import gigverse.bl.exception.NotFoundException;
import gigverse.bl.repository.ContractRepository;
import gigverse.bl.repository.UnitOfWork;
import gigverse.bl.security.SessionContext;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.UUID;

public class ContractController extends BaseController {

    private final ContractRepository contracts;
    private final UnitOfWork uow;
    private final Clock clock;
    private final int milestoneMinDays;

    private Long currentContractId;
    private Long currentMilestoneId;

    public ContractController(SessionContext session,
                              ContractRepository contracts,
                              UnitOfWork uow,
                              Clock clock,
                              int milestoneMinDays) {
        super(session);
        this.contracts = contracts;
        this.uow = uow;
        this.clock = clock;
        this.milestoneMinDays = milestoneMinDays;
    }

    public ContractSummary confirmBidAcceptance(Long bidId) {
        UUID userId = requireCurrentUser();
        if (bidId == null) {
            throw new NotFoundException("Bid not found.");
        }
        Contract contract = contracts.findByBid(bidId)
                .orElseThrow(() -> new NotFoundException("Contract not found."));
        requireParticipant(contract, userId);
        this.currentContractId = contract.getContractId();
        return ContractSummary.from(contract);
    }

    public void confirmContract(Long contractId) {
        UUID userId = requireCurrentUser();
        Long id = contractId != null ? contractId : currentContractId;
        uow.transactional(() -> {
            Contract contract = requireContract(id);
            requireFreelancer(contract, userId);
            contract.activate();
            contracts.save(contract);
            this.currentContractId = contract.getContractId();
            return null;
        });
    }

    public BigDecimal addMilestone(Long contractId, MilestoneData data) {
        UUID userId = requireCurrentUser();
        Long id = contractId != null ? contractId : currentContractId;
        return uow.transactional(() -> {
            Contract contract = requireContract(id);
            requireClient(contract, userId);
            BigDecimal remaining = contract.addMilestone(data, milestoneMinDays);
            contracts.save(contract);
            this.currentContractId = contract.getContractId();
            return remaining;
        });
    }

    public void proposeMilestones(Long contractId) {
        UUID userId = requireCurrentUser();
        Long id = contractId != null ? contractId : currentContractId;
        uow.transactional(() -> {
            Contract contract = requireContract(id);
            requireClient(contract, userId);
            contract.proposeMilestones(milestoneMinDays);
            contracts.save(contract);
            this.currentContractId = contract.getContractId();
            return null;
        });
    }

    public java.util.List<ContractSummary> myContracts() {
        return contracts.findForUser(requireCurrentUser()).stream().map(ContractSummary::from).toList();
    }

    public java.util.List<gigverse.bl.dto.MilestoneView> milestones(Long contractId) {
        UUID userId = requireCurrentUser();
        Contract contract = requireContract(contractId);
        requireParticipant(contract, userId);
        return contract.getMilestones().stream().map(gigverse.bl.dto.MilestoneView::from).toList();
    }

    public ContractRepository.Parties parties(Long id) {
        return contracts.findParties(id, requireCurrentUser()).orElseThrow(() -> new NotFoundException("Contract not found."));
    }

    public void removeDraft(Long contractId, long milestoneId) {
        UUID userId = requireCurrentUser();
        uow.transactional(() -> {
            Contract contract = requireContract(contractId);
            requireClient(contract, userId);
            contract.removeDraft(milestoneId);
            contracts.save(contract);
        });
    }

    public void reviewProposedMilestones(Long contractId) {
        UUID userId = requireCurrentUser();
        Long id = contractId != null ? contractId : currentContractId;
        Contract contract = requireContract(id);
        requireParticipant(contract, userId);
        this.currentContractId = contract.getContractId();
    }

    public void agreeMilestones(Long contractId) {
        UUID userId = requireCurrentUser();
        Long id = contractId != null ? contractId : currentContractId;
        uow.transactional(() -> {
            Contract contract = requireContract(id);
            requireFreelancer(contract, userId);
            contract.agreeMilestones();
            contracts.save(contract);
            this.currentContractId = contract.getContractId();
            return null;
        });
    }

    public void openContract(Long contractId) {
        UUID userId = requireCurrentUser();
        Contract contract = requireContract(contractId);
        requireParticipant(contract, userId);
        this.currentContractId = contract.getContractId();
    }

    public void startSubmission(Long milestoneId) {
        UUID userId = requireCurrentUser();
        if (milestoneId == null) {
            throw new NotFoundException("Milestone not found.");
        }
        Contract contract = contracts.findByMilestone(milestoneId)
                .orElseThrow(() -> new NotFoundException("Milestone not found."));
        requireFreelancer(contract, userId);
        this.currentContractId = contract.getContractId();
        this.currentMilestoneId = milestoneId;
    }

    public void submitWork(Long milestoneId, String deliverable, String notes) {
        UUID userId = requireCurrentUser();
        Long id = milestoneId != null ? milestoneId : currentMilestoneId;
        if (id == null) {
            throw new NotFoundException("Milestone not found.");
        }
        uow.transactional(() -> {
            Contract contract = contracts.findByMilestone(id)
                    .orElseThrow(() -> new NotFoundException("Milestone not found."));
            requireFreelancer(contract, userId);
            contract.submitWork(id, deliverable, notes, clock);
            contracts.save(contract);
            this.currentContractId = contract.getContractId();
            this.currentMilestoneId = id;
            return null;
        });
    }

    private Contract requireContract(Long contractId) {
        if (contractId == null) {
            throw new NotFoundException("Contract not found.");
        }
        return contracts.findById(contractId)
                .orElseThrow(() -> new NotFoundException("Contract not found."));
    }

    private void requireParticipant(Contract contract, UUID userId) {
        if (!isClient(contract, userId) && !isFreelancer(contract, userId)) {
            throw new AuthorizationException("You are not part of this contract.");
        }
    }

    private void requireClient(Contract contract, UUID userId) {
        if (!isClient(contract, userId)) {
            throw new AuthorizationException("Only the client can perform this action.");
        }
    }

    private void requireFreelancer(Contract contract, UUID userId) {
        if (!isFreelancer(contract, userId)) {
            throw new AuthorizationException("Only the freelancer can perform this action.");
        }
    }

    private boolean isClient(Contract contract, UUID userId) {
        return contract.getClient() != null && contract.getClient().getUserId() != null
                && contract.getClient().getUserId().equals(userId);
    }

    private boolean isFreelancer(Contract contract, UUID userId) {
        return contract.getFreelancer() != null && contract.getFreelancer().getUserId() != null
                && contract.getFreelancer().getUserId().equals(userId);
    }
}
