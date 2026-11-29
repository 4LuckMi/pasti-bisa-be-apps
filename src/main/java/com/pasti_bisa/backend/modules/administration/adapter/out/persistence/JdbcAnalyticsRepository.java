package com.pasti_bisa.backend.modules.administration.adapter.out.persistence;

import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.administration.application.AnalyticsRepository;
import com.pasti_bisa.backend.modules.administration.application.dto.AnalyticsDtos.*;
import com.pasti_bisa.backend.shared.web.*;

@Repository
public class JdbcAnalyticsRepository implements AnalyticsRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public JdbcAnalyticsRepository(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
    private static MapSqlParameterSource range(Instant from,Instant to){return new MapSqlParameterSource("from",from.atOffset(ZoneOffset.UTC)).addValue("to",to.atOffset(ZoneOffset.UTC));}
    private static Instant time(ResultSet r,String key)throws SQLException{var value=r.getObject(key,OffsetDateTime.class);return value==null?null:value.toInstant();}
    private static int exponent(String currency){return switch(currency.toUpperCase(Locale.ROOT)){case "IDR","JPY","KRW"->0;default->2;};}
    private static String bucket(String alias){return "to_char(date_trunc(:unit,"+alias+" AT TIME ZONE :timezone),:format)";}

    @Override public AnalyticsOverview overview(AnalyticsQuery q,Instant generatedAt){
        var p=range(q.from(),q.to()).addValue("unit",q.granularity().equals("WEEK")?"week":"day").addValue("format",q.granularity().equals("WEEK")?"IYYY-\"W\"IW":"YYYY-MM-DD").addValue("timezone",q.timezone());
        var registrations=counts("SELECT "+bucket("created_at")+" period,count(*) total FROM app_user WHERE created_at>=:from AND created_at<:to GROUP BY period",p);
        var created=counts("SELECT "+bucket("created_at")+" period,count(*) total FROM purchase_order WHERE created_at>=:from AND created_at<:to GROUP BY period",p);
        var paid=counts("SELECT "+bucket("updated_at")+" period,count(*) total FROM purchase_order WHERE status='PAID' AND updated_at>=:from AND updated_at<:to GROUP BY period",p);
        Map<String,List<Money>> revenue=new HashMap<>();
        jdbc.query("SELECT "+bucket("updated_at")+" period,currency,sum(amount_minor) amount FROM purchase_order WHERE status='PAID' AND updated_at>=:from AND updated_at<:to GROUP BY period,currency",p,r->{String period=r.getString("period"),currency=r.getString("currency");revenue.computeIfAbsent(period,k->new ArrayList<>()).add(new Money(currency,r.getLong("amount"),exponent(currency)));});
        var periods=new TreeSet<String>();periods.addAll(registrations.keySet());periods.addAll(created.keySet());periods.addAll(paid.keySet());periods.addAll(revenue.keySet());
        var series=periods.stream().map(period->new AnalyticsPeriod(period,registrations.getOrDefault(period,0L),created.getOrDefault(period,0L),paid.getOrDefault(period,0L),revenue.getOrDefault(period,List.of()))).toList();
        long registered=count("SELECT count(*) FROM app_user WHERE created_at>=:from AND created_at<:to",p),orders=count("SELECT count(*) FROM purchase_order WHERE created_at>=:from AND created_at<:to",p),paidOrders=count("SELECT count(*) FROM purchase_order WHERE status='PAID' AND updated_at>=:from AND updated_at<:to",p);
        var distribution=jdbc.query("SELECT currency,amount_minor,count(*) paid_orders FROM purchase_order WHERE status='PAID' AND updated_at>=:from AND updated_at<:to GROUP BY currency,amount_minor ORDER BY currency,amount_minor",p,(r,n)->new AmountDistribution(r.getString("currency"),r.getLong("amount_minor"),exponent(r.getString("currency")),r.getLong("paid_orders")));
        return new AnalyticsOverview(generatedAt,q.from(),q.to(),q.timezone(),series,new AnalyticsFunnel(registered,orders,paidOrders),distribution);
    }
    private Map<String,Long> counts(String sql,MapSqlParameterSource p){var result=new HashMap<String,Long>();jdbc.query(sql,p,(r,n)->Map.entry(r.getString("period"),r.getLong("total"))).forEach(e->result.put(e.getKey(),e.getValue()));return result;}
    private long count(String sql,MapSqlParameterSource p){return jdbc.queryForObject(sql,p,Long.class);}

    @Override public VisitorEventAccepted ingest(String email,VisitorEventRequest request,String visitorHash,Instant now){
        var prior=jdbc.query("SELECT id,occurred_at FROM visitor_event WHERE client_event_id=:client",new MapSqlParameterSource("client",request.clientEventId()),(r,n)->new VisitorEventAccepted(r.getObject("id",UUID.class),true,time(r,"occurred_at")));
        if(!prior.isEmpty())return prior.getFirst();
        UUID id=UUID.randomUUID();
        var p=new MapSqlParameterSource("id",id).addValue("client",request.clientEventId()).addValue("visitor",visitorHash).addValue("email",email).addValue("source",request.source()).addValue("type",request.type()).addValue("path",request.path()).addValue("order",request.orderId()).addValue("occurred",request.occurredAt().atOffset(ZoneOffset.UTC));
        int inserted=jdbc.update("""
            INSERT INTO visitor_event(id,client_event_id,visitor_hash,user_id,order_id,source,event_type,path,occurred_at)
            SELECT :id,:client,:visitor,u.id,o.id,:source,:type,:path,:occurred
            FROM (SELECT 1) seed
            LEFT JOIN app_user u ON u.email_canonical=:email
            LEFT JOIN purchase_order o ON o.id=:order AND o.user_id=u.id
            WHERE :order::uuid IS NULL OR o.id IS NOT NULL
            ON CONFLICT(client_event_id) DO NOTHING
            """,p);
        if(inserted==0){
            var replay=jdbc.query("SELECT id,occurred_at FROM visitor_event WHERE client_event_id=:client",p,(r,n)->new VisitorEventAccepted(r.getObject("id",UUID.class),true,time(r,"occurred_at")));
            if(!replay.isEmpty())return replay.getFirst();
            throw new BusinessException(400,"INVALID_ORDER_REFERENCE","orderId must belong to the authenticated user");
        }
        return new VisitorEventAccepted(id,false,request.occurredAt());
    }

    @Override public VisitorSummary summary(VisitorSummaryQuery q,Instant generatedAt){
        var p=range(q.from(),q.to()).addValue("source",q.source());
        String eventFilter="occurred_at>=:from AND occurred_at<:to AND (:source::varchar IS NULL OR source=:source)";
        var totals=jdbc.queryForObject("SELECT count(*) FILTER(WHERE event_type='ACCESS') access,count(DISTINCT visitor_hash) FILTER(WHERE event_type='ACCESS') visitors,count(*) FILTER(WHERE event_type='REGISTRATION') registrations,count(*) FILTER(WHERE event_type='CHECKOUT') checkouts,count(*) FILTER(WHERE event_type='EXAM_SESSION') exams,count(DISTINCT coalesce(user_id::text,visitor_hash)) FILTER(WHERE event_type='EXAM_SESSION') participants FROM visitor_event WHERE "+eventFilter,p,
            (r,n)->new long[]{r.getLong("access"),r.getLong("visitors"),r.getLong("registrations"),r.getLong("checkouts"),r.getLong("exams"),r.getLong("participants")});
        long paid=count("SELECT count(DISTINCT o.id) FROM purchase_order o LEFT JOIN visitor_event v ON v.order_id=o.id AND v.event_type='CHECKOUT' WHERE o.status='PAID' AND o.updated_at>=:from AND o.updated_at<:to AND (:source::varchar IS NULL OR v.source=:source)",p);
        var revenue=jdbc.query("SELECT o.currency,sum(o.amount_minor) amount FROM purchase_order o LEFT JOIN visitor_event v ON v.order_id=o.id AND v.event_type='CHECKOUT' WHERE o.status='PAID' AND o.updated_at>=:from AND o.updated_at<:to AND (:source::varchar IS NULL OR v.source=:source) GROUP BY o.currency ORDER BY o.currency",p,(r,n)->new Money(r.getString("currency"),r.getLong("amount"),exponent(r.getString("currency"))));
        var sources=jdbc.query("""
            SELECT v.source,count(*) FILTER(WHERE v.event_type='ACCESS') access,count(DISTINCT v.visitor_hash) FILTER(WHERE v.event_type='ACCESS') visitors,
              count(*) FILTER(WHERE v.event_type='REGISTRATION') registrations,count(*) FILTER(WHERE v.event_type='CHECKOUT') checkouts,
              count(DISTINCT v.order_id) FILTER(WHERE o.status='PAID') paid,count(*) FILTER(WHERE v.event_type='EXAM_SESSION') exams,
              count(DISTINCT coalesce(v.user_id::text,v.visitor_hash)) FILTER(WHERE v.event_type='EXAM_SESSION') participants
            FROM visitor_event v LEFT JOIN purchase_order o ON o.id=v.order_id
            WHERE v.occurred_at>=:from AND v.occurred_at<:to AND (:source::varchar IS NULL OR v.source=:source)
            GROUP BY v.source ORDER BY access DESC,v.source
            """,p,(r,n)->new VisitorSource(r.getString("source"),r.getLong("access"),r.getLong("visitors"),r.getLong("registrations"),r.getLong("checkouts"),r.getLong("paid"),r.getLong("exams"),r.getLong("participants")));
        return new VisitorSummary(generatedAt,q.from(),q.to(),q.timezone(),new VisitorTotals(totals[0],totals[1],totals[2],totals[3],paid,totals[4],totals[5]),revenue,sources);
    }

    @Override public PageResponse<VisitorEventItem> events(VisitorEventsQuery q){
        var p=range(q.from(),q.to()).addValue("search",q.search()).addValue("source",q.source()).addValue("type",q.type()).addValue("offset",q.offset()).addValue("limit",q.limit());
        String where=" FROM visitor_event v WHERE v.occurred_at>=:from AND v.occurred_at<:to AND (:source::varchar IS NULL OR v.source=:source) AND (:type::varchar IS NULL OR v.event_type=:type) AND (:search::varchar IS NULL OR v.path ILIKE '%'||:search||'%' OR v.source ILIKE '%'||:search||'%' OR v.event_type ILIKE '%'||:search||'%' OR left(v.visitor_hash,16) ILIKE '%'||:search||'%')";
        var items=jdbc.query("SELECT v.*"+where+" ORDER BY v.occurred_at DESC,v.id DESC LIMIT :limit OFFSET :offset",p,(r,n)->new VisitorEventItem(r.getObject("id",UUID.class),r.getString("visitor_hash").substring(0,16),time(r,"occurred_at"),r.getString("source"),r.getString("event_type"),r.getString("path")));
        return new PageResponse<>(items,jdbc.queryForObject("SELECT count(*)"+where,p,Long.class),q.offset(),q.limit());
    }

    @Override public PageResponse<UserAnalysisItem> users(UserAnalysisQuery q){
        var p=new MapSqlParameterSource("search",q.search()).addValue("status",q.status()).addValue("role",q.role()).addValue("subscription",q.subscriptionStatus()).addValue("from",q.from()==null?null:q.from().atOffset(ZoneOffset.UTC)).addValue("to",q.to()==null?null:q.to().atOffset(ZoneOffset.UTC)).addValue("offset",q.offset()).addValue("limit",q.limit());
        String from=" FROM app_user u ";
        String where="""
             WHERE (:search::varchar IS NULL OR u.email ILIKE '%'||:search||'%' OR u.display_name ILIKE '%'||:search||'%')
               AND (:status::varchar IS NULL OR u.status=:status)
               AND (:role::varchar IS NULL OR EXISTS(SELECT 1 FROM user_role ur WHERE ur.user_id=u.id AND ur.role_code=:role))
               AND (:subscription::varchar IS NULL OR EXISTS(SELECT 1 FROM subscription sx WHERE sx.user_id=u.id AND sx.status=:subscription))
               AND (:from::timestamptz IS NULL OR u.created_at>=:from) AND (:to::timestamptz IS NULL OR u.created_at<:to)
            """;
        var rows=jdbc.query("""
            SELECT u.id,u.email,u.display_name,u.user_type,u.status,u.email_verified_at,u.created_at,u.updated_at,
              coalesce((SELECT array_agg(ur.role_code ORDER BY ur.role_code) FROM user_role ur WHERE ur.user_id=u.id),ARRAY[]::varchar[]) roles,
              s.status subscription_status,s.starts_at subscription_start,s.ends_at subscription_end,p.code plan_code,p.name plan_name,
              coalesce(a.total,0) attempt_total,coalesce(a.completed,0) attempt_completed,a.average_score,coalesce(a.recent,0) attempt_recent,
              la.occurred_at activity_at,la.activity_type,la.title activity_title
            """+from+"""
            LEFT JOIN LATERAL(
              SELECT sx.* FROM subscription sx WHERE sx.user_id=u.id AND sx.status='ACTIVE' ORDER BY sx.ends_at DESC LIMIT 1
            ) s ON true
            LEFT JOIN LATERAL(
              SELECT po.plan_id FROM entitlement_grant eg JOIN purchase_order po ON po.id=eg.order_id WHERE eg.subscription_id=s.id LIMIT 1
            ) entitlement ON true
            LEFT JOIN plan p ON p.id=entitlement.plan_id
            LEFT JOIN LATERAL(
              SELECT count(*) total,count(*) FILTER(WHERE ax.status='COMPLETED') completed,
                avg((SELECT sr.total_score FROM score_run sr WHERE sr.attempt_id=ax.id ORDER BY sr.computed_at DESC LIMIT 1)) average_score,
                count(*) FILTER(WHERE ax.started_at>=now()-interval '7 days') recent
              FROM attempt ax WHERE ax.user_id=u.id
            ) a ON true
            LEFT JOIN LATERAL(
              SELECT activity.occurred_at,activity.activity_type,activity.title FROM (
                SELECT ax.started_at occurred_at,'ATTEMPT'::text activity_type,coalesce(b.title,ax.mode) title
                FROM attempt ax LEFT JOIN blueprint_version bv ON bv.id=ax.blueprint_version_id LEFT JOIN blueprint b ON b.id=bv.blueprint_id WHERE ax.user_id=u.id
                UNION ALL SELECT po.created_at,'ORDER',po.plan_code_snapshot FROM purchase_order po WHERE po.user_id=u.id
              ) activity ORDER BY activity.occurred_at DESC LIMIT 1
            ) la ON true
            """+where+"""
            ORDER BY u.created_at DESC,u.id DESC LIMIT :limit OFFSET :offset
            """,p,(r,n)->new UserAnalysisItem(r.getObject("id",UUID.class),r.getString("email"),r.getString("display_name"),r.getString("user_type"),r.getString("status"),Arrays.asList((String[])r.getArray("roles").getArray()),time(r,"email_verified_at"),time(r,"created_at"),time(r,"updated_at"),
                r.getString("subscription_status")==null?null:new ActiveSubscription(r.getString("subscription_status"),r.getString("plan_code"),r.getString("plan_name"),time(r,"subscription_start"),time(r,"subscription_end")),
                new LearningSummary(r.getLong("attempt_total"),r.getLong("attempt_completed"),r.getBigDecimal("average_score"),r.getLong("attempt_recent")),
                r.getObject("activity_at")==null?null:new LastActivity(time(r,"activity_at"),r.getString("activity_type"),r.getString("activity_title")),List.of()));
        if(!rows.isEmpty()){
            var ids=rows.stream().map(UserAnalysisItem::id).toList();var currencies=new HashMap<UUID,List<OrderCurrencySummary>>();
            jdbc.query("SELECT user_id,currency,sum(amount_minor) total,count(*) orders,count(*) FILTER(WHERE status='PAID') paid,count(*) FILTER(WHERE status='PENDING') pending FROM purchase_order WHERE user_id IN (:ids) GROUP BY user_id,currency ORDER BY currency",new MapSqlParameterSource("ids",ids),(r,n)->Map.entry(r.getObject("user_id",UUID.class),new OrderCurrencySummary(r.getString("currency"),r.getLong("total"),r.getLong("orders"),r.getLong("paid"),r.getLong("pending"),exponent(r.getString("currency"))))).forEach(e->currencies.computeIfAbsent(e.getKey(),k->new ArrayList<>()).add(e.getValue()));
            rows=rows.stream().map(x->new UserAnalysisItem(x.id(),x.email(),x.displayName(),x.userType(),x.status(),x.roles(),x.emailVerifiedAt(),x.createdAt(),x.updatedAt(),x.activeSubscription(),x.learning(),x.lastActivity(),currencies.getOrDefault(x.id(),List.of()))).toList();
        }
        return new PageResponse<>(rows,jdbc.queryForObject("SELECT count(*)"+from+where,p,Long.class),q.offset(),q.limit());
    }
}
