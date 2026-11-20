package gigverse.bl.domain.state;

import gigverse.bl.domain.MilestoneStatus;

public final class ProposedState extends AbstractMilestoneState {

    @Override
    public MilestoneStatus status() {
        return MilestoneStatus.PROPOSED;
    }

    @Override
    public MilestoneState agree() {
        return new AgreedState();
    }

    @Override
    public MilestoneState counterPropose() {
        return new CounterProposedState();
    }
}
