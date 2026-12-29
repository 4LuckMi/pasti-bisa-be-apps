package com.pasti_bisa.backend.modules.content.adapter.out.persistence;
import java.util.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import com.pasti_bisa.backend.modules.content.application.QuestionImageRepository;
import com.pasti_bisa.backend.modules.content.application.StorageProvider;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;
@Repository
public class JdbcQuestionImageRepository implements QuestionImageRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public JdbcQuestionImageRepository(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
    @Override public void register(UUID batch,StoredUpload f,String mime){
        jdbc.update("""
            INSERT INTO stored_file(id,storage_provider,relative_path,sha256,size_bytes,mime_type,uploaded_by,original_name,purpose)
            SELECT :id,:provider,:path,:hash,:size,:mime,uploader_id,:name,'QUESTION_ASSET' FROM import_batch WHERE id=:batch
            """,new MapSqlParameterSource("id",f.id()).addValue("provider",f.provider().name()).addValue("path",f.path()).addValue("hash",f.sha256()).addValue("size",f.size()).addValue("mime",mime).addValue("name",f.originalName()).addValue("batch",batch));
    }
    @Override public void bind(UUID version,List<QuestionImage> images){
        jdbc.update("DELETE FROM question_asset WHERE question_version_id=:id",new MapSqlParameterSource("id",version));
        var slots=new HashSet<String>();
        for(var image:images){
            if((image.target().equals("OPTION")!=(image.optionCode()!=null))||!slots.add(image.target()+":"+image.optionCode()+":"+image.position()))
                throw new BusinessException(400,"INVALID_IMAGE_PLACEMENT","Image positions must be unique and options require a code");
            if(image.target().equals("OPTION")&&!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM question_option WHERE question_version_id=:version AND option_code=:code)",new MapSqlParameterSource("version",version).addValue("code",image.optionCode()),Boolean.class)))
                throw new BusinessException(400,"INVALID_IMAGE_PLACEMENT","Image option must exist in the question");
            if(!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM stored_file WHERE id=:id AND purpose='QUESTION_ASSET' AND visibility='PRIVATE' AND mime_type IN ('image/png','image/jpeg'))",new MapSqlParameterSource("id",image.fileId()),Boolean.class)))
                throw new BusinessException(400,"INVALID_QUESTION_IMAGE","Image file is unavailable");
            jdbc.update("INSERT INTO question_asset(id,question_version_id,file_id,purpose,target,option_code,position) VALUES(gen_random_uuid(),:version,:file,:purpose,:target,:code,:position)",
                new MapSqlParameterSource("version",version).addValue("file",image.fileId()).addValue("purpose",image.target()+":"+image.optionCode()+":"+image.position()).addValue("target",image.target()).addValue("code",image.optionCode()).addValue("position",image.position()));
        }
    }
    @Override public List<QuestionImage> images(UUID version){return jdbc.query("SELECT * FROM question_asset WHERE question_version_id=:id ORDER BY target,option_code NULLS FIRST,position,id",new MapSqlParameterSource("id",version),
        (r,n)->new QuestionImage(r.getObject("file_id",UUID.class),r.getString("target"),r.getString("option_code"),r.getInt("position")));}
    @Override public ImageFile file(UUID id){return jdbc.queryForObject("""
        SELECT storage_provider,relative_path,mime_type FROM stored_file f WHERE id=:id AND purpose='QUESTION_ASSET' AND visibility='PRIVATE' AND mime_type IN ('image/png','image/jpeg')
        AND (EXISTS(SELECT 1 FROM question_asset a WHERE a.file_id=f.id)
         OR EXISTS(SELECT 1 FROM import_candidate_asset a JOIN import_candidate c ON c.id=a.candidate_id
          JOIN import_batch b ON b.id=c.batch_id WHERE a.file_id=f.id AND b.deleted_at IS NULL))
        """,new MapSqlParameterSource("id",id),(r,n)->new ImageFile(StorageProvider.parse(r.getString(1)),r.getString(2),r.getString(3)));}
}
