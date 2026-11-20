package gigverse.bl.domain;

public enum GigSortOrder {
    NEWEST {
        @Override
        public String orderByClause() {
            return "g.posted_date DESC";
        }
    },
    BUDGET {
        @Override
        public String orderByClause() {
            return "g.budget_max DESC, g.posted_date DESC";
        }
    },
    DEADLINE {
        @Override
        public String orderByClause() {
            return "g.deadline ASC, g.posted_date DESC";
        }
    },
    MATCH_COUNT {
        @Override
        public String orderByClause() {
            return "match_count DESC, g.posted_date DESC";
        }
    };

    public abstract String orderByClause();
}
