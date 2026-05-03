-- Run this ONCE against your dms_db to drop the NOT NULL constraints
-- that were causing the upload failure.
-- After this, Spring Boot's ddl-auto=update will keep the schema in sync.

ALTER TABLE file_documents ALTER COLUMN stored_name DROP NOT NULL;
ALTER TABLE file_documents ALTER COLUMN original_name DROP NOT NULL;
