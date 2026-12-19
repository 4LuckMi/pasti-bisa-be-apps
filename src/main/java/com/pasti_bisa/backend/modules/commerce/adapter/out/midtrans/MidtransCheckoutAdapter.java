package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.time.Instant;
import java.util.UUID;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.CheckoutResult;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;

interface MidtransCheckoutAdapter {
    boolean supports(PaymentFlow flow, PaymentMethod method);
    CheckoutResult create(CheckoutCommand command);

    record CheckoutCommand(UUID orderId,long amount,String email,String itemName,PaymentMethod paymentMethod,
            PaymentFlow paymentFlow,Instant expiresAt) {}
}
