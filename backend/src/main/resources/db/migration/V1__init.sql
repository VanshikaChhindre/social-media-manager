-- Social Media Manager - PostgreSQL schema (matches simplified ER diagram)

-- Auto-update updated_at (PostgreSQL has no ON UPDATE CURRENT_TIMESTAMP)
CREATE OR REPLACE FUNCTION set_updated_at() RETURNS trigger AS $$
BEGIN NEW.updated_at = NOW(); RETURN NEW; END; $$ LANGUAGE plpgsql;

CREATE TABLE users (
  user_id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  email         VARCHAR(255) NOT NULL UNIQUE,
  password      VARCHAR(255) NOT NULL,          -- bcrypt hash, never plain text
  refresh_token VARCHAR(512),
  created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE ai_history (
  request_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id      BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
  request_type VARCHAR(30) NOT NULL
               CHECK (request_type IN ('generate','rewrite','hashtags','tone')),
  prompt       TEXT NOT NULL,
  tone         VARCHAR(50),
  platform     VARCHAR(20) CHECK (platform IN ('linkedin','instagram','x')),
  response     TEXT,
  tokens_used  INTEGER NOT NULL DEFAULT 0 CHECK (tokens_used >= 0),
  status       VARCHAR(10) NOT NULL CHECK (status IN ('success','error','timeout')),
  created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE social_accounts (
  account_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id      BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
  platform     VARCHAR(20) NOT NULL CHECK (platform IN ('linkedin','instagram','x')),
  platform_id  VARCHAR(100) NOT NULL,           -- account ID on the platform
  name         VARCHAR(100) NOT NULL,
  access_token TEXT NOT NULL,                   -- stored encrypted
  expires_at   TIMESTAMPTZ,
  connected_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT uq_user_platform_account UNIQUE (user_id, platform, platform_id)
);

CREATE TABLE posts (
  post_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id         BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
  ai_request_id   BIGINT REFERENCES ai_history(request_id) ON DELETE SET NULL,
  content         TEXT NOT NULL,
  platform        VARCHAR(20) NOT NULL CHECK (platform IN ('linkedin','instagram','x')),
  status          VARCHAR(15) NOT NULL DEFAULT 'draft'
                  CHECK (status IN ('draft','scheduled','published','failed')),
  media_url       VARCHAR(500),
  media_public_id VARCHAR(255),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  deleted_at      TIMESTAMPTZ,                  -- soft delete
  CONSTRAINT chk_media_pair CHECK ((media_url IS NULL) = (media_public_id IS NULL))
);

CREATE TABLE schedule_queue (
  schedule_id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  post_id          BIGINT NOT NULL REFERENCES posts(post_id) ON DELETE CASCADE,
  account_id       BIGINT NOT NULL REFERENCES social_accounts(account_id) ON DELETE CASCADE,
  schedule_at      TIMESTAMPTZ NOT NULL,
  status           VARCHAR(15) NOT NULL DEFAULT 'pending'
                   CHECK (status IN ('pending','processing','retrying','published','failed','cancelled')),
  attempt_count    SMALLINT NOT NULL DEFAULT 0 CHECK (attempt_count BETWEEN 0 AND 5),
  next_retry_at    TIMESTAMPTZ,
  published_at     TIMESTAMPTZ,
  platform_post_id VARCHAR(100),                -- ID returned by the platform
  created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT uq_post_account UNIQUE (post_id, account_id)
);

CREATE TABLE metrics (
  metric_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  schedule_id  BIGINT NOT NULL REFERENCES schedule_queue(schedule_id) ON DELETE CASCADE,
  post_id      BIGINT NOT NULL REFERENCES posts(post_id) ON DELETE CASCADE,
  account_id   BIGINT NOT NULL REFERENCES social_accounts(account_id) ON DELETE CASCADE,
  likes        INTEGER NOT NULL DEFAULT 0 CHECK (likes >= 0),
  comments     INTEGER NOT NULL DEFAULT 0 CHECK (comments >= 0),
  shares       INTEGER NOT NULL DEFAULT 0 CHECK (shares >= 0),
  reach        INTEGER NOT NULL DEFAULT 0 CHECK (reach >= 0),
  impressions  INTEGER NOT NULL DEFAULT 0 CHECK (impressions >= 0),
  collected_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Indexes (PostgreSQL does not auto-index foreign keys)
CREATE INDEX idx_queue_due      ON schedule_queue (status, schedule_at);
CREATE INDEX idx_queue_account  ON schedule_queue (account_id);
CREATE INDEX idx_posts_user     ON posts (user_id, status) WHERE deleted_at IS NULL;
CREATE INDEX idx_accounts_user  ON social_accounts (user_id);
CREATE INDEX idx_ai_user_time   ON ai_history (user_id, created_at);
CREATE INDEX idx_metrics_sched  ON metrics (schedule_id, collected_at);

CREATE TRIGGER trg_users_upd    BEFORE UPDATE ON users           FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_accounts_upd BEFORE UPDATE ON social_accounts FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_posts_upd    BEFORE UPDATE ON posts           FOR EACH ROW EXECUTE FUNCTION set_updated_at();