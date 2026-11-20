package gigverse.bl.domain.state;

import gigverse.bl.exception.IllegalStateTransitionException;

public abstract class AbstractMilestoneState implements MilestoneState {

    private MilestoneState illegal(String action) {
        throw new IllegalStateTransitionException("Cannot " + action + " a milestone that is " + status() + ".");
    }

    @Override
    public MilestoneState propose() {
        return illegal("propose");
    }

    @Override
    public MilestoneState counterPropose() {
        return illegal("counter-propose");
    }

    @Override
    public MilestoneState agree() {
        return illegal("agree to");
    }

    @Override
    public MilestoneState submitWork() {
        return illegal("submit work for");
    }

    @Override
    public MilestoneState requestRevision() {
        return illegal("request changes on");
    }

    @Override
    public MilestoneState markPaid() {
        return illegal("pay");
    }
}
