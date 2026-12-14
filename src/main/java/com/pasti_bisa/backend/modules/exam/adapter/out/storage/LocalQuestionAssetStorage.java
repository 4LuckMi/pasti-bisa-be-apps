package com.pasti_bisa.backend.modules.exam.adapter.out.storage;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.Optional;
import org.springframework.stereotype.Component;
import com.pasti_bisa.backend.modules.content.application.ImportFileStorage;
import com.pasti_bisa.backend.modules.exam.application.QuestionAssetStorage;
import com.pasti_bisa.backend.modules.exam.application.dto.AttemptQuestionDtos.AssetFile;

@Component
public class LocalQuestionAssetStorage implements QuestionAssetStorage {
    private final ImportFileStorage storage;

    public LocalQuestionAssetStorage(ImportFileStorage storage) {
        this.storage = storage;
    }

    @Override
    public Optional<StoredAsset> resolve(AssetFile file) throws IOException {
        if (!"image/png".equals(file.mimeType()) && !"image/jpeg".equals(file.mimeType())) {
            return Optional.empty();
        }
        try {
            return Optional.of(new StoredAsset(storage.resolve(file.relativePath()), file.mimeType()));
        } catch (NoSuchFileException e) {
            return Optional.empty();
        }
    }
}
