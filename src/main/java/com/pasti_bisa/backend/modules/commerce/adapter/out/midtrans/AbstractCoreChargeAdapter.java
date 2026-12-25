package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import tools.jackson.databind.JsonNode;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.CheckoutResult;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.ProviderPresentation;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;

abstract class AbstractCoreChargeAdapter implements MidtransCheckoutAdapter {
    private static final DateTimeFormatter CORE_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss Z", Locale.ROOT)
        .withZone(ZoneId.of("Asia/Jakarta"));
    protected final MidtransApiClient client;

    AbstractCoreChargeAdapter(MidtransApiClient client) {
        this.client = client;
    }

    @Override
    public CheckoutResult create(CheckoutCommand command) {
        Map<String, Object> payload = basePayload(command);
        addPaymentDetails(payload, command);
        JsonNode body = client.createCharge(payload, command.orderId());
        validateCommon(body, command);
        String transactionId = required(body, "transaction_id", 80);
        ProviderPresentation presentation = presentation(body, command);
        return new CheckoutResult(command.orderId().toString(), transactionId, null, null, PaymentFlow.CORE_API,
            presentation, command.expiresAt());
    }

    protected abstract void addPaymentDetails(Map<String, Object> payload, CheckoutCommand command);
    protected abstract ProviderPresentation presentation(JsonNode body, CheckoutCommand command);

    private static Map<String, Object> basePayload(CheckoutCommand command) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("transaction_details", Map.of("order_id", command.orderId().toString(), "gross_amount", command.amount()));
        payload.put("customer_details", Map.of("email", command.email()));
        payload.put("item_details", List.of(Map.of("id", command.orderId().toString(), "price", command.amount(),
            "quantity", 1, "name", command.itemName())));
        payload.put("custom_expiry", Map.of("order_time", CORE_TIME.format(command.expiresAt().minus(Duration.ofHours(24))),
            "expiry_duration", 24, "unit", "hour"));
        return payload;
    }

    private static void validateCommon(JsonNode body, CheckoutCommand command) {
        String orderId = required(body, "order_id", 64);
        String amount = required(body, "gross_amount", 32);
        String status = required(body, "transaction_status", 48);
        String currency = MidtransApiClient.field(body, "currency");
        if (!command.orderId().toString().equals(orderId) || status.isBlank()
                || (currency != null && !"IDR".equals(currency))) {
            throw MidtransApiClient.providerError("Midtrans returned a mismatched charge");
        }
        try {
            if (new BigDecimal(amount).compareTo(BigDecimal.valueOf(command.amount())) != 0) {
                throw MidtransApiClient.providerError("Midtrans returned a mismatched charge amount");
            }
        } catch (NumberFormatException e) {
            throw MidtransApiClient.providerError("Midtrans returned an invalid charge amount");
        }
    }

    protected static String required(JsonNode body, String field, int maximumLength) {
        String value = MidtransApiClient.field(body, field);
        if (value == null || value.length() > maximumLength) {
            throw MidtransApiClient.providerError("Midtrans returned an incomplete charge");
        }
        return value;
    }

    protected String action(JsonNode body, String name, boolean required) {
        for (JsonNode action : body.path("actions")) {
            if (name.equals(action.path("name").asString())) {
                String url = MidtransApiClient.field(action, "url");
                if (url != null) {
                    return client.requireAllowedAction(url).toString();
                }
            }
        }
        if (required) {
            throw MidtransApiClient.providerError("Midtrans returned incomplete payment actions");
        }
        return null;
    }
}
