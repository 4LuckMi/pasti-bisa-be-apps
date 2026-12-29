package com.pasti_bisa.backend.modules.exam.adapter.out.storage;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.Optional;
import org.springframework.stereotype.Component;
import com.pasti_bisa.backend.modules.content.application.ImportFileStorage;
import com.pasti_bisa.backend.modules.content.application.StoredFileLocation;
import com.pasti_bisa.backend.modules.exam.application.QuestionAssetStorage;
import com.pasti_bisa.backend.modules.exam.application.dto.AttemptQuestionDtos.AssetFile;

@Component
public class StoredQuestionAssetStorage implements QuestionAssetStorage {
    private final ImportFileStorage storage;

    public StoredQuestionAssetStorage(ImportFileStorage storage) {
        this.storage = storage;
    }

    @Override
    public Optional<StoredAsset> resolve(AssetFile file) throws IOException {
        if (!"image/png".equals(file.mimeType()) && !"image/jpeg".equals(file.mimeType())) {
            return Optional.empty();
        }
        try {
            String name = file.relativePath().substring(file.relativePath().lastIndexOf('/') + 1);
            return Optional.of(new StoredAsset(
                    storage.open(new StoredFileLocation(file.provider(), file.relativePath())), name, file.mimeType()));
        } catch (NoSuchFileException missing) {
            return Optional.empty();
        }
    }
}
