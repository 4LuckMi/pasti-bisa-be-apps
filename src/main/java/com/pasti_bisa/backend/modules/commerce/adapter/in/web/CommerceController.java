package com.pasti_bisa.backend.modules.commerce.adapter.in.web;

import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.commerce.application.CommerceService;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.*;

@RestController
@RequestMapping("/api/v1")
public class CommerceController {
    private final CommerceService service;
    public CommerceController(CommerceService service){this.service=service;}
    @PostMapping("/checkout-sessions") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('CUSTOMER')")
    public CheckoutSession create(Authentication authentication,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody CheckoutRequest request){return service.checkout(authentication.getName(),request,key);}
    @GetMapping("/payment-methods") @PreAuthorize("hasRole('CUSTOMER')")
    public PaymentMethodsResponse paymentMethods(){return service.paymentMethods();}
    @GetMapping("/checkout-sessions/{id}") @PreAuthorize("hasRole('CUSTOMER')")
    public CheckoutSession checkout(Authentication authentication,@PathVariable UUID id){return service.checkout(authentication.getName(),id);}
    @GetMapping("/checkout-sessions/{id}/qr") @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<byte[]> qr(Authentication authentication,@PathVariable UUID id,
            @RequestParam(defaultValue="false") boolean download){
        var asset=service.qrCode(authentication.getName(),id);
        var response=ResponseEntity.ok().contentType(MediaType.parseMediaType(asset.contentType()));
        if(download){response.header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename("payment-qr.png").build().toString());}
        return response.body(asset.content());
    }
    @GetMapping("/payments/{id}") @PreAuthorize("hasRole('CUSTOMER')")
    public PaymentStatus payment(Authentication authentication,@PathVariable UUID id){return service.payment(authentication.getName(),id);}
    @PostMapping("/payments/{id}/refresh") @PreAuthorize("hasRole('CUSTOMER')")
    public PaymentStatus refreshPayment(Authentication authentication,@PathVariable UUID id){return service.refreshPayment(authentication.getName(),id);}
    @PostMapping("/payments/webhooks/midtrans")
    public WebhookResponse webhook(@Valid @RequestBody MidtransNotification notification){return service.webhook(notification);}
}
