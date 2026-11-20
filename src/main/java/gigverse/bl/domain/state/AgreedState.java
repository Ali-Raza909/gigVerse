package gigverse.bl.domain.state;

import gigverse.bl.domain.MilestoneStatus;

public final class AgreedState extends AbstractMilestoneState {

    @Override
    public MilestoneStatus status() {
        return MilestoneStatus.AGREED;
    }

    @Override
    public MilestoneState submitWork() {
        return new SubmittedState();
    }
}
