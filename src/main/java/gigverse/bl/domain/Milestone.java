package gigverse.bl.domain;

import gigverse.bl.domain.state.DraftState;
import gigverse.bl.domain.state.MilestoneState;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Milestone {

    private Long milestoneId;
    private final Contract contract;
    private final int seqNo;
    private String title;
    private String description;
    private LocalDate dueDate;
    private BigDecimal amount;
    private MilestoneState state;
    private final List<Submission> submissions = new ArrayList<>();
    private Payment payment;

    Milestone(Long milestoneId, Contract contract, int seqNo, String title, String description,
              LocalDate dueDate, BigDecimal amount) {
        this.milestoneId = milestoneId;
        this.contract = contract;
        this.seqNo = seqNo;
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.amount = amount;
        this.state = new DraftState();
    }

    Milestone(Long milestoneId, Contract contract, int seqNo, String title, String description,
              LocalDate dueDate, BigDecimal amount, MilestoneState state,
              List<Submission> submissions, Payment payment) {
        this.milestoneId = milestoneId;
        this.contract = contract;
        this.seqNo = seqNo;
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.amount = amount;
        this.state = state == null ? new DraftState() : state;
        if (submissions != null) {
            this.submissions.addAll(submissions);
        }
        this.payment = payment;
    }

    public static Milestone restore(Long milestoneId, Contract contract, int seqNo, String title, String description,
                                    LocalDate dueDate, BigDecimal amount, MilestoneStatus status,
                                    List<Submission> submissions, Payment payment) {
        MilestoneState restoredState = status == null ? MilestoneStatus.DRAFT.createState() : status.createState();
        return new Milestone(milestoneId, contract, seqNo, title, description, dueDate, amount, restoredState,
                submissions, payment);
    }

    public void propose() {
        state = state.propose();
    }

    public void counterPropose() {
        state = state.counterPropose();
    }

    public void agree() {
        state = state.agree();
    }

    public void submitWork(String deliverable, String notes, Clock clock) {
        if (deliverable == null || deliverable.isBlank() || deliverable.length() > 500
                || (notes != null && notes.length() > 1000)) {
            throw new gigverse.bl.exception.BusinessRuleException("Enter a deliverable (up to 500 characters) and notes of up to 1000 characters.");
        }
        MilestoneState next = state.submitWork();
        LocalDateTime now = LocalDateTime.now(clock);
        boolean late = dueDate != null && now.toLocalDate().isAfter(dueDate);
        submissions.add(new Submission(null, deliverable, notes, now, late));
        state = next;
    }

    public void requestRevision() {
        state = state.requestRevision();
    }

    public Payment markPaid(String gatewayRef, Clock clock) {
        MilestoneState next = state.markPaid();
        this.payment = new Payment(null, amount, LocalDateTime.now(clock), gatewayRef, "PAYOUT_PENDING");
        state = next;
        return payment;
    }

    public MilestoneStatus getStatus() {
        return state.status();
    }

    public void assignId(Long milestoneId) {
        if (this.milestoneId == null) {
            this.milestoneId = milestoneId;
        }
    }

    public Long getMilestoneId() {
        return milestoneId;
    }

    public Contract getContract() {
        return contract;
    }

    public int getSeqNo() {
        return seqNo;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public List<Submission> getSubmissions() {
        return Collections.unmodifiableList(submissions);
    }

    public Payment getPayment() {
        return payment;
    }

    void updateDetails(String title, String description, LocalDate dueDate, BigDecimal amount) {
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.amount = amount;
    }
}
