package gigverse.db;

import gigverse.bl.repository.CheckoutRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Optional;

public record OracleCheckoutRepository(Database db) implements CheckoutRepository {
    public Optional<Checkout> find(long id) {
        return db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT provider, amount, tracker FROM milestone_checkouts WHERE milestone_id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(new Checkout(id, rs.getString(1), rs.getBigDecimal(2), rs.getString(3))) : Optional.empty();
                }
            }
        });
    }

    public void insert(Checkout entry) {
        db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO milestone_checkouts (milestone_id, provider, amount, tracker) VALUES (?, ?, ?, ?)")) {
                ps.setLong(1, entry.milestoneId());
                ps.setString(2, entry.provider());
                ps.setBigDecimal(3, entry.amount());
                ps.setString(4, entry.tracker());
                ps.executeUpdate();
            }
            return null;
        });
    }

    public void completePayout(long id) {
        db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE payments SET status = 'PAID' WHERE milestone_id = ? AND status = 'PAYOUT_PENDING'")) {
                ps.setLong(1, id);
                if (ps.executeUpdate() != 1) throw new java.sql.SQLException("Pending payout is missing.");
            }
            return null;
        });
    }
}
