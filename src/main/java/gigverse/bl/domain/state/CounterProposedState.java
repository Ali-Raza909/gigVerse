package gigverse.bl.domain.state;

import gigverse.bl.domain.MilestoneStatus;

public final class CounterProposedState extends AbstractMilestoneState {

    @Override
    public MilestoneStatus status() {
        return MilestoneStatus.COUNTER_PROPOSED;
    }

    @Override
    public MilestoneState propose() {
        return new ProposedState();
    }

    @Override
    public MilestoneState agree() {
        return new AgreedState();
    }
}
