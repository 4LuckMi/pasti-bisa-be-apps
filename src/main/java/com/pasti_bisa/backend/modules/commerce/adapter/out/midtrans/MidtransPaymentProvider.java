package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.commerce.application.PaymentProvider;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.MidtransNotification;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Component
public class MidtransPaymentProvider implements PaymentProvider {
    private final JsonMapper json;private final HttpClient http=HttpClient.newBuilder().build();private final boolean enabled;
    private final String serverKey,snapUrl;
    public MidtransPaymentProvider(JsonMapper json,@Value("${pastisiap.payment.midtrans.enabled:false}") boolean enabled,
            @Value("${pastisiap.payment.midtrans.server-key:}") String serverKey,
            @Value("${pastisiap.payment.midtrans.snap-url:https://app.sandbox.midtrans.com/snap/v1/transactions}") String snapUrl){this.json=json;this.enabled=enabled;this.serverKey=serverKey;this.snapUrl=snapUrl;}
    @Override public boolean configured(){return enabled&&!serverKey.isBlank()&&!snapUrl.isBlank();}
    @Override public CheckoutResult create(UUID orderId,long amount,String currency,String email,String itemName,Instant expiresAt){
        if(!configured())throw new BusinessException(503,"PAYMENT_PROVIDER_NOT_CONFIGURED","Midtrans configuration is not installed yet");
        try{
            var payload=Map.of("transaction_details",Map.of("order_id",orderId.toString(),"gross_amount",amount),"customer_details",Map.of("email",email),
                "item_details",List.of(Map.of("id",orderId.toString(),"price",amount,"quantity",1,"name",itemName)),"expiry",Map.of("unit","hour","duration",24));
            String auth=Base64.getEncoder().encodeToString((serverKey+":").getBytes(StandardCharsets.UTF_8));
            var request=HttpRequest.newBuilder(URI.create(snapUrl)).header("Authorization","Basic "+auth).header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
            var response=http.send(request,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()/100!=2)throw new BusinessException(502,"PAYMENT_PROVIDER_ERROR","Midtrans rejected checkout creation");
            var body=json.readTree(response.body());return new CheckoutResult(orderId.toString(),body.get("token").asString(),body.get("redirect_url").asString());
        }catch(BusinessException e){throw e;}catch(Exception e){throw new BusinessException(502,"PAYMENT_PROVIDER_ERROR","Midtrans checkout is temporarily unavailable");}
    }
    @Override public boolean verify(MidtransNotification n){
        if(!configured()||n.order_id()==null||n.status_code()==null||n.gross_amount()==null||n.signature_key()==null)return false;
        try{
            String source=n.order_id()+n.status_code()+n.gross_amount()+serverKey;
            String expected=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(source.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),n.signature_key().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII));
        }catch(Exception e){return false;}
    }
}
