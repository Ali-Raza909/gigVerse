package gigverse.bl.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment {

    private Long paymentId;
    private final BigDecimal amount;
    private final LocalDateTime paidAt;
    private final String gatewayTransactionRef;
    private final String status;

    Payment(Long paymentId, BigDecimal amount, LocalDateTime paidAt, String gatewayTransactionRef, String status) {
        this.paymentId = paymentId;
        this.amount = amount;
        this.paidAt = paidAt;
        this.gatewayTransactionRef = gatewayTransactionRef;
        this.status = status;
    }

    public static Payment restore(Long paymentId, BigDecimal amount, LocalDateTime paidAt,
                                  String gatewayTransactionRef, String status) {
        return new Payment(paymentId, amount, paidAt, gatewayTransactionRef, status);
    }

    public void assignId(Long paymentId) {
        if (this.paymentId == null) {
            this.paymentId = paymentId;
        }
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public String getGatewayTransactionRef() {
        return gatewayTransactionRef;
    }

    public String getStatus() {
        return status;
    }
}
