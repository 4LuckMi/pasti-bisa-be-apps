package com.pasti_bisa.backend.modules.commerce.adapter.out.persistence;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.commerce.application.*;
import com.pasti_bisa.backend.modules.commerce.application.dto.CommerceDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Repository
public class JdbcCommerceRepository implements CommerceRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public JdbcCommerceRepository(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
    private MapSqlParameterSource p(String key,Object value){return new MapSqlParameterSource(key,value);}
    private static Instant time(ResultSet r,String key)throws SQLException{var value=r.getObject(key,OffsetDateTime.class);return value==null?null:value.toInstant();}
    private static final String ORDER_SELECT="""
        SELECT o.*,p.name AS plan_name,u.email_canonical FROM purchase_order o JOIN plan p ON p.id=o.plan_id JOIN app_user u ON u.id=o.user_id
        """;
    private CheckoutSession session(ResultSet r,int row)throws SQLException{return new CheckoutSession(r.getObject("id",UUID.class),r.getString("status"),r.getObject("plan_id",UUID.class),r.getString("plan_code_snapshot"),r.getLong("amount_minor"),r.getString("currency"),r.getString("provider"),r.getString("provider_transaction_id"),r.getString("checkout_token"),r.getString("checkout_redirect_url"),time(r,"expires_at"),time(r,"created_at"));}
    @Override public CheckoutDraft prepare(String email,UUID planId,String key,String hash,Instant now,Instant expiresAt){
        var prior=jdbc.query(ORDER_SELECT+" WHERE u.email_canonical=:email AND o.idempotency_key=:key",p("email",email).addValue("key",key),(r,n)->new Object[]{session(r,n),r.getString("email_canonical"),r.getString("plan_name"),r.getString("request_hash")});
        if(!prior.isEmpty()){
            if(!hash.equals(prior.getFirst()[3]))throw new BusinessException(409,"IDEMPOTENCY_CONFLICT","Key was used for another checkout request");
            return new CheckoutDraft((CheckoutSession)prior.getFirst()[0],(String)prior.getFirst()[1],(String)prior.getFirst()[2],true);
        }
        var plan=jdbc.query("SELECT id,code,name,months,amount_minor,currency,benefits FROM plan WHERE id=:id AND active",p("id",planId),(r,n)->new Object[]{r.getString("code"),r.getString("name"),r.getInt("months"),r.getLong("amount_minor"),r.getString("currency"),r.getString("benefits")}).stream().findFirst()
            .orElseThrow(()->new BusinessException(404,"PLAN_NOT_FOUND","Plan is not available"));
        UUID id=UUID.randomUUID();var params=p("id",id).addValue("email",email).addValue("plan",planId).addValue("code",plan[0]).addValue("months",plan[2]).addValue("amount",plan[3]).addValue("currency",plan[4]).addValue("benefits",plan[5]).addValue("key",key).addValue("hash",hash).addValue("expires",expiresAt.atOffset(ZoneOffset.UTC));
        jdbc.update("""
            INSERT INTO purchase_order(id,user_id,plan_id,amount_minor,currency,status,idempotency_key,plan_code_snapshot,months_snapshot,benefits_snapshot,provider,expires_at,request_hash)
            VALUES(:id,(SELECT id FROM app_user WHERE email_canonical=:email),:plan,:amount,:currency,'PENDING',:key,:code,:months,:benefits::jsonb,'MIDTRANS',:expires,:hash)
            """,params);
        return new CheckoutDraft(checkout(email,id),email,(String)plan[1],false);
    }
    @Override public CheckoutSession attachProvider(UUID id,PaymentProvider.CheckoutResult result){
        jdbc.update("UPDATE purchase_order SET provider_transaction_id=:reference,provider_order_id=:reference,checkout_token=:token,checkout_redirect_url=:url,last_status_at=now(),updated_at=now(),revision=revision+1 WHERE id=:id",
            p("id",id).addValue("reference",result.reference()).addValue("token",result.token()).addValue("url",result.redirectUrl()));
        return jdbc.queryForObject(ORDER_SELECT+" WHERE o.id=:id",p("id",id),this::session);
    }
    @Override public CheckoutSession checkout(String email,UUID id){return jdbc.queryForObject(ORDER_SELECT+" WHERE o.id=:id AND u.email_canonical=:email",p("id",id).addValue("email",email),this::session);}
    @Override public PaymentStatus payment(String email,UUID id){return jdbc.queryForObject(ORDER_SELECT+" WHERE o.id=:id AND u.email_canonical=:email",p("id",id).addValue("email",email),(r,n)->new PaymentStatus(r.getObject("id",UUID.class),r.getString("status"),r.getString("provider"),r.getString("provider_transaction_id"),r.getLong("amount_minor"),r.getString("currency"),time(r,"updated_at")));}
    @Override public WebhookResponse process(MidtransNotification n,boolean verified,Instant now){
        UUID orderId;try{orderId=UUID.fromString(n.order_id());}catch(Exception e){return new WebhookResponse(false,verified,"UNKNOWN");}
        var order=jdbc.query(ORDER_SELECT+" WHERE o.id=:id FOR UPDATE",p("id",orderId),(r,row)->new Object[]{r.getObject("user_id",UUID.class),r.getLong("amount_minor"),r.getString("status"),r.getInt("months_snapshot")});
        if(order.isEmpty())return new WebhookResponse(false,verified,"UNKNOWN");var current=order.getFirst();
        String providerEvent=(n.transaction_id()==null?orderId.toString():n.transaction_id())+":"+String.valueOf(n.transaction_status());
        BigDecimal gross;try{gross=new BigDecimal(n.gross_amount());}catch(Exception e){gross=BigDecimal.valueOf(-1);}
        boolean amountMatches=gross.compareTo(BigDecimal.valueOf((long)current[1]))==0;
        int inserted=jdbc.update("""
            INSERT INTO payment_event(id,provider,provider_event_id,order_id,amount_minor,verified,signature_status,payload_redacted,transaction_status,status_code,fraud_status,processed_at)
            VALUES(:event,'MIDTRANS',:providerEvent,:order,:amount,:verified,:signature,'{}',:status,:statusCode,:fraud,:processed)
            ON CONFLICT(provider,provider_event_id) DO NOTHING
            """,p("event",UUID.randomUUID()).addValue("providerEvent",providerEvent).addValue("order",orderId).addValue("amount",gross.longValue()).addValue("verified",verified&&amountMatches)
                .addValue("signature",verified?"VERIFIED":"INVALID").addValue("status",n.transaction_status()).addValue("statusCode",n.status_code()).addValue("fraud",n.fraud_status()).addValue("processed",now.atOffset(ZoneOffset.UTC)));
        if(inserted==0)return new WebhookResponse(true,verified,(String)current[2]);
        boolean paid=verified&&amountMatches&&("settlement".equals(n.transaction_status())||("capture".equals(n.transaction_status())&&!"challenge".equals(n.fraud_status())));
        String next=paid?"PAID":switch(String.valueOf(n.transaction_status())){case "expire"->"EXPIRED";case "cancel"->"CANCELLED";case "deny"->"FAILED";default->(String)current[2];};
        if("PAID".equals(current[2]))next="PAID";
        jdbc.update("UPDATE purchase_order SET status=:status,provider_status=:providerStatus,last_status_at=:at,updated_at=now(),revision=revision+1 WHERE id=:id",p("id",orderId).addValue("status",next).addValue("providerStatus",n.transaction_status()).addValue("at",now.atOffset(ZoneOffset.UTC)));
        if("PAID".equals(next))activate(orderId,(UUID)current[0],(int)current[3],now);
        return new WebhookResponse(true,verified&&amountMatches,next);
    }
    private void activate(UUID orderId,UUID userId,int months,Instant now){
        if(Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM entitlement_grant WHERE order_id=:id)",p("id",orderId),Boolean.class)))return;
        Instant latest=jdbc.query("SELECT max(ends_at) AS latest FROM subscription WHERE user_id=:id AND status='ACTIVE'",p("id",userId),(r,n)->time(r,"latest")).getFirst();
        Instant start=latest!=null&&latest.isAfter(now)?latest:now;Instant end=start.atZone(ZoneOffset.UTC).plusMonths(months).toInstant();UUID subscription=UUID.randomUUID();
        var params=p("subscription",subscription).addValue("user",userId).addValue("start",start.atOffset(ZoneOffset.UTC)).addValue("end",end.atOffset(ZoneOffset.UTC)).addValue("order",orderId).addValue("grant",UUID.randomUUID());
        jdbc.update("INSERT INTO subscription(id,user_id,starts_at,ends_at,status) VALUES(:subscription,:user,:start,:end,'ACTIVE')",params);
        jdbc.update("INSERT INTO entitlement_grant(id,user_id,order_id,subscription_id,starts_at,ends_at) VALUES(:grant,:user,:order,:subscription,:start,:end)",params);
    }
}
