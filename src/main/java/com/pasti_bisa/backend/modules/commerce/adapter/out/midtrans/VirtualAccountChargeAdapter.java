package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.ProviderPresentation;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentPresentationType;

@Component
class VirtualAccountChargeAdapter extends AbstractCoreChargeAdapter {
    VirtualAccountChargeAdapter(MidtransApiClient client) {
        super(client);
    }

    @Override
    public boolean supports(PaymentFlow flow, PaymentMethod method) {
        return PaymentFlow.CORE_API == flow && (PaymentMethod.BCA_VA == method || PaymentMethod.BNI_VA == method
            || PaymentMethod.BRI_VA == method);
    }

    @Override
    protected void addPaymentDetails(Map<String, Object> payload, CheckoutCommand command) {
        payload.put("payment_type", "bank_transfer");
        payload.put("bank_transfer", Map.of("bank", bank(command.paymentMethod()).toLowerCase(Locale.ROOT)));
    }

    @Override
    protected ProviderPresentation presentation(JsonNode body, CheckoutCommand command) {
        String expectedBank = bank(command.paymentMethod());
        JsonNode selected = null;
        for (JsonNode va : body.path("va_numbers")) {
            if (expectedBank.equalsIgnoreCase(va.path("bank").asString())) {
                selected = va;
                break;
            }
            if (selected == null) {
                selected = va;
            }
        }
        if (selected == null) {
            throw MidtransApiClient.providerError("Midtrans returned no virtual account number");
        }
        String accountNumber = MidtransApiClient.field(selected, "va_number");
        if (accountNumber == null || accountNumber.length() > 64 || !accountNumber.matches("[0-9]+")) {
            throw MidtransApiClient.providerError("Midtrans returned an invalid virtual account number");
        }
        return new ProviderPresentation(PaymentPresentationType.VIRTUAL_ACCOUNT, expectedBank, accountNumber,
            null, null, null, null, null);
    }

    private static String bank(PaymentMethod method) {
        return switch (method) {
            case BCA_VA -> "BCA";
            case BNI_VA -> "BNI";
            case BRI_VA -> "BRI";
            default -> throw new IllegalArgumentException("Not a virtual account method: " + method);
        };
    }
}
