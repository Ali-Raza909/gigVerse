package gigverse.bl.spi;

import gigverse.bl.domain.PayoutAccount;
import java.math.BigDecimal;

public interface PaymentGateway {
    String provider();
    String createTracker(long milestoneId, BigDecimal amount);
    String checkoutInfo(String tracker, BigDecimal amount);
    void confirmPayment(String tracker, BigDecimal amount, boolean simulateDecline);
    /** Implementations must deduplicate payout retries using the persisted tracker. */
    void requestPayout(String tracker, PayoutAccount account, BigDecimal amount);
}
