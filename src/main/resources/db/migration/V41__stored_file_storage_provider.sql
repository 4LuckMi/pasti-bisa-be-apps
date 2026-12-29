ALTER TABLE stored_file
    ADD COLUMN storage_provider VARCHAR(16) NOT NULL DEFAULT 'LOCAL';

ALTER TABLE stored_file
    ADD CONSTRAINT stored_file_storage_provider_check
    CHECK (storage_provider IN ('LOCAL', 'S3'));
