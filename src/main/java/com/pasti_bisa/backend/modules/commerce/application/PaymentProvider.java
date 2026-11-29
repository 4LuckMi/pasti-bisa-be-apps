package com.pasti_bisa.backend.modules.commerce.application;

import java.time.Instant;
import java.util.UUID;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.MidtransNotification;

public interface PaymentProvider {
    boolean configured();
    CheckoutResult create(UUID orderId,long amountMinor,String currency,String customerEmail,String itemName,Instant expiresAt);
    boolean verify(MidtransNotification notification);
    record CheckoutResult(String reference,String token,String redirectUrl) {}
}
