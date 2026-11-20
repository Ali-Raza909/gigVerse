package gigverse.bl.spi;

import gigverse.bl.domain.PayoutAccount;

import java.math.BigDecimal;

public interface PaymentGateway {

    String getFeeAndCheckoutUrl(BigDecimal amount);

    String createCharge(Long milestoneId, BigDecimal amount, String idempotencyKey);

    void requestPayout(PayoutAccount account, BigDecimal amount);
}
