package gigverse.bl.domain.state;

import gigverse.bl.domain.MilestoneStatus;

public final class SubmittedState extends AbstractMilestoneState {

    @Override
    public MilestoneStatus status() {
        return MilestoneStatus.SUBMITTED;
    }

    @Override
    public MilestoneState requestRevision() {
        return new RevisionRequestedState();
    }

    @Override
    public MilestoneState markPaid() {
        return new PaidState();
    }
}
