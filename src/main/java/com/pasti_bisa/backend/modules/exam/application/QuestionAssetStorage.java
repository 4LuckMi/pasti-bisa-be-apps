package com.pasti_bisa.backend.modules.exam.application;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import com.pasti_bisa.backend.modules.exam.application.dto.AttemptQuestionDtos.AssetFile;

public interface QuestionAssetStorage {
    record StoredAsset(InputStream stream, String fileName, String mimeType) {}
    Optional<StoredAsset> resolve(AssetFile file) throws IOException;
}
