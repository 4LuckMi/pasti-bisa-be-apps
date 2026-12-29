package com.pasti_bisa.backend;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import com.pasti_bisa.backend.modules.content.application.*;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest
class SnbtTemplateIntegrationTests {
 @Autowired JdbcTemplate jdbc;@Autowired WorkbookTemplateService templates;
 @Test void officialOrderIsFrozenAndMatchesAllSevenSubtests(){
  UUID type=jdbc.queryForObject("SELECT t.id FROM exam_type t JOIN exam_category c ON c.id=t.category_id WHERE c.code='UTBK' AND t.code='SNBT'",UUID.class);
  var available=templates.available(type);var template=available.getFirst();
  assertThat(template.headers()).isEqualTo(WorkbookColumns.V3_SNBT_HEADERS);
  assertThat(available).anyMatch(v->v.headers().equals(WorkbookColumns.V2_HEADERS));
  assertThat(template.sheets().stream().map(s->s.sheetName()).toList()).containsExactly("PU","PPU","PBM","PK","LBI","LBE","PM");
  assertThat(template.sheets().stream().map(s->s.position()).toList()).containsExactly(0,1,2,3,4,5,6);
  assertThatThrownBy(()->jdbc.update("UPDATE workbook_template_sheet SET position=position+10 WHERE version_id=?",template.id())).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
 }
}
