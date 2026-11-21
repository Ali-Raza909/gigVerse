package gigverse.integration;

import gigverse.bl.domain.PayoutAccount;
import gigverse.bl.exception.ExternalServiceException;
import gigverse.bl.spi.PaymentGateway;
import java.math.BigDecimal;
import java.util.UUID;

public final class MockPaymentGateway implements PaymentGateway {
    public String provider() { return "mock"; }

    public String createTracker(long milestoneId, BigDecimal amount) {
        return "MOCK-" + UUID.randomUUID();
    }

    public String checkoutInfo(String tracker, BigDecimal amount) {
        return "Demo payment for " + amount;
    }

    public void confirmPayment(String tracker, BigDecimal amount, boolean simulateDecline) {
        if (simulateDecline) throw new ExternalServiceException("Demo card declined. Select the approved card to retry.");
    }

    public void requestPayout(String tracker, PayoutAccount account, BigDecimal amount) {
        // No funds move in the demo.
    }
}
