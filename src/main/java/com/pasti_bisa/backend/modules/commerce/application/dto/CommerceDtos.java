package com.pasti_bisa.backend.modules.commerce.application.dto;

import java.time.Instant;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import jakarta.validation.constraints.NotNull;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentFlow;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentMethod;
import com.pasti_bisa.backend.modules.commerce.domain.PaymentPresentationType;

public final class CommerceDtos {
    private CommerceDtos() {}
    public record CheckoutRequest(@NotNull UUID planId,PaymentMethod paymentMethod,@Size(max=40) String voucherCode) {}
    public record CheckoutSession(UUID id,String status,UUID planId,String planCode,String planName,int planMonths,PaymentMethod paymentMethod,
            PaymentFlow paymentFlow,long amountMinor,String currency,String provider,String providerReference,
            String snapToken,String redirectUrl,Instant expiresAt,PaymentPresentation presentation,Instant createdAt,VoucherDiscount voucher) {}
    public record VoucherDiscount(String code,long originalAmountMinor,long discountMinor) {}
    public record AccessGrant(Instant startsAt,Instant endsAt) {}
    public record PaymentStatus(UUID id,String status,String provider,String providerReference,long amountMinor,String currency,
            Instant updatedAt,AccessGrant accessGrant) {}
    public record PaymentMethodItem(PaymentMethod code,String displayName,String category,boolean enabled,PaymentFlow paymentFlow) {}
    public record PaymentMethodsResponse(boolean selectionEnabled,List<PaymentMethodItem> items) {}
    public sealed interface PaymentPresentation permits QrCodePresentation,VirtualAccountPresentation,
            BillPaymentPresentation,EWalletPresentation {}
    public record PaymentInstruction(String title,List<String> steps) {}
    public record QrCodePresentation(PaymentPresentationType type,String imageUrl,String downloadUrl,
            List<PaymentInstruction> instructions) implements PaymentPresentation {}
    public record VirtualAccountPresentation(PaymentPresentationType type,String bank,String accountNumber,
            List<PaymentInstruction> instructions) implements PaymentPresentation {}
    public record BillPaymentPresentation(PaymentPresentationType type,String billerCode,String billKey,
            List<PaymentInstruction> instructions) implements PaymentPresentation {}
    public record EWalletPresentation(PaymentPresentationType type,String wallet,String deeplinkUrl,String fallbackUrl,
            List<PaymentInstruction> instructions) implements PaymentPresentation {}
    public record MidtransNotification(
            @NotBlank @Pattern(regexp="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[1-5][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}") String order_id,
            @Size(max=80) String transaction_id,
            @Size(max=48) @Pattern(regexp="[a-z_]{1,48}") String transaction_status,
            @NotBlank @Pattern(regexp="[1-5][0-9]{2}") String status_code,
            @NotBlank @Pattern(regexp="[0-9]{1,12}(\\.[0-9]{1,2})?") String gross_amount,
            @NotBlank @Pattern(regexp="[0-9a-fA-F]{128}") String signature_key,
            @Size(max=32) @Pattern(regexp="[a-z_]{1,32}") String fraud_status) {}
    public record WebhookResponse(boolean accepted,boolean verified,String orderStatus) {}
}
