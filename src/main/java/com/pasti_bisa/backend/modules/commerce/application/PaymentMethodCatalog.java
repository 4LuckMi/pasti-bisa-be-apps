package com.pasti_bisa.backend.modules.commerce.application;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.PaymentMethodItem;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.PaymentMethodsResponse;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Component
public class PaymentMethodCatalog {
    private final boolean selectionEnabled;
    private final Set<PaymentMethod> allowedMethods;
    private final boolean coreApiEnabled;
    private final Set<PaymentMethod> coreApiMethods;

    public PaymentMethodCatalog(
            @Value("${pastisiap.payment.method-selection.enabled:false}") boolean selectionEnabled,
            @Value("${pastisiap.payment.midtrans.allowed-methods:}") String allowedMethods,
            @Value("${pastisiap.payment.core-api.enabled:false}") boolean coreApiEnabled,
            @Value("${pastisiap.payment.midtrans.core-methods:}") String coreApiMethods) {
        this.selectionEnabled = selectionEnabled;
        this.allowedMethods = parse(allowedMethods);
        this.coreApiEnabled = coreApiEnabled;
        this.coreApiMethods = parse(coreApiMethods);
        if (this.coreApiMethods.contains(PaymentMethod.CREDIT_CARD)) {
            throw new IllegalStateException("CREDIT_CARD must remain on SNAP_REDIRECT");
        }
    }

    public PaymentMethod select(PaymentMethod requested) {
        if (!selectionEnabled) {
            return null;
        }
        if (requested == null) {
            throw new BusinessException(400, "PAYMENT_METHOD_REQUIRED", "Select a payment method");
        }
        if (!allowedMethods.contains(requested)) {
            throw new BusinessException(422, "PAYMENT_METHOD_NOT_AVAILABLE", "The selected payment method is not available");
        }
        return requested;
    }

    public PaymentMethodsResponse response() {
        List<PaymentMethodItem> items = Arrays.stream(PaymentMethod.values())
            .map(method -> new PaymentMethodItem(method, method.displayName(), method.category(),
                allowedMethods.contains(method), flow(method)))
            .toList();
        return new PaymentMethodsResponse(selectionEnabled, items);
    }

    public PaymentFlow flow(PaymentMethod method) {
        return method != null && coreApiEnabled && coreApiMethods.contains(method)
            ? PaymentFlow.CORE_API : PaymentFlow.SNAP_REDIRECT;
    }

    private static Set<PaymentMethod> parse(String configured) {
        var methods = EnumSet.noneOf(PaymentMethod.class);
        if (configured == null || configured.isBlank()) {
            return methods;
        }
        for (String value : configured.split(",")) {
            String normalized = value.strip().toUpperCase(Locale.ROOT);
            if (normalized.isEmpty()) {
                continue;
            }
            try {
                methods.add(PaymentMethod.valueOf(normalized));
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("Unknown MIDTRANS_ALLOWED_PAYMENT_METHODS value: " + value.strip(), e);
            }
        }
        return methods;
    }
}
