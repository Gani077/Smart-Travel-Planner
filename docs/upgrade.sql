-- Only for the older eight-table Java schema, after backup.
-- Skip on new installations. Run once after verifying these columns do not exist.
ALTER TABLE users ADD COLUMN demo_until DATETIME(6) NULL;
ALTER TABLE expenses ADD COLUMN submission_id VARCHAR(36) NULL,
    ADD UNIQUE KEY uq_expense_submission (trip_id, submission_id);
