package com.pasti_bisa.backend.modules.content.application;
import java.util.*;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.*;
public interface QuestionImageRepository {
    void register(UUID batch,StoredUpload file,String mime);
    void bind(UUID version,List<QuestionImage> images);
    List<QuestionImage> images(UUID version);
    ImageFile file(UUID id);
    record ImageFile(StorageProvider provider,String path,String mime){}
}
