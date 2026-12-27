package com.pasti_bisa.backend.modules.commerce.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.*;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.*;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;

public interface CommerceRepository {
    CheckoutDraft prepare(String email, UUID planId, PaymentMethod paymentMethod, PaymentFlow paymentFlow, String key,
        String requestHash, String voucherCode, Instant now, Instant expiresAt);
    Optional<Instant> claimCheckout(UUID orderId, Instant now);
    void releaseCheckoutClaim(UUID orderId, Instant claimUntil);
    CheckoutSession attachProvider(UUID orderId, Instant claimUntil, CheckoutResult result);
    CheckoutSession checkout(String email, UUID id);
    PaymentStatus payment(String email, UUID id);
    Optional<Instant> claimPaymentRefresh(String email, UUID id, Instant now);
    void completePaymentRefresh(UUID id, Instant claimUntil, Instant nextAllowedAt);
    String qrActionUrl(String email, UUID id);
    boolean isMidtransOrder(UUID id);
    WebhookResponse process(UUID id, TransactionStatus status, Instant now);
    List<UUID> claimPendingPayments(Instant now);
    void expireUnstartedOrder(UUID id, Instant now);

    record CheckoutDraft(CheckoutSession session, String customerEmail, String planName) {}
}
