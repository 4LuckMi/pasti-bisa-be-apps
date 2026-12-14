package com.pasti_bisa.backend.modules.commerce.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.MidtransNotification;

public interface PaymentProvider {
    boolean configured();
    CheckoutResult create(UUID orderId, long amount, String email, String itemName, Instant expiresAt);
    boolean verify(MidtransNotification notification);
    Optional<TransactionStatus> status(UUID orderId);

    record CheckoutResult(String reference, String token, String redirectUrl) {}
    record TransactionStatus(String orderId, String transactionId, BigDecimal amount, String currency,
            String status, String statusCode, String fraudStatus, String paymentType) {
        public boolean paid() {
            return "200".equals(statusCode)
                && (fraudStatus == null || "accept".equals(fraudStatus))
                && ("settlement".equals(status) || ("capture".equals(status) && "credit_card".equals(paymentType)));
        }
    }
}
