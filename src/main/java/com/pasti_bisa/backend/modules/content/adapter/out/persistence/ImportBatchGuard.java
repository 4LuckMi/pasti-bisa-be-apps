package com.pasti_bisa.backend.modules.content.adapter.out.persistence;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.*;
import com.pasti_bisa.backend.shared.web.BusinessException;
final class ImportBatchGuard {
 private ImportBatchGuard(){}
 static void active(NamedParameterJdbcTemplate jdbc,UUID id,boolean lock){
  var deleted=jdbc.queryForObject("SELECT deleted_at IS NOT NULL FROM import_batch WHERE id=:id"+(lock?" FOR UPDATE":""),new MapSqlParameterSource("id",id),Boolean.class);
  if(Boolean.TRUE.equals(deleted))throw new BusinessException(410,"IMPORT_TRASHED","Upload is in trash; restore it before accessing candidates");
 }
}
