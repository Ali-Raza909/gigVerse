package gigverse.db;

import gigverse.bl.domain.Bid;
import gigverse.bl.domain.BidStatus;
import gigverse.bl.domain.ClientProfile;
import gigverse.bl.domain.FreelancerProfile;
import gigverse.bl.domain.Gig;
import gigverse.bl.domain.GigSortOrder;
import gigverse.bl.domain.GigStatus;
import gigverse.bl.domain.PayoutAccount;
import gigverse.bl.domain.PortfolioItem;
import gigverse.bl.domain.Skill;
import gigverse.bl.repository.GigRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class OracleGigRepository implements GigRepository {

    private final Database db;

    public OracleGigRepository(Database db) {
        this.db = db;
    }

    @Override
    public Optional<Gig> findById(Long gigId) {
        return db.withConnection(c -> {
            if (db.inTransaction()) {
                try (PreparedStatement lock = c.prepareStatement("SELECT gig_id FROM gigs WHERE gig_id = ? FOR UPDATE")) {
                    lock.setLong(1, gigId);
                    try (ResultSet rows = lock.executeQuery()) { rows.next(); }
                }
            }
            Gig gig = loadGig(c, gigId);
            return Optional.ofNullable(gig);
        });
    }

    @Override
    public List<Gig> findOpenMatching(String universityId, UUID excludeClient, Set<Skill> skills) {
        if (skills == null || skills.isEmpty()) {
            return List.of();
        }
        String placeholders = placeholders(skills.size());
        String sql = "SELECT g.gig_id, COUNT(*) AS match_count "
                + "FROM gigs g JOIN gig_skills gs ON gs.gig_id = g.gig_id "
                + "WHERE g.status = 'OPEN' AND g.expiry_date > SYSTIMESTAMP "
                + "AND g.university_id = ? AND g.client_id <> ? "
                + "AND gs.skill_id IN (" + placeholders + ") "
                + "GROUP BY g.gig_id, g.posted_date "
                + "ORDER BY match_count DESC, g.posted_date DESC";
        return db.withConnection(c -> {
            List<Long> ids = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                int i = 1;
                ps.setString(i++, universityId);
                ps.setString(i++, excludeClient == null ? "" : excludeClient.toString());
                for (Skill skill : skills) {
                    ps.setLong(i++, skill.getSkillId());
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ids.add(rs.getLong("gig_id"));
                    }
                }
            }
            List<Gig> gigs = new ArrayList<>();
            for (Long id : ids) {
                Gig gig = loadGig(c, id);
                if (gig != null) {
                    gigs.add(gig);
                }
            }
            return gigs;
        });
    }

    @Override
    public List<Gig> search(String universityId,
                            UUID excludeClient,
                            Set<Skill> skills,
                            String keyword,
                            String category,
                            BigDecimal budgetMin,
                            BigDecimal budgetMax,
                            GigSortOrder sortOrder) {
        if (skills == null || skills.isEmpty()) return List.of();
        StringBuilder sql = new StringBuilder();
        List<Object> params = new ArrayList<>();

        sql.append("SELECT g.gig_id, COUNT(DISTINCT gs.skill_id) AS match_count ")
               .append("FROM gigs g JOIN gig_skills gs ON gs.gig_id = g.gig_id ")
               .append("WHERE g.status = 'OPEN' AND g.expiry_date > SYSTIMESTAMP ")
               .append("AND g.university_id = ? AND g.client_id <> ? ")
               .append("AND gs.skill_id IN (").append(placeholders(skills.size())).append(") ");
        params.add(universityId);
        params.add(excludeClient == null ? "" : excludeClient.toString());
        for (Skill skill : skills) {
            params.add(skill.getSkillId());
        }

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append("AND (LOWER(g.title) LIKE ? OR LOWER(g.description) LIKE ?) ");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
        }
        if (category != null && !category.trim().isEmpty()) {
            sql.append("AND g.category = ? ");
            params.add(category.trim());
        }
        if (budgetMin != null) {
            sql.append("AND g.budget_max >= ? ");
            params.add(budgetMin);
        }
        if (budgetMax != null) {
            sql.append("AND g.budget_min <= ? ");
            params.add(budgetMax);
        }

        sql.append("GROUP BY g.gig_id, g.posted_date, g.budget_max, g.deadline ");
        GigSortOrder order = sortOrder == null ? GigSortOrder.NEWEST : sortOrder;
        sql.append("ORDER BY ").append(order.orderByClause());
        return db.withConnection(c -> {
            List<Long> ids = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
                bindParams(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ids.add(rs.getLong("gig_id"));
                    }
                }
            }
            List<Gig> gigs = new ArrayList<>();
            for (Long id : ids) {
                Gig gig = loadGig(c, id);
                if (gig != null) {
                    gigs.add(gig);
                }
            }
            // order clause handled in SQL for listed fields; preserve DB order
            return gigs;
        });
    }

    @Override
    public List<Gig> findOpenExpired(Clock clock) {
        String sql = "SELECT gig_id FROM gigs WHERE status = 'OPEN' AND expiry_date <= ?";
        LocalDateTime now = LocalDateTime.now(clock);
        return db.withConnection(c -> {
            List<Long> ids = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(now));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ids.add(rs.getLong("gig_id"));
                    }
                }
            }
            List<Gig> gigs = new ArrayList<>();
            for (Long id : ids) {
                Gig gig = loadGig(c, id);
                if (gig != null) {
                    gigs.add(gig);
                }
            }
            return gigs;
        });
    }

    @Override
    public void save(Gig gig) {
        db.transactional(() -> db.withConnection(c -> {
            if (gig.getGigId() == null) {
                insertGig(c, gig);
            } else {
                updateGig(c, gig);
            }
            saveGigSkills(c, gig);
            saveBids(c, gig);
            return null;
        }));
    }

    @Override
    public List<Gig> findForClient(UUID userId) {
        return findUserGigs("SELECT gig_id FROM gigs WHERE client_id = ? ORDER BY gig_id DESC", userId);
    }

    @Override
    public List<Gig> findForBidder(UUID userId) {
        return findUserGigs("SELECT gig_id FROM bids WHERE freelancer_id = ? ORDER BY bid_id DESC", userId);
    }

    private List<Gig> findUserGigs(String query, UUID userId) {
        return db.withConnection(c -> {
            List<Gig> result = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(query)) {
                ps.setString(1, userId.toString());
                try (ResultSet rows = ps.executeQuery()) {
                    while (rows.next()) result.add(loadGig(c, rows.getLong(1)));
                }
            }
            return result;
        });
    }

    private Gig loadGig(Connection c, Long gigId) throws SQLException {
        String sql = "SELECT g.gig_id, g.client_id, g.university_id, g.title, g.description, g.category, "
                + "g.budget_min, g.budget_max, g.deadline, g.posted_date, g.expiry_date, g.status, "
                + "cp.average_rating AS c_avg, cp.rating_count AS c_cnt, cp.cancellation_count "
                + "FROM gigs g JOIN client_profiles cp ON cp.user_id = g.client_id WHERE g.gig_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, gigId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String clientId = rs.getString("client_id");
                ClientProfile client = ClientProfile.restore(
                        UUID.fromString(clientId),
                        rs.getString("university_id"),
                        rs.getDouble("c_avg"),
                        rs.getInt("c_cnt"),
                        rs.getInt("cancellation_count")
                );
                Set<Skill> skills = loadGigSkills(c, gigId);
                Gig gig = Gig.restore(
                        gigId,
                        client,
                        rs.getString("university_id"),
                        rs.getString("title"),
                        rs.getString("description"),
                        rs.getString("category"),
                        rs.getBigDecimal("budget_min"),
                        rs.getBigDecimal("budget_max"),
                        rs.getObject("deadline", LocalDate.class),
                        rs.getTimestamp("posted_date").toLocalDateTime(),
                        rs.getTimestamp("expiry_date").toLocalDateTime(),
                        GigStatus.valueOf(rs.getString("status")),
                        skills,
                        Collections.emptyList()
                );
                List<Bid> bids = loadBids(c, gig);
                // replace bids by restoring gig with bids not directly possible; add via reflection-free approach:
                // Gig.restore already set; we need bids in gig. Rebuild using restore with bids.
                return Gig.restore(
                        gig.getGigId(), gig.getClient(), gig.getUniversityId(), gig.getTitle(), gig.getDescription(),
                        gig.getCategory(), gig.getBudgetMin(), gig.getBudgetMax(), gig.getDeadline(),
                        gig.getPostedDate(), gig.getExpiryDate(), gig.getStatus(), skills, bids
                );
            }
        }
    }

    private Set<Skill> loadGigSkills(Connection c, Long gigId) throws SQLException {
        String sql = "SELECT s.skill_id, s.name FROM gig_skills gs JOIN skills s ON s.skill_id = gs.skill_id "
                + "WHERE gs.gig_id = ? ORDER BY s.name";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, gigId);
            try (ResultSet rs = ps.executeQuery()) {
                Set<Skill> skills = new LinkedHashSet<>();
                while (rs.next()) {
                    skills.add(new Skill(rs.getLong("skill_id"), rs.getString("name")));
                }
                return skills;
            }
        }
    }

    private List<Bid> loadBids(Connection c, Gig gig) throws SQLException {
        String sql = "SELECT b.bid_id, b.freelancer_id, b.amount, b.delivery_days, b.proposal_message, b.status, b.placed_date, "
                + "fp.average_rating, fp.rating_count "
                + "FROM bids b JOIN freelancer_profiles fp ON fp.user_id = b.freelancer_id "
                + "WHERE b.gig_id = ? ORDER BY b.placed_date";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, gig.getGigId());
            try (ResultSet rs = ps.executeQuery()) {
                List<Bid> bids = new ArrayList<>();
                while (rs.next()) {
                    String fid = rs.getString("freelancer_id");
                    FreelancerProfile freelancer = FreelancerProfile.restore(
                            UUID.fromString(fid),
                            rs.getDouble("average_rating"),
                            rs.getInt("rating_count"),
                            loadFreelancerSkills(c, fid),
                            Collections.emptyList(),
                            loadPayoutAccount(c, fid)
                    );
                    bids.add(Bid.restore(
                            rs.getLong("bid_id"),
                            gig,
                            freelancer,
                            rs.getBigDecimal("amount"),
                            rs.getInt("delivery_days"),
                            rs.getString("proposal_message"),
                            BidStatus.valueOf(rs.getString("status")),
                            rs.getTimestamp("placed_date").toLocalDateTime()
                    ));
                }
                return bids;
            }
        }
    }

    private Set<Skill> loadFreelancerSkills(Connection c, String userId) throws SQLException {
        String sql = "SELECT s.skill_id, s.name FROM freelancer_skills fs "
                + "JOIN skills s ON s.skill_id = fs.skill_id WHERE fs.user_id = ? ORDER BY s.name";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                Set<Skill> skills = new LinkedHashSet<>();
                while (rs.next()) {
                    skills.add(new Skill(rs.getLong("skill_id"), rs.getString("name")));
                }
                return skills;
            }
        }
    }

    private PayoutAccount loadPayoutAccount(Connection c, String userId) throws SQLException {
        String sql = "SELECT account_ref, account_title, provider FROM payout_accounts WHERE user_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return PayoutAccount.restore(
                        rs.getString("account_ref"),
                        rs.getString("account_title"),
                        rs.getString("provider")
                );
            }
        }
    }

    private void insertGig(Connection c, Gig gig) throws SQLException {
        String sql = "INSERT INTO gigs (client_id, university_id, title, description, category, budget_min, budget_max, "
                + "deadline, posted_date, expiry_date, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, new String[]{"GIG_ID"})) {
            ps.setString(1, gig.getClient().getUserId().toString());
            ps.setString(2, gig.getUniversityId());
            ps.setString(3, gig.getTitle());
            ps.setString(4, gig.getDescription());
            ps.setString(5, gig.getCategory());
            ps.setBigDecimal(6, gig.getBudgetMin());
            ps.setBigDecimal(7, gig.getBudgetMax());
            ps.setDate(8, java.sql.Date.valueOf(gig.getDeadline()));
            ps.setTimestamp(9, Timestamp.valueOf(gig.getPostedDate()));
            ps.setTimestamp(10, Timestamp.valueOf(gig.getExpiryDate()));
            ps.setString(11, gig.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    gig.assignId(keys.getLong(1));
                }
            }
        }
    }

    private void updateGig(Connection c, Gig gig) throws SQLException {
        String sql = "UPDATE gigs SET title = ?, description = ?, category = ?, budget_min = ?, budget_max = ?, "
                + "deadline = ?, posted_date = ?, expiry_date = ?, status = ? WHERE gig_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, gig.getTitle());
            ps.setString(2, gig.getDescription());
            ps.setString(3, gig.getCategory());
            ps.setBigDecimal(4, gig.getBudgetMin());
            ps.setBigDecimal(5, gig.getBudgetMax());
            ps.setDate(6, java.sql.Date.valueOf(gig.getDeadline()));
            ps.setTimestamp(7, Timestamp.valueOf(gig.getPostedDate()));
            ps.setTimestamp(8, Timestamp.valueOf(gig.getExpiryDate()));
            ps.setString(9, gig.getStatus().name());
            ps.setLong(10, gig.getGigId());
            ps.executeUpdate();
        }
    }

    private void saveGigSkills(Connection c, Gig gig) throws SQLException {
        if (gig.getGigId() == null) {
            // cannot associate skills without id; callers should insert then reload/save in supported flow
            return;
        }
        try (PreparedStatement del = c.prepareStatement("DELETE FROM gig_skills WHERE gig_id = ?")) {
            del.setLong(1, gig.getGigId());
            del.executeUpdate();
        }
        try (PreparedStatement ins = c.prepareStatement("INSERT INTO gig_skills (gig_id, skill_id) VALUES (?, ?)")) {
            for (Skill skill : gig.getRequiredSkills()) {
                if (skill == null || skill.getSkillId() == null) {
                    continue;
                }
                ins.setLong(1, gig.getGigId());
                ins.setLong(2, skill.getSkillId());
                ins.addBatch();
            }
            ins.executeBatch();
        }
    }

    private void saveBids(Connection c, Gig gig) throws SQLException {
        if (gig.getGigId() == null) {
            return;
        }
        for (Bid bid : gig.getBids()) {
            if (bid.getBidId() == null) {
                insertBid(c, gig, bid);
            } else {
                updateBid(c, bid);
            }
        }
    }

    private void insertBid(Connection c, Gig gig, Bid bid) throws SQLException {
        String sql = "INSERT INTO bids (gig_id, freelancer_id, amount, delivery_days, proposal_message, status, placed_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, new String[]{"BID_ID"})) {
            ps.setLong(1, gig.getGigId());
            ps.setString(2, bid.getFreelancer().getUserId().toString());
            ps.setBigDecimal(3, bid.getAmount());
            ps.setInt(4, bid.getDeliveryDays());
            ps.setString(5, bid.getProposalMessage());
            ps.setString(6, bid.getStatus().name());
            ps.setTimestamp(7, Timestamp.valueOf(bid.getPlacedDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    bid.assignId(keys.getLong(1));
                }
            }
        }
    }

    private void updateBid(Connection c, Bid bid) throws SQLException {
        String sql = "UPDATE bids SET amount = ?, delivery_days = ?, proposal_message = ?, status = ?, placed_date = ? WHERE bid_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, bid.getAmount());
            ps.setInt(2, bid.getDeliveryDays());
            ps.setString(3, bid.getProposalMessage());
            ps.setString(4, bid.getStatus().name());
            ps.setTimestamp(5, Timestamp.valueOf(bid.getPlacedDate()));
            ps.setLong(6, bid.getBidId());
            ps.executeUpdate();
        }
    }

    private static String placeholders(int n) {
        return String.join(",", Collections.nCopies(Math.max(1, n), "?"));
    }

    private static void bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object p = params.get(i);
            int idx = i + 1;
            if (p instanceof String s) {
                ps.setString(idx, s);
            } else if (p instanceof Long l) {
                ps.setLong(idx, l);
            } else if (p instanceof BigDecimal b) {
                ps.setBigDecimal(idx, b);
            } else if (p instanceof UUID u) {
                ps.setString(idx, u.toString());
            } else {
                ps.setObject(idx, p);
            }
        }
    }
}
