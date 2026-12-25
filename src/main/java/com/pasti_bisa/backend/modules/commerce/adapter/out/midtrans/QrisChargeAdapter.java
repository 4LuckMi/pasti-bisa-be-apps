package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.ProviderPresentation;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentPresentationType;

@Component
class QrisChargeAdapter extends AbstractCoreChargeAdapter {
    QrisChargeAdapter(MidtransApiClient client) {
        super(client);
    }

    @Override
    public boolean supports(PaymentFlow flow, PaymentMethod method) {
        return PaymentFlow.CORE_API == flow && PaymentMethod.QRIS == method;
    }

    @Override
    protected void addPaymentDetails(Map<String, Object> payload, CheckoutCommand command) {
        payload.put("payment_type", "qris");
    }

    @Override
    protected ProviderPresentation presentation(JsonNode body, CheckoutCommand command) {
        return new ProviderPresentation(PaymentPresentationType.QR_CODE, null, null, null, null,
            action(body, "generate-qr-code", true), null, null);
    }
}
