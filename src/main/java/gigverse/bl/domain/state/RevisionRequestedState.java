package gigverse.bl.domain.state;

import gigverse.bl.domain.MilestoneStatus;

public final class RevisionRequestedState extends AbstractMilestoneState {

    @Override
    public MilestoneStatus status() {
        return MilestoneStatus.REVISION_REQUESTED;
    }

    @Override
    public MilestoneState submitWork() {
        return new SubmittedState();
    }
}
