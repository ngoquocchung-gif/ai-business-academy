CREATE TABLE IF NOT EXISTS event (install_id TEXT NOT NULL, name TEXT NOT NULL, detail TEXT NOT NULL DEFAULT '', day INTEGER NOT NULL, at INTEGER NOT NULL);
CREATE INDEX IF NOT EXISTS event_name_day ON event (name, day);
CREATE INDEX IF NOT EXISTS event_install ON event (install_id, day);
-- Chỉ lưu mã băm của giao dịch, không lưu mã gốc.
CREATE TABLE IF NOT EXISTS revoked (token_hash TEXT PRIMARY KEY, at INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS subscription_event (message_id TEXT PRIMARY KEY, token_hash TEXT NOT NULL, kind TEXT NOT NULL, at INTEGER NOT NULL);
