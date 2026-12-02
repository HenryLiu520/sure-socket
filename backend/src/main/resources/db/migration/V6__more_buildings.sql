-- More of the campus, so the building step is not a step with one choice.
-- Codes follow HKU's own: CPD-LG01 and MW-T1 are rooms people already say out loud.
-- Socket numbers continue the same rule: building-room-sequence, per room.

INSERT INTO building (code, name) VALUES
    ('CPD', 'Centennial Campus Podium'),
    ('MW',  'Meng Wah Complex'),
    ('KK',  'Knowles Building')
ON CONFLICT (code) DO NOTHING;

INSERT INTO floor (building_id, level)
SELECT b.id, v.level
FROM building b
JOIN (VALUES ('CPD','LG'), ('CPD','3'), ('MW','G'), ('MW','1'), ('KK','1')) AS v(bcode, level)
  ON v.bcode = b.code
WHERE NOT EXISTS (
    SELECT 1 FROM floor f WHERE f.building_id = b.id AND f.level = v.level
);

INSERT INTO room (floor_id, code, name)
SELECT f.id, v.code, v.name
FROM floor f
JOIN building b ON b.id = f.building_id
JOIN (VALUES
        ('CPD','LG','LG01', 'Lower ground open study'),
        ('CPD','LG','LG02', 'Quiet study room'),
        ('CPD','3', '301',  'Seminar room 301'),
        ('MW', 'G', 'T1',   'Theatre 1'),
        ('MW', 'G', 'T2',   'Theatre 2'),
        ('MW', '1', '101',  'Lecture room 101'),
        ('KK', '1', '101',  'Lecture room 101'),
        ('KK', '1', '201',  'Seminar room 201')
     ) AS v(bcode, level, code, name)
  ON v.bcode = b.code AND v.level = f.level
WHERE NOT EXISTS (
    SELECT 1 FROM room r WHERE r.floor_id = f.id AND r.code = v.code
);

-- six seats per new room, in one row of the room plan
INSERT INTO seat (room_id, label, x, y)
SELECT r.id, g::text, g * 60, 40
FROM room r
JOIN floor f ON f.id = r.floor_id
JOIN building b ON b.id = f.building_id
CROSS JOIN LATERAL generate_series(1, 6) AS g
WHERE b.code IN ('CPD', 'MW', 'KK')
  AND NOT EXISTS (SELECT 1 FROM seat s WHERE s.room_id = r.id AND s.label = g::text);

-- one socket per seat, two on seats 2 and 5, numbered per room
INSERT INTO socket (seat_id, kind, state, code)
SELECT x.seat_id, x.kind, 'UNKNOWN', x.bcode || '-' || x.rcode || '-' || lpad(x.rn::text, 4, '0')
FROM (
    SELECT se.id AS seat_id,
           CASE WHEN o.ord = 2 THEN 'SHARED_STRIP' WHEN se.id % 5 = 0 THEN 'SHARED_STRIP' ELSE 'WALL' END AS kind,
           b.code AS bcode, r.code AS rcode,
           row_number() OVER (PARTITION BY r.id ORDER BY se.label::int, o.ord) AS rn
      FROM room r
      JOIN floor f ON f.id = r.floor_id
      JOIN building b ON b.id = f.building_id
      JOIN seat se ON se.room_id = r.id
      CROSS JOIN LATERAL generate_series(1, CASE WHEN se.label::int IN (2, 5) THEN 2 ELSE 1 END) AS o(ord)
     WHERE b.code IN ('CPD', 'MW', 'KK')
) x
WHERE NOT EXISTS (SELECT 1 FROM socket s WHERE s.seat_id = x.seat_id);

-- a few states so the colours mean something on the first look
UPDATE socket SET state = 'LOOSE',    last_checked_at = now() - interval '6 hours' WHERE code = 'MW-T1-0003';
UPDATE socket SET state = 'NO_POWER', last_checked_at = now() - interval '2 days'  WHERE code = 'CPD-LG01-0007';
UPDATE socket SET state = 'WORKING',  last_checked_at = now() - interval '1 day'   WHERE code IN ('MW-T1-0001', 'MW-T1-0002', 'CPD-LG01-0001');
UPDATE socket SET last_checked_at = now() - interval '45 days'                      WHERE code = 'KK-101-0004';
