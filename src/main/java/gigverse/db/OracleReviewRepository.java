package gigverse.db;

import gigverse.bl.domain.Review;
import gigverse.bl.repository.ReviewRepository;

import java.sql.PreparedStatement;
import java.sql.Timestamp;

public class OracleReviewRepository implements ReviewRepository {

    private final Database db;

    public OracleReviewRepository(Database db) {
        this.db = db;
    }

    @Override
    public void save(Review review) {
        String sql = "INSERT INTO reviews (contract_id, reviewer_id, reviewee_id, reviewer_role, rating, comment_text, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        db.withConnection(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setLong(1, review.getContract().getContractId());
                ps.setString(2, review.getReviewer().getUserId().toString());
                ps.setString(3, review.getReviewee().getUserId().toString());
                ps.setString(4, review.getReviewerRole().name());
                ps.setInt(5, review.getRating());
                ps.setString(6, review.getComment());
                ps.setTimestamp(7, Timestamp.valueOf(review.getCreatedAt()));
                ps.executeUpdate();
            }
            return null;
        });
    }
}
