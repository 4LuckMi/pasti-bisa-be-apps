package com.pasti_bisa.backend.modules.content.adapter.out.persistence;

import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.modules.content.application.QuestionPublishingMetrics;

@Repository
public class JdbcQuestionPublishingMetrics implements QuestionPublishingMetrics {
    private final NamedParameterJdbcTemplate jdbc;
    private final JsonMapper json;

    public JdbcQuestionPublishingMetrics(NamedParameterJdbcTemplate jdbc,JsonMapper json){this.jdbc=jdbc;this.json=json;}

    @Override
    @Transactional(propagation=Propagation.REQUIRES_NEW)
    public void record(String name,Map<String,String> dimensions){
        jdbc.update("INSERT INTO question_publishing_metric(metric_name,dimensions) VALUES(:name,:dimensions::jsonb)",
            new MapSqlParameterSource("name",name).addValue("dimensions",json.writeValueAsString(dimensions)));
    }
}
