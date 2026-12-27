package com.pasti_bisa.backend.modules.commerce.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider.QrCodeAsset;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.*;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;
import com.pasti_bisa.backend.modules.commerce.domain.VoucherCode;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Service
public class CommerceService {
    private static final Logger log = LoggerFactory.getLogger(CommerceService.class);
    private final CommerceRepository repository;
    private final PaymentProvider provider;
    private final PaymentMethodCatalog paymentMethods;
    private final Clock clock;

    public CommerceService(CommerceRepository repository, PaymentProvider provider, PaymentMethodCatalog paymentMethods, Clock clock) {
        this.repository = repository;
        this.provider = provider;
        this.paymentMethods = paymentMethods;
        this.clock = clock;
    }

    public CheckoutSession checkout(String email, CheckoutRequest request, String key) {
        if (key == null || !key.matches("[A-Za-z0-9._:-]{8,128}")) {
            throw new BusinessException(400, "IDEMPOTENCY_KEY_REQUIRED", "Send an Idempotency-Key with 8 to 128 safe characters");
        }
        if (!provider.configured()) {
            throw new BusinessException(503, "PAYMENT_PROVIDER_NOT_CONFIGURED", "Midtrans is not configured");
        }

        PaymentMethod paymentMethod = paymentMethods.select(request.paymentMethod());
        PaymentFlow paymentFlow = paymentMethods.flow(paymentMethod);
        String voucherCode = request.voucherCode() == null ? null : VoucherCode.normalize(request.voucherCode());
        var now = clock.instant();
        var draft = repository.prepare(email, request.planId(), paymentMethod, paymentFlow, key,
            hash(request.planId(), paymentMethod, voucherCode), voucherCode, now, now.plus(Duration.ofHours(24)));
        var session = draft.session();
        if (!requiresCheckout(session, now)) {
            return session;
        }

        var claim = repository.claimCheckout(session.id(), now);
        if (claim.isEmpty()) {
            var latest = repository.checkout(email, session.id());
            if (!requiresCheckout(latest, now)) {
                return latest;
            }
            throw new BusinessException(409, "CHECKOUT_IN_PROGRESS", "Retry checkout with the same Idempotency-Key");
        }

        try {
            var result = provider.create(session.id(), session.amountMinor(), draft.customerEmail(), draft.planName(),
                session.paymentMethod(), session.paymentFlow(), session.expiresAt());
            return repository.attachProvider(session.id(), claim.get(), result);
        } catch (RuntimeException e) {
            repository.releaseCheckoutClaim(session.id(), claim.get());
            throw e;
        }
    }

    public PaymentMethodsResponse paymentMethods() {
        return paymentMethods.response();
    }

    private static boolean requiresCheckout(CheckoutSession session, Instant now) {
        if (!"PENDING".equals(session.status()) || session.expiresAt() == null || !session.expiresAt().isAfter(now)) {
            return false;
        }
        return session.paymentFlow() == PaymentFlow.CORE_API
            ? session.presentation() == null : session.redirectUrl() == null;
    }

    public CheckoutSession checkout(String email, UUID id) {
        return repository.checkout(email, id);
    }

    public PaymentStatus payment(String email, UUID id) {
        return observePayment(repository.payment(email, id));
    }

    public PaymentStatus refreshPayment(String email, UUID id) {
        var current = repository.payment(email, id);
        if (!"PENDING".equals(current.status())) {
            return observePayment(current);
        }
        var now = clock.instant();
        var claim = repository.claimPaymentRefresh(email, id, now);
        if (claim.isEmpty()) {
            return observePayment(repository.payment(email, id));
        }
        try {
            provider.status(id).ifPresent(status -> repository.process(id, status, clock.instant()));
            return observePayment(repository.payment(email, id));
        } finally {
            repository.completePaymentRefresh(id, claim.get(), clock.instant().plusSeconds(5));
        }
    }

    private PaymentStatus observePayment(PaymentStatus payment) {
        if ("PAID".equals(payment.status()) && payment.accessGrant() == null) {
            log.error("Paid order {} has no entitlement grant", payment.id());
        }
        return payment;
    }

    public QrCodeAsset qrCode(String email, UUID id) {
        return provider.qrCode(repository.qrActionUrl(email, id));
    }

    public WebhookResponse webhook(MidtransNotification notification) {
        if (!provider.verify(notification)) {
            return new WebhookResponse(false, false, "UNKNOWN");
        }

        UUID id;
        try {
            id = UUID.fromString(notification.order_id());
        } catch (IllegalArgumentException e) {
            return new WebhookResponse(false, false, "UNKNOWN");
        }
        if (!id.toString().equals(notification.order_id()) || !repository.isMidtransOrder(id)) {
            return new WebhookResponse(false, false, "UNKNOWN");
        }

        return provider.status(id)
            .map(status -> repository.process(id, status, clock.instant()))
            .orElseThrow(() -> new BusinessException(502, "PAYMENT_STATUS_UNAVAILABLE", "Midtrans transaction status is not available yet"));
    }

    public void reconcilePendingPayments() {
        if (!provider.configured()) {
            return;
        }
        for (UUID id : repository.claimPendingPayments(clock.instant())) {
            try {
                var status = provider.status(id);
                var now = clock.instant();
                if (status.isPresent()) {
                    repository.process(id, status.get(), now);
                } else {
                    repository.expireUnstartedOrder(id, now);
                }
            } catch (RuntimeException e) {
                log.warn("Midtrans reconciliation failed for order {}", id, e);
            }
        }
    }

    private static String hash(UUID planId, PaymentMethod paymentMethod, String voucherCode) {
        try {
            String input = paymentMethod == null ? planId.toString() : planId + "\n" + paymentMethod.name();
            if (voucherCode != null) {
                input += "\nvoucher:" + voucherCode;
            }
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
