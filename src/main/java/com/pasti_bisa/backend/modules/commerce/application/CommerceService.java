package com.pasti_bisa.backend.modules.commerce.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Service
public class CommerceService {
    private final CommerceRepository repository;private final PaymentProvider provider;private final Clock clock;
    public CommerceService(CommerceRepository repository,PaymentProvider provider,Clock clock){this.repository=repository;this.provider=provider;this.clock=clock;}
    @Transactional public CheckoutSession checkout(String email,CheckoutRequest request,String key){
        if(key==null||!key.matches("[A-Za-z0-9._:-]{8,128}"))throw new BusinessException(400,"IDEMPOTENCY_KEY_REQUIRED","Send an Idempotency-Key with 8 to 128 safe characters");
        if(!provider.configured())throw new BusinessException(503,"PAYMENT_PROVIDER_NOT_CONFIGURED","Midtrans configuration is not installed yet");
        Instant now=clock.instant(),expires=now.plus(Duration.ofHours(24));String hash=hash(request.planId().toString());
        var draft=repository.prepare(email,request.planId(),key,hash,now,expires);if(draft.replay())return draft.session();
        return repository.attachProvider(draft.session().id(),provider.create(draft.session().id(),draft.session().amountMinor(),draft.session().currency(),draft.customerEmail(),draft.planName(),expires));
    }
    public CheckoutSession checkout(String email,UUID id){return repository.checkout(email,id);}
    public PaymentStatus payment(String email,UUID id){return repository.payment(email,id);}
    @Transactional public WebhookResponse webhook(MidtransNotification notification){boolean verified=provider.verify(notification);return repository.process(notification,verified,clock.instant());}
    private static String hash(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
