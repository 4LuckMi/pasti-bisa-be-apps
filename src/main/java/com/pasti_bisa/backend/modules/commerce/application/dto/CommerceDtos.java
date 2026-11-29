package com.pasti_bisa.backend.modules.commerce.application.dto;

import java.time.Instant;
import java.util.UUID;
import jakarta.validation.constraints.NotNull;

public final class CommerceDtos {
    private CommerceDtos() {}
    public record CheckoutRequest(@NotNull UUID planId) {}
    public record CheckoutSession(UUID id,String status,UUID planId,String planCode,long amountMinor,String currency,
            String provider,String providerReference,String snapToken,String redirectUrl,Instant expiresAt,Instant createdAt) {}
    public record PaymentStatus(UUID id,String status,String provider,String providerReference,long amountMinor,String currency,Instant updatedAt) {}
    public record MidtransNotification(String order_id,String transaction_id,String transaction_status,String status_code,
            String gross_amount,String signature_key,String fraud_status) {}
    public record WebhookResponse(boolean accepted,boolean verified,String orderStatus) {}
}
