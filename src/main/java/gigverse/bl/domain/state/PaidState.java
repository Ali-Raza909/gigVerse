package gigverse.bl.domain.state;

import gigverse.bl.domain.MilestoneStatus;

public final class PaidState extends AbstractMilestoneState {

    @Override
    public MilestoneStatus status() {
        return MilestoneStatus.PAID;
    }
}
