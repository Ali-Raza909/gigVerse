package gigverse.db;

import gigverse.bl.domain.Review;
import gigverse.bl.repository.ReviewRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;

public class OracleReviewRepository implements ReviewRepository {

    private final Database db;

    public OracleReviewRepository(Database db) {
        this.db = db;
    }

    @Override
    public void save(Review review) {
        if (review == null || review.getContract() == null || review.getContract().getContractId() == null
                || review.getReviewer() == null || review.getReviewer().getUserId() == null) {
            return;
        }
        db.withConnection(connection -> {
            if (review.getReviewId() == null) {
                String findSql = "SELECT review_id FROM reviews WHERE contract_id = ? AND reviewer_id = ?";
                try (PreparedStatement find = connection.prepareStatement(findSql)) {
                    find.setLong(1, review.getContract().getContractId());
                    find.setString(2, review.getReviewer().getUserId().toString());
                    try (ResultSet rs = find.executeQuery()) {
                        if (rs.next()) {
                            review.assignId(rs.getLong("review_id"));
                            return null;
                        }
                    }
                }
            } else {
                return null;
            }

            String sql = "INSERT INTO reviews (contract_id, reviewer_id, reviewee_id, reviewer_role, rating, comment_text, created_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql, new String[]{"REVIEW_ID"})) {
                ps.setLong(1, review.getContract().getContractId());
                ps.setString(2, review.getReviewer().getUserId().toString());
                ps.setString(3, review.getReviewee() == null || review.getReviewee().getUserId() == null
                        ? null : review.getReviewee().getUserId().toString());
                ps.setString(4, review.getReviewerRole().name());
                ps.setInt(5, review.getRating());
                ps.setString(6, review.getComment());
                ps.setTimestamp(7, review.getCreatedAt() == null ? null : Timestamp.valueOf(review.getCreatedAt()));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        review.assignId(keys.getLong(1));
                    }
                }
            }
            return null;
        });
    }
}
