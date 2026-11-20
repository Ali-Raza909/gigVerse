package gigverse.bl.domain.state;

import gigverse.bl.domain.MilestoneStatus;

public interface MilestoneState {

    MilestoneStatus status();

    MilestoneState propose();

    MilestoneState counterPropose();

    MilestoneState agree();

    MilestoneState submitWork();

    MilestoneState requestRevision();

    MilestoneState markPaid();
}
