package gigverse.bl.controller;

import gigverse.bl.domain.Contract;
import gigverse.bl.domain.Milestone;
import gigverse.bl.domain.PayoutAccount;
import gigverse.bl.dto.PaymentSummary;
import gigverse.bl.exception.AuthorizationException;
import gigverse.bl.exception.BusinessRuleException;
import gigverse.bl.exception.NotFoundException;
import gigverse.bl.repository.ContractRepository;
import gigverse.bl.repository.UnitOfWork;
import gigverse.bl.security.SessionContext;
import gigverse.bl.spi.PaymentGateway;

import java.time.Clock;
import java.util.UUID;

public class PaymentController extends BaseController {

    private final ContractRepository contracts;
    private final PaymentGateway gateway;
    private final Clock clock;
    private final UnitOfWork uow;

    public PaymentController(SessionContext session,
                             ContractRepository contracts,
                             PaymentGateway gateway,
                             Clock clock,
                             UnitOfWork uow) {
        super(session);
        this.contracts = contracts;
        this.gateway = gateway;
        this.clock = clock;
        this.uow = uow;
    }

    public PaymentSummary openSubmittedMilestone(Long milestoneId) {
        UUID userId = requireCurrentUser();
        Contract contract = findContractByMilestone(milestoneId);
        requireClient(contract, userId);
        Milestone milestone = findMilestone(contract, milestoneId);
        String feeAndCheckoutInfo = gateway.getFeeAndCheckoutUrl(milestone.getAmount());
        return new PaymentSummary(milestone.getMilestoneId(), milestone.getTitle(), milestone.getAmount(), feeAndCheckoutInfo);
    }

    public void approveAndPay(Long milestoneId, String idempotencyKey) {
        UUID userId = requireCurrentUser();
        uow.transactional(() -> {
            Contract contract = findContractByMilestone(milestoneId);
            requireClient(contract, userId);
            Milestone milestone = findMilestone(contract, milestoneId);
            PayoutAccount payoutAccount = contract.getFreelancer() == null
                    ? null : contract.getFreelancer().getPayoutAccount();
            if (payoutAccount == null) {
                throw new BusinessRuleException("Freelancer payout account is not available.");
            }

            String key = (idempotencyKey == null || idempotencyKey.isBlank())
                    ? "milestone-" + milestoneId
                    : idempotencyKey.trim();
            String gatewayRef = gateway.createCharge(milestoneId, milestone.getAmount(), key);
            contract.approveMilestone(milestoneId, gatewayRef, clock);

            gateway.requestPayout(payoutAccount, milestone.getAmount());

            contracts.save(contract);
            return null;
        });
    }

    private Contract findContractByMilestone(Long milestoneId) {
        if (milestoneId == null) {
            throw new NotFoundException("Milestone not found.");
        }
        return contracts.findByMilestone(milestoneId)
                .orElseThrow(() -> new NotFoundException("Milestone not found."));
    }

    private Milestone findMilestone(Contract contract, Long milestoneId) {
        return contract.getMilestones().stream()
                .filter(m -> milestoneId.equals(m.getMilestoneId()))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Milestone not found."));
    }

    private void requireClient(Contract contract, UUID userId) {
        if (contract.getClient() == null || contract.getClient().getUserId() == null
                || !contract.getClient().getUserId().equals(userId)) {
            throw new AuthorizationException("Only the client can perform this action.");
        }
    }
}
