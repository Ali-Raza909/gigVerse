package gigverse.integration;

import gigverse.bl.domain.PayoutAccount;
import gigverse.bl.spi.PaymentGateway;

import java.math.BigDecimal;
import java.util.UUID;

public class MockPaymentGateway implements PaymentGateway {

    @Override
    public String getFeeAndCheckoutUrl(BigDecimal amount) {
        return "mock-checkout://pay?amount=" + amount;
    }

    @Override
    public String createCharge(Long milestoneId, BigDecimal amount, String idempotencyKey) {
        return "TXN-" + UUID.randomUUID();
    }

    @Override
    public void requestPayout(PayoutAccount account, BigDecimal amount) {
        // Sandbox: no external payout call in this mock implementation.
    }
}
