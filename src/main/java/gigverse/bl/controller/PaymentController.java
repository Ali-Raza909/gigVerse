package gigverse.bl.controller;

import gigverse.bl.domain.Contract;
import gigverse.bl.domain.Milestone;
import gigverse.bl.dto.PaymentSummary;
import gigverse.bl.exception.AuthorizationException;
import gigverse.bl.exception.BusinessRuleException;
import gigverse.bl.exception.NotFoundException;
import gigverse.bl.repository.ContractRepository;
import gigverse.bl.repository.CheckoutRepository;
import gigverse.bl.repository.CheckoutRepository.Checkout;
import gigverse.bl.domain.MilestoneStatus;
import gigverse.bl.domain.ContractStatus;
import gigverse.bl.repository.UnitOfWork;
import gigverse.bl.security.SessionContext;
import gigverse.bl.spi.PaymentGateway;

import java.time.Clock;
import java.util.UUID;

public class PaymentController extends BaseController {

    private final ContractRepository contracts;
    private final PaymentGateway gateway;
    private final CheckoutRepository checkouts;
    private final Clock clock;
    private final UnitOfWork uow;

    public PaymentController(SessionContext session,
                             ContractRepository contracts,
                             PaymentGateway gateway,
                             Clock clock,
                             UnitOfWork uow, CheckoutRepository checkouts) {
        super(session);
        this.contracts = contracts;
        this.gateway = gateway;
        this.clock = clock;
        this.uow = uow;
        this.checkouts = checkouts;
    }

    public PaymentSummary openSubmittedMilestone(Long milestoneId) {
        UUID userId = requireCurrentUser();
        Contract contract = findContractByMilestone(milestoneId);
        requireClient(contract, userId);
        Milestone milestone = findMilestone(contract, milestoneId);
        if (milestone.getSubmissions().isEmpty()) throw new BusinessRuleException("No work has been submitted.");
        var latest = milestone.getSubmissions().getLast();
        String status = milestone.getPayment() == null ? milestone.getStatus().name() : milestone.getPayment().getStatus();
        return new PaymentSummary(milestoneId, milestone.getTitle(), milestone.getAmount(), latest.getDeliverable(), latest.getNotes(), status);
    }

    public boolean isMock() { return "mock".equals(gateway.provider()); }

    public void requestRevision(Long milestoneId) {
        UUID user = requireCurrentUser();
        uow.transactional(() -> {
            Contract contract = findContractByMilestone(milestoneId);
            requireClient(contract, user);
            if (checkouts.find(milestoneId).filter(attempt -> !"mock".equals(attempt.provider())).isPresent()) {
                throw new BusinessRuleException("Checkout has started. Verify payment before changing this milestone.");
            }
            contract.requestRevision(milestoneId);
            contracts.save(contract);
        });
    }

    public String startCheckout(Long id) {
        UUID user = requireCurrentUser();
        Checkout attempt = uow.transactional(() -> {
            Contract contract = findContractByMilestone(id);
            requireClient(contract, user);
            Milestone milestone = payable(contract, id);
            return checkouts.find(id).map(a -> validate(a, milestone)).orElseGet(() -> {
                String tracker = gateway.createTracker(id, milestone.getAmount());
                Checkout created = new Checkout(id, gateway.provider(), milestone.getAmount(), tracker);
                checkouts.insert(created);
                return created;
            });
        });
        // A payable link is only exposed after its binding has committed.
        return gateway.checkoutInfo(attempt.tracker(), attempt.amount());
    }

    public void approveAndPay(Long id, boolean simulateDecline) {
        UUID user = requireCurrentUser();
        uow.transactional(() -> {
            Contract contract = findContractByMilestone(id);
            requireClient(contract, user);
            Milestone m = findMilestone(contract, id);
            if (m.getPayment() != null) return;
            payable(contract, id);
            Checkout attempt = validate(checkouts.find(id).orElseThrow(() ->
                    new BusinessRuleException("Start checkout before approving payment.")), m);
            gateway.confirmPayment(attempt.tracker(), attempt.amount(), simulateDecline);
            contract.approveMilestone(id, attempt.tracker(), clock);
            contracts.save(contract);
        });

        // A failure here leaves a durable pending payout. Retry only the payout, using the same reference.
        uow.transactional(() -> {
            Contract contract = findContractByMilestone(id);
            requireClient(contract, user);
            Milestone m = findMilestone(contract, id);
            if (!"PAYOUT_PENDING".equals(m.getPayment().getStatus())) return;
            Checkout attempt = validate(checkouts.find(id).orElseThrow(), m);
            gateway.requestPayout(attempt.tracker(), contract.getFreelancer().getPayoutAccount(), attempt.amount());
            checkouts.completePayout(id);
        });
    }

    private Checkout validate(Checkout attempt, Milestone m) {
        if (attempt.milestoneId() != m.getMilestoneId() || !gateway.provider().equals(attempt.provider())
                || attempt.amount().compareTo(m.getAmount()) != 0) {
            throw new BusinessRuleException("Checkout does not match this milestone, amount, or provider.");
        }
        return attempt;
    }

    private Milestone payable(Contract contract, long id) {
        Milestone m = findMilestone(contract, id);
        if (contract.getStatus() != ContractStatus.ACTIVE || m.getStatus() != MilestoneStatus.SUBMITTED) {
            throw new BusinessRuleException("Only submitted work on an active contract can be paid.");
        }
        if (contract.getFreelancer() == null || contract.getFreelancer().getPayoutAccount() == null) {
            throw new BusinessRuleException("Freelancer payout account is missing.");
        }
        return m;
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
