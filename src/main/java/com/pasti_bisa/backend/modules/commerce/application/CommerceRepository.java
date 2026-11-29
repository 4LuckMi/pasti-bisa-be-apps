package com.pasti_bisa.backend.modules.commerce.application;

import java.time.Instant;
import java.util.UUID;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.*;

public interface CommerceRepository {
    CheckoutDraft prepare(String email,UUID planId,String key,String requestHash,Instant now,Instant expiresAt);
    CheckoutSession attachProvider(UUID orderId,PaymentProvider.CheckoutResult result);
    CheckoutSession checkout(String email,UUID id);
    PaymentStatus payment(String email,UUID id);
    WebhookResponse process(MidtransNotification notification,boolean verified,Instant now);
    record CheckoutDraft(CheckoutSession session,String customerEmail,String planName,boolean replay) {}
}
