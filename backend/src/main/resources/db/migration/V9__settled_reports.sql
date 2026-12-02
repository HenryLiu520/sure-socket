-- A settled report must stop being evidence, and must not be paid twice.
-- Without settled_at, the reports a repair already judged stayed in the 72-hour window and
-- kept voting, so one new report could undo a repair and the same rows could be settled again.

ALTER TABLE report ADD COLUMN IF NOT EXISTS settled_at TIMESTAMP NULL;

-- Settlement and evidence both read "unsettled reports for this socket", so index that.
CREATE INDEX IF NOT EXISTS idx_report_unsettled ON report (socket_id, created_at DESC)
    WHERE settled_at IS NULL;

COMMENT ON COLUMN report.settled_at IS 'when a repair confirmed or refuted this report; never re-settled';
