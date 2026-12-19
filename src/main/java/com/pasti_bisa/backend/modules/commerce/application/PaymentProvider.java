package com.pasti_bisa.backend.modules.commerce.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.MidtransNotification;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentPresentationType;

public interface PaymentProvider {
    boolean configured();
    CheckoutResult create(UUID orderId, long amount, String email, String itemName, PaymentMethod paymentMethod,
        PaymentFlow paymentFlow, Instant expiresAt);
    boolean verify(MidtransNotification notification);
    Optional<TransactionStatus> status(UUID orderId);
    QrCodeAsset qrCode(String providerUrl);

    record CheckoutResult(String reference,String transactionId,String token,String redirectUrl,PaymentFlow paymentFlow,
            ProviderPresentation presentation,Instant expiresAt) {}
    record ProviderPresentation(PaymentPresentationType type,String bank,String accountNumber,String billerCode,
            String billKey,String qrActionUrl,String deeplinkUrl,String fallbackUrl) {}
    record QrCodeAsset(byte[] content,String contentType) {}
    record TransactionStatus(String orderId, String transactionId, BigDecimal amount, String currency,
            String status, String statusCode, String fraudStatus, String paymentType) {
        public boolean paid() {
            return "200".equals(statusCode)
                && (fraudStatus == null || "accept".equals(fraudStatus))
                && ("settlement".equals(status) || ("capture".equals(status) && "credit_card".equals(paymentType)));
        }
    }
}
