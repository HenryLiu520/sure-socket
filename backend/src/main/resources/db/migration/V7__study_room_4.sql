-- A room added by hand for the demo: Study room 4, on CW level 1.
-- One table in the middle with two sockets, both dead, and one working socket on the
-- wall to the left. Numbers follow the same rule as everywhere else: CW-4-0001 upward.

INSERT INTO room (floor_id, code, name)
SELECT f.id, '4', 'Study room 4'
  FROM floor f
  JOIN building b ON b.id = f.building_id
 WHERE b.code = 'CW' AND f.level = 'L1'
   AND NOT EXISTS (SELECT 1 FROM room r WHERE r.floor_id = f.id AND r.code = '4');

INSERT INTO seat (room_id, label, x, y)
SELECT r.id, v.label, v.x, v.y
  FROM room r
  JOIN floor f ON f.id = r.floor_id
  JOIN building b ON b.id = f.building_id
  JOIN (VALUES ('1', 300, 200), ('2', 40, 200)) AS v(label, x, y) ON TRUE
 WHERE b.code = 'CW' AND r.code = '4'
   AND NOT EXISTS (SELECT 1 FROM seat s WHERE s.room_id = r.id AND s.label = v.label);

-- seat 1 = the table: two sockets, both broken (0001, 0002)
-- seat 2 = the wall on the left: one socket, working (0003)
INSERT INTO socket (seat_id, kind, state, last_checked_at, code)
SELECT x.seat_id, x.kind, x.state, x.checked, x.code
  FROM (
        SELECT se.id AS seat_id,
               CASE WHEN se.label = '1' AND n.n = 2 THEN 'SHARED_STRIP' ELSE 'WALL' END AS kind,
               CASE WHEN se.label = '1' THEN 'BROKEN' ELSE 'WORKING' END AS state,
               CASE WHEN se.label = '1'
                    THEN now() - interval '2 days'
                    ELSE now() - interval '5 hours' END AS checked,
               b.code || '-' || r.code || '-' ||
               lpad((row_number() OVER (PARTITION BY r.id ORDER BY se.label::int, n.n))::text, 4, '0') AS code
          FROM room r
          JOIN floor f ON f.id = r.floor_id
          JOIN building b ON b.id = f.building_id
          JOIN seat se ON se.room_id = r.id
          JOIN LATERAL generate_series(1, CASE WHEN se.label = '1' THEN 2 ELSE 1 END) AS n(n) ON TRUE
         WHERE b.code = 'CW' AND r.code = '4'
       ) x
 WHERE NOT EXISTS (SELECT 1 FROM socket s WHERE s.seat_id = x.seat_id);
