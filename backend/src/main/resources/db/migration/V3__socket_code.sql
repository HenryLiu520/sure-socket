-- One socket, one number.
-- The number is what a student reads off the desk and what staff read off the queue,
-- so it is part of the record, not a display detail.
--
--   CW-L1-01-S3-A   building-floor-room-seat-socket
--
-- Building code is two letters, floor is the level as printed on the lift,
-- room code is unique inside the floor, seat labels run in physical order,
-- and the last letter is the socket on that seat, left to right.
ALTER TABLE socket ADD COLUMN code VARCHAR(48);

WITH numbered AS (
    SELECT s.id,
           r.code || '-S' || se.label || '-'
           || chr(64 + (row_number() OVER (PARTITION BY s.seat_id ORDER BY s.id))::int) AS code
      FROM socket s
      JOIN seat     se ON se.id = s.seat_id
      JOIN room     r  ON r.id  = se.room_id
      JOIN floor    f  ON f.id  = r.floor_id
      JOIN building b  ON b.id  = f.building_id
)
UPDATE socket SET code = numbered.code
  FROM numbered
 WHERE numbered.id = socket.id;

ALTER TABLE socket ALTER COLUMN code SET NOT NULL;
CREATE UNIQUE INDEX ux_socket_code ON socket (code);
