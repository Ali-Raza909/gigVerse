package gigverse.bl.domain;

import gigverse.bl.domain.state.AgreedState;
import gigverse.bl.domain.state.CounterProposedState;
import gigverse.bl.domain.state.DraftState;
import gigverse.bl.domain.state.MilestoneState;
import gigverse.bl.domain.state.PaidState;
import gigverse.bl.domain.state.ProposedState;
import gigverse.bl.domain.state.RevisionRequestedState;
import gigverse.bl.domain.state.SubmittedState;

public enum MilestoneStatus {
    DRAFT {
        @Override
        public MilestoneState createState() {
            return new DraftState();
        }
    },
    PROPOSED {
        @Override
        public MilestoneState createState() {
            return new ProposedState();
        }
    },
    COUNTER_PROPOSED {
        @Override
        public MilestoneState createState() {
            return new CounterProposedState();
        }
    },
    AGREED {
        @Override
        public MilestoneState createState() {
            return new AgreedState();
        }
    },
    SUBMITTED {
        @Override
        public MilestoneState createState() {
            return new SubmittedState();
        }
    },
    REVISION_REQUESTED {
        @Override
        public MilestoneState createState() {
            return new RevisionRequestedState();
        }
    },
    PAID {
        @Override
        public MilestoneState createState() {
            return new PaidState();
        }
    };

    public abstract MilestoneState createState();
}
