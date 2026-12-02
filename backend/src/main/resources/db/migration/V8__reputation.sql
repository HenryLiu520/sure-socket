-- Reputation: two counters per account, moved only when a report is settled.
-- confirmed / refuted drive the score; the score drives the weight a report carries.

ALTER TABLE account ADD COLUMN IF NOT EXISTS confirmed INTEGER NOT NULL DEFAULT 0;
ALTER TABLE account ADD COLUMN IF NOT EXISTS refuted   INTEGER NOT NULL DEFAULT 0;

-- Settlement looks the reports of one socket up by time, which is the index we already have.
COMMENT ON COLUMN account.confirmed IS 'reports later confirmed by a repair that agreed';
COMMENT ON COLUMN account.refuted   IS 'reports a repair contradicted';
