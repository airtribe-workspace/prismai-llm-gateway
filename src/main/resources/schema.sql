CREATE TABLE IF NOT EXISTS virtual_keys (
  id BIGSERIAL PRIMARY KEY,
  virtual_key VARCHAR(160) NOT NULL UNIQUE,
  team VARCHAR(100) NOT NULL,
  monthly_budget_usd NUMERIC(18,8) NOT NULL,
  requests_per_minute INTEGER NOT NULL,
  tokens_per_minute INTEGER NOT NULL,
  cache_enabled BOOLEAN NOT NULL,
  similarity_threshold DOUBLE PRECISION NOT NULL,
  active BOOLEAN DEFAULT TRUE NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS virtual_key_allowed_models (
  virtual_key_id BIGINT NOT NULL REFERENCES virtual_keys(id),
  model_alias VARCHAR(100) NOT NULL,
  PRIMARY KEY (virtual_key_id, model_alias)
);

CREATE TABLE IF NOT EXISTS monthly_usage (
  id BIGSERIAL PRIMARY KEY,
  virtual_key VARCHAR(160) NOT NULL,
  month_key VARCHAR(7) NOT NULL,
  request_count BIGINT DEFAULT 0 NOT NULL,
  prompt_tokens BIGINT DEFAULT 0 NOT NULL,
  completion_tokens BIGINT DEFAULT 0 NOT NULL,
  cost_usd NUMERIC(18,10) DEFAULT 0 NOT NULL,
  cache_hits BIGINT DEFAULT 0 NOT NULL,
  UNIQUE (virtual_key, month_key)
);

CREATE TABLE IF NOT EXISTS request_logs (
  id BIGSERIAL PRIMARY KEY,
  request_id VARCHAR(100) NOT NULL,
  virtual_key VARCHAR(160) NOT NULL,
  requested_model VARCHAR(100) NOT NULL,
  resolved_provider VARCHAR(100),
  resolved_model VARCHAR(100),
  status VARCHAR(60) NOT NULL,
  prompt_tokens INTEGER DEFAULT 0 NOT NULL,
  completion_tokens INTEGER DEFAULT 0 NOT NULL,
  cost_usd NUMERIC(18,10) DEFAULT 0 NOT NULL,
  cache_result VARCHAR(10) NOT NULL,
  fallback_used BOOLEAN DEFAULT FALSE NOT NULL,
  route_reason VARCHAR(255),
  retries INTEGER DEFAULT 0 NOT NULL,
  latency_ms BIGINT DEFAULT 0 NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_logs_key_created ON request_logs (virtual_key, created_at);
CREATE INDEX IF NOT EXISTS idx_logs_created ON request_logs (created_at);

CREATE TABLE IF NOT EXISTS semantic_cache_entries (
  id BIGSERIAL PRIMARY KEY,
  virtual_key VARCHAR(160) NOT NULL,
  model_alias VARCHAR(100) NOT NULL,
  normalized_prompt VARCHAR(4000) NOT NULL,
  response_json TEXT NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL,
  hit_count BIGINT DEFAULT 0 NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_cache_scope ON semantic_cache_entries (virtual_key, model_alias);
