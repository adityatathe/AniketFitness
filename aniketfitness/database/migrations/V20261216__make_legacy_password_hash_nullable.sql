-- The current application uses email/OTP and OAuth authentication and does not
-- map password_hash. Older app_user tables may still have this legacy column
-- as NOT NULL, which prevents inserting users through the current User entity.
ALTER TABLE app_user
    MODIFY COLUMN password_hash VARCHAR(255) NULL DEFAULT NULL;
