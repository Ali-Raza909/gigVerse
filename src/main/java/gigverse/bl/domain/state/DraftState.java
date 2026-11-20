package gigverse.bl.domain.state;

import gigverse.bl.domain.MilestoneStatus;

public final class DraftState extends AbstractMilestoneState {

    @Override
    public MilestoneStatus status() {
        return MilestoneStatus.DRAFT;
    }

    @Override
    public MilestoneState propose() {
        return new ProposedState();
    }
}
