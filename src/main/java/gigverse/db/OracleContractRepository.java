package gigverse.db;

import gigverse.bl.domain.Bid;
import gigverse.bl.domain.ClientProfile;
import gigverse.bl.domain.Contract;
import gigverse.bl.domain.ContractStatus;
import gigverse.bl.domain.FreelancerProfile;
import gigverse.bl.domain.Milestone;
import gigverse.bl.domain.MilestoneStatus;
import gigverse.bl.domain.Payment;
import gigverse.bl.domain.Review;
import gigverse.bl.domain.ReviewerRole;
import gigverse.bl.domain.Submission;
import gigverse.bl.repository.ContractRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class OracleContractRepository implements ContractRepository {

    private final Database db;

    public OracleContractRepository(Database db) {
        this.db = db;
    }

    @Override
    public Optional<Contract> findById(Long contractId) {
        String sql = baseSelect() + " WHERE c.contract_id = ?";
        return db.withConnection(connection -> {
            lockContract(connection, contractId);
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setLong(1, contractId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(mapContract(connection, rs));
                }
            }
        });
    }

    @Override
    public Optional<Contract> findByBid(Long bidId) {
        String sql = baseSelect() + " WHERE c.bid_id = ?";
        return db.withConnection(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setLong(1, bidId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(mapContract(connection, rs));
                }
            }
        });
    }

    @Override
    public Optional<Contract> findByMilestone(Long milestoneId) {
        String sql = "SELECT contract_id FROM milestones WHERE milestone_id = ?";
        return db.withConnection(connection -> {
            Long contractId = null;
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setLong(1, milestoneId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        contractId = rs.getLong("contract_id");
                    }
                }
            }
            if (contractId == null) {
                return Optional.empty();
            }
            lockContract(connection, contractId);
            String csql = baseSelect() + " WHERE c.contract_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(csql)) {
                ps.setLong(1, contractId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(mapContract(connection, rs));
                }
            }
        });
    }

    @Override
    public List<Contract> findForUser(UUID userId) {
        String sql = baseSelect() + " WHERE c.client_id = ? OR c.freelancer_id = ? ORDER BY c.created_date DESC";
        return db.withConnection(connection -> {
            List<Contract> result = new ArrayList<>();
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                String uid = userId.toString();
                ps.setString(1, uid);
                ps.setString(2, uid);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        result.add(mapContract(connection, rs));
                    }
                }
            }
            return result;
        });
    }

    @Override
    public Optional<Parties> findParties(Long contractId, UUID participant) {
        String sql = "SELECT client.name, freelancer.name FROM contracts c "
                + "JOIN students client ON client.user_id = c.client_id "
                + "JOIN students freelancer ON freelancer.user_id = c.freelancer_id "
                + "WHERE c.contract_id = ? AND (c.client_id = ? OR c.freelancer_id = ?)";
        return db.withConnection(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setLong(1, contractId);
                ps.setString(2, participant.toString());
                ps.setString(3, participant.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(new Parties(rs.getString(1), rs.getString(2))) : Optional.empty();
                }
            }
        });
    }

    @Override
    public void save(Contract contract) {
        db.withConnection(connection -> {
            Long contractId = upsertContract(connection, contract);
            if (contractId == null) {
                throw new SQLException("Contract id is required after save.");
            }
            contract.assignId(contractId);
            saveMilestones(connection, contractId, contract);
            updateParticipantRatings(connection, contract);
            syncGigStatus(connection, contract);
            return null;
        });
    }

    private void lockContract(Connection connection, long id) throws SQLException {
        if (!db.inTransaction()) return;
        try (PreparedStatement lock = connection.prepareStatement("SELECT contract_id FROM contracts WHERE contract_id = ? FOR UPDATE")) {
            lock.setLong(1, id);
            try (ResultSet rows = lock.executeQuery()) { rows.next(); }
        }
    }

    private String baseSelect() {
        return "SELECT c.contract_id, c.bid_id, b.gig_id, g.title AS gig_title, c.client_id, c.freelancer_id, c.agreed_amount, c.deadline, "
                + "c.created_date, c.status, "
                + "cp.average_rating AS c_avg, cp.rating_count AS c_cnt, cp.cancellation_count, "
                + "s.university_id AS client_university_id, "
                + "fp.average_rating AS f_avg, fp.rating_count AS f_cnt "
                + "FROM contracts c "
                + "JOIN bids b ON b.bid_id = c.bid_id JOIN gigs g ON g.gig_id = b.gig_id "
                + "JOIN client_profiles cp ON cp.user_id = c.client_id "
                + "JOIN students s ON s.user_id = c.client_id "
                + "JOIN freelancer_profiles fp ON fp.user_id = c.freelancer_id";
    }

    private Contract mapContract(Connection connection, ResultSet rs) throws SQLException {
        long contractId = rs.getLong("contract_id");
        UUID clientId = UUID.fromString(rs.getString("client_id"));
        UUID freelancerId = UUID.fromString(rs.getString("freelancer_id"));

        ClientProfile client = ClientProfile.restore(
                clientId,
                rs.getString("client_university_id"),
                rs.getDouble("c_avg"),
                rs.getInt("c_cnt"),
                rs.getInt("cancellation_count")
        );
        FreelancerProfile freelancer = FreelancerProfile.restore(
                freelancerId,
                rs.getDouble("f_avg"),
                rs.getInt("f_cnt"),
                null,
                null,
                loadPayoutAccount(connection, freelancerId.toString())
        );

        gigverse.bl.domain.Gig gigStub = gigverse.bl.domain.Gig.restore(
                rs.getLong("gig_id"),
                null,
                rs.getString("client_university_id"),
                rs.getString("gig_title"),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
        // Lightweight bid placeholder for restored contracts (carries gig id for summaries).
        Bid bid = Bid.restore(rs.getLong("bid_id"), gigStub, freelancer, rs.getBigDecimal("agreed_amount"), 0, null,
                gigverse.bl.domain.BidStatus.ACCEPTED, rs.getTimestamp("created_date") == null ? null : rs.getTimestamp("created_date").toLocalDateTime());

        Contract contract = Contract.restore(
                contractId,
                bid,
                client,
                freelancer,
                rs.getBigDecimal("agreed_amount"),
                rs.getObject("deadline", LocalDate.class),
                rs.getTimestamp("created_date") == null ? null : rs.getTimestamp("created_date").toLocalDateTime(),
                ContractStatus.valueOf(rs.getString("status")),
                new ArrayList<>(),
                new ArrayList<>()
        );

        List<Milestone> milestones = loadMilestones(connection, contract);
        List<Review> reviews = loadReviews(connection, contract, client, freelancer);

        return Contract.restore(
                contractId,
                bid,
                client,
                freelancer,
                contract.getAgreedAmount(),
                contract.getDeadline(),
                contract.getCreatedDate(),
                contract.getStatus(),
                milestones,
                reviews
        );
    }

    private List<Milestone> loadMilestones(Connection connection, Contract contract) throws SQLException {
        String sql = "SELECT milestone_id, seq_no, title, description, due_date, amount, status "
                + "FROM milestones WHERE contract_id = ? ORDER BY seq_no, milestone_id";
        List<Milestone> milestones = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, contract.getContractId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long milestoneId = rs.getLong("milestone_id");
                    milestones.add(Milestone.restore(
                            milestoneId,
                            contract,
                            rs.getInt("seq_no"),
                            rs.getString("title"),
                            rs.getString("description"),
                            rs.getObject("due_date", LocalDate.class),
                            rs.getBigDecimal("amount"),
                            MilestoneStatus.valueOf(rs.getString("status")),
                            loadSubmissions(connection, milestoneId),
                            loadPayment(connection, milestoneId)
                    ));
                }
            }
        }
        return milestones;
    }

    private List<Submission> loadSubmissions(Connection connection, long milestoneId) throws SQLException {
        String sql = "SELECT submission_id, deliverable, notes, submitted_at, is_late "
                + "FROM submissions WHERE milestone_id = ? ORDER BY submission_id";
        List<Submission> submissions = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, milestoneId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    submissions.add(Submission.restore(
                            rs.getLong("submission_id"),
                            rs.getString("deliverable"),
                            rs.getString("notes"),
                            rs.getTimestamp("submitted_at") == null ? null : rs.getTimestamp("submitted_at").toLocalDateTime(),
                            rs.getInt("is_late") == 1
                    ));
                }
            }
        }
        return submissions;
    }

    private Payment loadPayment(Connection connection, long milestoneId) throws SQLException {
        String sql = "SELECT payment_id, amount, paid_at, gateway_transaction_ref, status "
                + "FROM payments WHERE milestone_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, milestoneId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return Payment.restore(
                        rs.getLong("payment_id"),
                        rs.getBigDecimal("amount"),
                        rs.getTimestamp("paid_at") == null ? null : rs.getTimestamp("paid_at").toLocalDateTime(),
                        rs.getString("gateway_transaction_ref"),
                        rs.getString("status")
                );
            }
        }
    }

    private List<Review> loadReviews(Connection connection, Contract contract, ClientProfile client, FreelancerProfile freelancer) throws SQLException {
        String sql = "SELECT review_id, reviewer_id, reviewee_id, reviewer_role, rating, comment_text, created_at "
                + "FROM reviews WHERE contract_id = ? ORDER BY review_id";
        List<Review> reviews = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, contract.getContractId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReviewerRole role = ReviewerRole.valueOf(rs.getString("reviewer_role"));
                    UUID reviewerId = UUID.fromString(rs.getString("reviewer_id"));
                    UUID revieweeId = UUID.fromString(rs.getString("reviewee_id"));
                    gigverse.bl.domain.Profile reviewer = resolveProfile(reviewerId, client, freelancer);
                    gigverse.bl.domain.Profile reviewee = resolveProfile(revieweeId, client, freelancer);
                    reviews.add(Review.restore(
                            rs.getLong("review_id"),
                            contract,
                            role,
                            reviewer,
                            reviewee,
                            rs.getInt("rating"),
                            rs.getString("comment_text"),
                            rs.getTimestamp("created_at") == null ? null : rs.getTimestamp("created_at").toLocalDateTime()
                    ));
                }
            }
        }
        return reviews;
    }

    private gigverse.bl.domain.Profile resolveProfile(UUID id, ClientProfile client, FreelancerProfile freelancer) {
        if (id == null) {
            return null;
        }
        if (client != null && id.equals(client.getUserId())) {
            return client;
        }
        if (freelancer != null && id.equals(freelancer.getUserId())) {
            return freelancer;
        }
        return null;
    }

    private gigverse.bl.domain.PayoutAccount loadPayoutAccount(Connection connection, String userId) throws SQLException {
        String sql = "SELECT account_ref, account_title, provider FROM payout_accounts WHERE user_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return gigverse.bl.domain.PayoutAccount.restore(
                        rs.getString("account_ref"),
                        rs.getString("account_title"),
                        rs.getString("provider")
                );
            }
        }
    }

    private Long upsertContract(Connection connection, Contract contract) throws SQLException {
        if (contract.getContractId() == null) {
            String sql = "INSERT INTO contracts (bid_id, client_id, freelancer_id, agreed_amount, deadline, created_date, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql, new String[]{"CONTRACT_ID"})) {
                ps.setLong(1, contract.getBid() == null ? 0 : contract.getBid().getBidId());
                ps.setString(2, contract.getClient().getUserId().toString());
                ps.setString(3, contract.getFreelancer().getUserId().toString());
                ps.setBigDecimal(4, contract.getAgreedAmount());
                ps.setObject(5, contract.getDeadline());
                ps.setTimestamp(6, contract.getCreatedDate() == null ? null : Timestamp.valueOf(contract.getCreatedDate()));
                ps.setString(7, contract.getStatus().name());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getLong(1);
                    }
                }
            }
            if (contract.getBid() != null && contract.getBid().getBidId() != null) {
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT contract_id FROM contracts WHERE bid_id = ?")) {
                    ps.setLong(1, contract.getBid().getBidId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return rs.getLong("contract_id");
                        }
                    }
                }
            }
            return null;
        } else {
            String sql = "UPDATE contracts SET agreed_amount = ?, deadline = ?, status = ? WHERE contract_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setBigDecimal(1, contract.getAgreedAmount());
                ps.setObject(2, contract.getDeadline());
                ps.setString(3, contract.getStatus().name());
                ps.setLong(4, contract.getContractId());
                ps.executeUpdate();
            }
            return contract.getContractId();
        }
    }

    private void saveMilestones(Connection connection, long contractId, Contract contract) throws SQLException {
        List<Long> keepIds = new ArrayList<>();
        for (Milestone milestone : contract.getMilestones()) {
            if (milestone.getMilestoneId() != null) {
                keepIds.add(milestone.getMilestoneId());
            }
        }
        deleteRemovedMilestones(connection, contractId, keepIds);

        for (Milestone milestone : contract.getMilestones()) {
            long milestoneId;
            if (milestone.getMilestoneId() == null) {
                milestoneId = insertMilestone(connection, contractId, milestone);
                milestone.assignId(milestoneId);
            } else {
                milestoneId = milestone.getMilestoneId();
                updateMilestone(connection, contractId, milestone);
            }
            saveSubmissions(connection, milestoneId, milestone.getSubmissions());
            savePayment(connection, milestoneId, milestone.getPayment());
        }
    }

    private void deleteRemovedMilestones(Connection connection, long contractId, List<Long> keepIds) throws SQLException {
        if (keepIds.isEmpty()) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "DELETE FROM milestones WHERE contract_id = ?")) {
                ps.setLong(1, contractId);
                ps.executeUpdate();
            }
            return;
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(keepIds.size(), "?"));
        String sql = "DELETE FROM milestones WHERE contract_id = ? AND milestone_id NOT IN (" + placeholders + ")";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int idx = 1;
            ps.setLong(idx++, contractId);
            for (Long id : keepIds) {
                ps.setLong(idx++, id);
            }
            ps.executeUpdate();
        }
    }

    private void updateMilestone(Connection connection, long contractId, Milestone milestone) throws SQLException {
        String sql = "UPDATE milestones SET seq_no = ?, title = ?, description = ?, due_date = ?, amount = ?, status = ? "
                + "WHERE milestone_id = ? AND contract_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, milestone.getSeqNo());
            ps.setString(2, milestone.getTitle());
            ps.setString(3, milestone.getDescription());
            ps.setObject(4, milestone.getDueDate());
            ps.setBigDecimal(5, milestone.getAmount());
            ps.setString(6, milestone.getStatus().name());
            ps.setLong(7, milestone.getMilestoneId());
            ps.setLong(8, contractId);
            ps.executeUpdate();
        }
    }

    private long insertMilestone(Connection connection, long contractId, Milestone milestone) throws SQLException {
        String sql = "INSERT INTO milestones (contract_id, seq_no, title, description, due_date, amount, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, new String[]{"MILESTONE_ID"})) {
            ps.setLong(1, contractId);
            ps.setInt(2, milestone.getSeqNo());
            ps.setString(3, milestone.getTitle());
            ps.setString(4, milestone.getDescription());
            ps.setObject(5, milestone.getDueDate());
            ps.setBigDecimal(6, milestone.getAmount());
            ps.setString(7, milestone.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        if (milestone.getMilestoneId() != null) {
            return milestone.getMilestoneId();
        }
        throw new SQLException("Failed to obtain milestone id.");
    }

    private void saveSubmissions(Connection connection, long milestoneId, List<Submission> submissions) throws SQLException {
        if (submissions == null) return;
        String sql = "INSERT INTO submissions (milestone_id, deliverable, notes, submitted_at, is_late) VALUES (?, ?, ?, ?, ?)";
        for (Submission s : submissions) {
            if (s.getSubmissionId() != null) {
                continue;
            }
            try (PreparedStatement ps = connection.prepareStatement(sql, new String[]{"SUBMISSION_ID"})) {
                ps.setLong(1, milestoneId);
                ps.setString(2, s.getDeliverable());
                ps.setString(3, s.getNotes());
                ps.setTimestamp(4, s.getSubmittedAt() == null ? null : Timestamp.valueOf(s.getSubmittedAt()));
                ps.setInt(5, s.isLate() ? 1 : 0);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        s.assignId(keys.getLong(1));
                    }
                }
            }
        }
    }

    private void savePayment(Connection connection, long milestoneId, Payment payment) throws SQLException {
        if (payment == null || payment.getPaymentId() != null) {
            return;
        }
        String sql = "INSERT INTO payments (milestone_id, amount, paid_at, gateway_transaction_ref, status) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, new String[]{"PAYMENT_ID"})) {
            ps.setLong(1, milestoneId);
            ps.setBigDecimal(2, payment.getAmount());
            ps.setTimestamp(3, payment.getPaidAt() == null ? null : Timestamp.valueOf(payment.getPaidAt()));
            ps.setString(4, payment.getGatewayTransactionRef());
            ps.setString(5, payment.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    payment.assignId(keys.getLong(1));
                }
            }
        }
    }

    private void updateParticipantRatings(Connection connection, Contract contract) throws SQLException {
        if (contract.getClient() != null && contract.getClient().getUserId() != null) {
            updateProfileRating(connection, "client_profiles", contract.getClient().getUserId().toString(),
                    contract.getClient().getAverageRating(), contract.getClient().getRatingCount(),
                    contract.getClient().getCancellationCount());
        }
        if (contract.getFreelancer() != null && contract.getFreelancer().getUserId() != null) {
            updateProfileRating(connection, "freelancer_profiles", contract.getFreelancer().getUserId().toString(),
                    contract.getFreelancer().getAverageRating(), contract.getFreelancer().getRatingCount(), null);
        }
    }

    private void updateProfileRating(Connection connection, String table, String userId,
                                     double averageRating, int ratingCount, Integer cancellationCount) throws SQLException {
        String sql;
        if ("client_profiles".equals(table)) {
            sql = "UPDATE client_profiles SET average_rating = ?, rating_count = ?, cancellation_count = ? WHERE user_id = ?";
        } else {
            sql = "UPDATE freelancer_profiles SET average_rating = ?, rating_count = ? WHERE user_id = ?";
        }
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDouble(1, averageRating);
            ps.setInt(2, ratingCount);
            if ("client_profiles".equals(table)) {
                ps.setInt(3, cancellationCount == null ? 0 : cancellationCount);
                ps.setString(4, userId);
            } else {
                ps.setString(3, userId);
            }
            ps.executeUpdate();
        }
    }

    private void syncGigStatus(Connection connection, Contract contract) throws SQLException {
        if (contract.getBid() == null || contract.getBid().getGig() == null || contract.getBid().getGig().getGigId() == null) {
            return;
        }
        Long gigId = contract.getBid().getGig().getGigId();
        if (contract.getStatus() == gigverse.bl.domain.ContractStatus.COMPLETED) {
            try (PreparedStatement ps = connection.prepareStatement("UPDATE gigs SET status = 'COMPLETED' WHERE gig_id = ?")) {
                ps.setLong(1, gigId);
                ps.executeUpdate();
            }
        } else if (contract.getStatus() == gigverse.bl.domain.ContractStatus.CANCELLED) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE gigs SET status = 'CANCELLED' WHERE gig_id = ? AND status <> 'COMPLETED'")) {
                ps.setLong(1, gigId);
                ps.executeUpdate();
            }
        }
    }
}
