package gigverse.integration;

import gigverse.bl.domain.PayoutAccount;
import gigverse.bl.spi.PaymentGateway;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MockPaymentGateway implements PaymentGateway {

    private final Map<String, String> chargesByKey = new ConcurrentHashMap<>();

    @Override
    public String getFeeAndCheckoutUrl(BigDecimal amount) {
        return "mock-checkout://pay?amount=" + amount;
    }

    @Override
    public String createCharge(Long milestoneId, BigDecimal amount, String idempotencyKey) {
        return chargesByKey.computeIfAbsent(idempotencyKey,
                ignored -> "TXN-" + UUID.randomUUID());
    }

    @Override
    public void requestPayout(PayoutAccount account, BigDecimal amount) {
        // Sandbox: no external payout call in this mock implementation.
    }
}
