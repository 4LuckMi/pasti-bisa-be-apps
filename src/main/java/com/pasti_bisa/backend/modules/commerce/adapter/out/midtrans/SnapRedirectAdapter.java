package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.CheckoutResult;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;

@Component
class SnapRedirectAdapter implements MidtransCheckoutAdapter {
    private static final DateTimeFormatter SNAP_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss Z", Locale.ROOT)
        .withZone(ZoneId.of("Asia/Jakarta"));
    private final MidtransApiClient client;

    SnapRedirectAdapter(MidtransApiClient client) {
        this.client = client;
    }

    @Override
    public boolean supports(PaymentFlow flow, PaymentMethod method) {
        return PaymentFlow.SNAP_REDIRECT == flow;
    }

    @Override
    public CheckoutResult create(CheckoutCommand command) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("transaction_details", Map.of("order_id", command.orderId().toString(), "gross_amount", command.amount()));
        payload.put("customer_details", Map.of("email", command.email()));
        payload.put("item_details", List.of(Map.of("id", command.orderId().toString(), "price", command.amount(),
            "quantity", 1, "name", command.itemName())));
        payload.put("expiry", Map.of("start_time", SNAP_TIME.format(command.expiresAt().minus(Duration.ofHours(24))),
            "unit", "hour", "duration", 24));
        if (command.paymentMethod() != null) {
            payload.put("enabled_payments", List.of(command.paymentMethod().midtransCode()));
        }
        if (!client.finishRedirectUrl().isBlank()) {
            payload.put("callbacks", Map.of("finish", client.finishRedirectUrl()));
        }

        var body = client.createSnap(payload);
        String token = required(body, "token", 255);
        String redirect = required(body, "redirect_url", 500);
        return new CheckoutResult(command.orderId().toString(), null, token, redirect, PaymentFlow.SNAP_REDIRECT,
            null, command.expiresAt());
    }

    private static String required(tools.jackson.databind.JsonNode body, String field, int maximumLength) {
        String value = MidtransApiClient.field(body, field);
        if (value == null || value.length() > maximumLength) {
            throw MidtransApiClient.providerError("Midtrans returned an incomplete checkout");
        }
        return value;
    }
}
