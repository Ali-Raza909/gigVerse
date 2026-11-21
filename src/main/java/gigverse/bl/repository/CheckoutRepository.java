package gigverse.bl.repository;

import java.math.BigDecimal;
import java.util.Optional;

public interface CheckoutRepository {
    record Checkout(long milestoneId, String provider, BigDecimal amount, String tracker) {}
    Optional<Checkout> find(long milestoneId);
    void insert(Checkout checkout);
    void completePayout(long milestoneId);
}
