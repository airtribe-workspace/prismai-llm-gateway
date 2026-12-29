CREATE TABLE IF NOT EXISTS virtual_keys (
  id BIGSERIAL PRIMARY KEY, virtual_key VARCHAR(160) UNIQUE NOT NULL, team VARCHAR(100) NOT NULL,
  monthly_budget_usd NUMERIC(18,8) NOT NULL, requests_per_minute INT NOT NULL,
  tokens_per_minute INT NOT NULL, cache_enabled BOOLEAN NOT NULL,
  similarity_threshold DOUBLE PRECISION NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE, created_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE IF NOT EXISTS monthly_usage (
  id BIGSERIAL PRIMARY KEY, virtual_key VARCHAR(160) NOT NULL, month_key VARCHAR(7) NOT NULL,
  request_count BIGINT NOT NULL DEFAULT 0, prompt_tokens BIGINT NOT NULL DEFAULT 0,
  completion_tokens BIGINT NOT NULL DEFAULT 0, cost_usd NUMERIC(18,10) NOT NULL DEFAULT 0,
  cache_hits BIGINT NOT NULL DEFAULT 0, UNIQUE(virtual_key, month_key)
);
CREATE TABLE IF NOT EXISTS request_logs (
  id BIGSERIAL PRIMARY KEY, request_id VARCHAR(100) NOT NULL, virtual_key VARCHAR(160) NOT NULL,
  requested_model VARCHAR(100) NOT NULL, resolved_provider VARCHAR(100), resolved_model VARCHAR(100),
  status VARCHAR(60) NOT NULL, prompt_tokens INT NOT NULL DEFAULT 0, completion_tokens INT NOT NULL DEFAULT 0,
  cost_usd NUMERIC(18,10) NOT NULL DEFAULT 0, cache_result VARCHAR(10) NOT NULL,
  fallback_used BOOLEAN NOT NULL DEFAULT FALSE, route_reason TEXT, retries INT NOT NULL DEFAULT 0,
  latency_ms BIGINT NOT NULL DEFAULT 0, created_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE IF NOT EXISTS semantic_cache_entries (
  id BIGSERIAL PRIMARY KEY, virtual_key VARCHAR(160) NOT NULL, model_alias VARCHAR(50) NOT NULL,
  normalized_prompt VARCHAR(4000) NOT NULL, response_json TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL, hit_count BIGINT NOT NULL DEFAULT 0
);
