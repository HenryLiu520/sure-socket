-- Numbering, second pass: building + room + a four digit sequence.
--
--   CPD-LG01-0001      MW-T1-5445
--
-- The building code and the room code are HKU's own: they exist on signage and
-- in timetables, so nobody has to learn our vocabulary. The room code does not
-- repeat the building. The sequence is per room, four digits, starting at 0001,
-- and a number is never reused even if a socket is removed.

ALTER TABLE room DROP CONSTRAINT room_code_key;
UPDATE room SET code = regexp_replace(code, '^[A-Z]+-', '');
ALTER TABLE room ADD CONSTRAINT ux_room_floor_code UNIQUE (floor_id, code);

WITH numbered AS (
    SELECT s.id,
           b.code || '-' || r.code || '-' ||
           lpad((row_number() OVER (PARTITION BY r.id ORDER BY se.label, s.id))::text, 4, '0') AS code
      FROM socket s
      JOIN seat     se ON se.id = s.seat_id
      JOIN room     r  ON r.id  = se.room_id
      JOIN floor    f  ON f.id  = r.floor_id
      JOIN building b  ON b.id  = f.building_id
)
UPDATE socket SET code = numbered.code
  FROM numbered
 WHERE numbered.id = socket.id;
