package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.ProviderPresentation;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentPresentationType;

@Component
class MandiriBillChargeAdapter extends AbstractCoreChargeAdapter {
    MandiriBillChargeAdapter(MidtransApiClient client) {
        super(client);
    }

    @Override
    public boolean supports(PaymentFlow flow, PaymentMethod method) {
        return PaymentFlow.CORE_API == flow && PaymentMethod.MANDIRI_BILL == method;
    }

    @Override
    protected void addPaymentDetails(Map<String, Object> payload, CheckoutCommand command) {
        payload.put("payment_type", "echannel");
        payload.put("echannel", Map.of("bill_info1", "Payment for", "bill_info2", command.itemName()));
    }

    @Override
    protected ProviderPresentation presentation(JsonNode body, CheckoutCommand command) {
        String billerCode = required(body, "biller_code", 32);
        String billKey = required(body, "bill_key", 64);
        if (!billerCode.matches("[0-9]+") || !billKey.matches("[0-9]+")) {
            throw MidtransApiClient.providerError("Midtrans returned invalid Mandiri bill details");
        }
        return new ProviderPresentation(PaymentPresentationType.BILL_PAYMENT, null, null, billerCode, billKey,
            null, null, null);
    }
}
