package com.pasti_bisa.backend.modules.administration.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.administration.application.AdminCatalogRequestRepository;

@Repository
public class JdbcAdminCatalogRequestRepository implements AdminCatalogRequestRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public JdbcAdminCatalogRequestRepository(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
    private MapSqlParameterSource params(UUID actor,String key){return new MapSqlParameterSource("actor",actor).addValue("key",key);}
    @Override public Optional<StoredRequest> lock(UUID actor,String key){
        var p=params(actor,key);
        jdbc.queryForObject("SELECT pg_advisory_xact_lock(hashtextextended(:actor::text||':'||:key::text,0))",p,Object.class);
        return jdbc.query("SELECT request_hash,response::text FROM admin_catalog_request WHERE actor_id=:actor AND request_key=:key",p,
            (r,n)->new StoredRequest(r.getString("request_hash"),r.getString("response"))).stream().findFirst();
    }
    @Override public void save(UUID actor,String key,String hash,String response){
        jdbc.update("INSERT INTO admin_catalog_request(actor_id,request_key,request_hash,response) VALUES(:actor,:key,:hash,:response::jsonb)",
            params(actor,key).addValue("hash",hash).addValue("response",response));
    }
}
