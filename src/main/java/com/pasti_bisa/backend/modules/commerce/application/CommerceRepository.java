package com.pasti_bisa.backend.modules.commerce.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.*;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.*;

public interface CommerceRepository {
    CheckoutDraft prepare(String email, UUID planId, String key, String requestHash, Instant expiresAt);
    Optional<Instant> claimCheckout(UUID orderId, Instant now);
    CheckoutSession attachProvider(UUID orderId, Instant claimUntil, CheckoutResult result);
    CheckoutSession checkout(String email, UUID id);
    PaymentStatus payment(String email, UUID id);
    boolean isMidtransOrder(UUID id);
    WebhookResponse process(UUID id, TransactionStatus status, Instant now);
    List<UUID> claimPendingPayments(Instant now);
    void expireUnstartedOrder(UUID id, Instant now);

    record CheckoutDraft(CheckoutSession session, String customerEmail, String planName) {}
}
