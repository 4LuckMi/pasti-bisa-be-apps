package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.MidtransNotification;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;

@Component
public class MidtransPaymentProvider implements PaymentProvider {
    private final MidtransApiClient client;
    private final List<MidtransCheckoutAdapter> checkoutAdapters;

    public MidtransPaymentProvider(MidtransApiClient client, List<MidtransCheckoutAdapter> checkoutAdapters) {
        this.client = client;
        this.checkoutAdapters = checkoutAdapters;
    }

    @Override
    public boolean configured() {
        return client.configured();
    }

    @Override
    public CheckoutResult create(UUID orderId, long amount, String email, String itemName, PaymentMethod paymentMethod,
            PaymentFlow paymentFlow, Instant expiresAt) {
        var command = new MidtransCheckoutAdapter.CheckoutCommand(orderId, amount, email, itemName, paymentMethod,
            paymentFlow, expiresAt);
        return checkoutAdapters.stream().filter(adapter -> adapter.supports(paymentFlow, paymentMethod)).findFirst()
            .orElseThrow(() -> MidtransApiClient.providerError("The selected Midtrans payment flow is not supported"))
            .create(command);
    }

    @Override
    public Optional<TransactionStatus> status(UUID orderId) {
        var response = client.statusResponse(orderId);
        if (response.statusCode() != 200 && response.statusCode() != 404) {
            throw MidtransApiClient.providerError("Midtrans transaction status is temporarily unavailable");
        }

        JsonNode body = client.readBody(response);
        String code = MidtransApiClient.field(body, "status_code");
        if ((response.statusCode() == 404 && code == null) || "404".equals(code)) {
            return Optional.empty();
        }
        String id = MidtransApiClient.field(body, "order_id");
        String transaction = MidtransApiClient.field(body, "transaction_id");
        String status = MidtransApiClient.field(body, "transaction_status");
        String amount = MidtransApiClient.field(body, "gross_amount");
        String fraud = MidtransApiClient.field(body, "fraud_status");
        if (!orderId.toString().equals(id) || transaction == null || transaction.length() > 80
                || status == null || status.length() > 48 || code == null || !code.matches("[1-5][0-9]{2}")
                || amount == null || (fraud != null && fraud.length() > 32)) {
            throw MidtransApiClient.providerError("Midtrans returned an incomplete transaction status");
        }
        try {
            return Optional.of(new TransactionStatus(id, transaction, new BigDecimal(amount),
                MidtransApiClient.field(body, "currency"), status, code, fraud,
                MidtransApiClient.field(body, "payment_type")));
        } catch (NumberFormatException e) {
            throw MidtransApiClient.providerError("Midtrans returned an invalid transaction amount");
        }
    }

    @Override
    public boolean verify(MidtransNotification notification) {
        return client.verify(notification);
    }

    @Override
    public QrCodeAsset qrCode(String providerUrl) {
        return client.qrCode(providerUrl);
    }
}
