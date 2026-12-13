package com.pasti_bisa.backend.modules.operations.adapter.in.worker;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.pasti_bisa.backend.modules.commerce.application.CommerceService;

@Component
@ConditionalOnProperty(name = "pastisiap.worker.enabled", havingValue = "true")
public class PaymentReconciliationWorker {
    private final CommerceService commerce;

    public PaymentReconciliationWorker(CommerceService commerce) {
        this.commerce = commerce;
    }

    @Scheduled(fixedDelayString = "${pastisiap.payment.midtrans.reconcile-interval:PT5S}")
    public void reconcile() {
        commerce.reconcilePendingPayments();
    }
}
