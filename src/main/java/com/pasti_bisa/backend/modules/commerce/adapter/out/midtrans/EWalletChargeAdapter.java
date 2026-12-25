package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.ProviderPresentation;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentPresentationType;

@Component
class EWalletChargeAdapter extends AbstractCoreChargeAdapter {
    EWalletChargeAdapter(MidtransApiClient client) {
        super(client);
    }

    @Override
    public boolean supports(PaymentFlow flow, PaymentMethod method) {
        return PaymentFlow.CORE_API == flow && (PaymentMethod.GOPAY == method || PaymentMethod.SHOPEEPAY == method);
    }

    @Override
    protected void addPaymentDetails(Map<String, Object> payload, CheckoutCommand command) {
        String paymentType = command.paymentMethod() == PaymentMethod.GOPAY ? "gopay" : "shopeepay";
        payload.put("payment_type", paymentType);
        var details = new LinkedHashMap<String, Object>();
        if (command.paymentMethod() == PaymentMethod.GOPAY) {
            details.put("enable_callback", !client.finishRedirectUrl().isBlank());
        }
        if (!client.finishRedirectUrl().isBlank()) {
            details.put("callback_url", client.finishRedirectUrl());
        }
        payload.put(paymentType, details);
    }

    @Override
    protected ProviderPresentation presentation(JsonNode body, CheckoutCommand command) {
        String deeplink = action(body, "deeplink-redirect", false);
        String fallback = action(body, "generate-qr-code", false);
        if (deeplink == null && fallback == null) {
            throw MidtransApiClient.providerError("Midtrans returned no e-wallet action");
        }
        return new ProviderPresentation(PaymentPresentationType.E_WALLET, null, null, null, null, null,
            deeplink, fallback);
    }
}
