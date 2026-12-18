ALTER TABLE users
ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE email_verification_otps (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(180) NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    attempts INT NOT NULL DEFAULT 0,
    consumed BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_email_otp_email_created
ON email_verification_otps(email, created_at DESC);

CREATE UNIQUE INDEX uq_users_email_lower
ON users ((LOWER(email)));

CREATE UNIQUE INDEX uq_users_full_name_lower
ON users ((LOWER(TRIM(full_name))));
