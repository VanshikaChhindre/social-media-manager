-- V2__auth_sessions_email_tokens.sql

-- 1. users: rename and add columns
ALTER TABLE users RENAME COLUMN password TO password_hash;

ALTER TABLE users
  ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN status VARCHAR(10) NOT NULL DEFAULT 'active'
      CHECK (status IN ('active','suspended','deleted'));

-- Existing users signed up before verification existed, so grandfather them in
UPDATE users SET email_verified = TRUE;

-- 2. sessions replace the single users.refresh_token column
CREATE TABLE sessions (
  session_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id            BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
  refresh_token_hash CHAR(64) NOT NULL UNIQUE,   -- SHA-256 hex, never the raw token
  ip_address         VARCHAR(45),
  user_agent         VARCHAR(255),
  created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  expires_at         TIMESTAMPTZ NOT NULL,
  revoked_at         TIMESTAMPTZ
);
CREATE INDEX idx_sessions_user_active ON sessions (user_id) WHERE revoked_at IS NULL;

-- 3. one-time tokens for email verification and password reset
CREATE TABLE email_tokens (
  token_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id    BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
  token_hash CHAR(64) NOT NULL UNIQUE,
  purpose    VARCHAR(20) NOT NULL CHECK (purpose IN ('verify_email','reset_password')),
  expires_at TIMESTAMPTZ NOT NULL,
  used_at    TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_email_tokens_user ON email_tokens (user_id);

-- 4. the old column is replaced by sessions
ALTER TABLE users DROP COLUMN refresh_token;