-- A person at the desk can tell three things: it works, it is loose, or it is dead.
-- "Broken" was our word, not theirs. Reports may now carry LOOSE or NO_POWER, and
-- a socket can hold either state, so the queue can say what kind of fault it is.

ALTER TABLE report DROP CONSTRAINT report_reported_state_check;
ALTER TABLE report ADD CONSTRAINT report_reported_state_check
  CHECK (reported_state IN ('WORKING', 'LOOSE', 'NO_POWER', 'BROKEN'));  -- BROKEN only on rows from before this change

ALTER TABLE socket DROP CONSTRAINT socket_state_check;
ALTER TABLE socket ADD CONSTRAINT socket_state_check
  CHECK (state IN ('WORKING', 'LOOSE', 'NO_POWER', 'BROKEN', 'REPAIRED', 'UNKNOWN'));
