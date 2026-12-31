-- Demo scenario. Times are relative to now(), so it is always "live" when the service starts.
-- Only loaded in the demo profile (see application-demo.yml).

INSERT INTO flights VALUES
 ('EK511', 'DEL', 'DXB', now() - interval '5 hours',     now() - interval '50 minutes', 'ARRIVED'),
 ('EK201', 'DXB', 'JFK', now() - interval '20 minutes',  now() + interval '13 hours',   'SCHEDULED'),
 ('EK203', 'DXB', 'JFK', now() + interval '25 minutes',  now() + interval '14 hours',   'SCHEDULED'),
 ('AI101', 'DXB', 'JFK', now() + interval '2 hours',     now() + interval '16 hours',   'CANCELLED'),
 ('EK205', 'DXB', 'JFK', now() + interval '3 hours',     now() + interval '17 hours',   'SCHEDULED'),
 ('EK209', 'DXB', 'JFK', now() + interval '8 hours',     now() + interval '22 hours',   'SCHEDULED');

INSERT INTO passengers VALUES
 ('PNR7QK', 'Aarav Mehta', 'aarav.mehta@example.com', 'GOLD',  '12 Park Avenue, New York, NY 10016'),
 ('PNR3LM', 'Sara Khan',   'sara.khan@example.com',   'BASIC', NULL);

INSERT INTO bags VALUES
 ('0176123456', 'PNR7QK', 'JFK', 'IN_TRANSIT', 'DXB', 23.0),
 ('0176987654', 'PNR3LM', 'JFK', 'LOADED',     'DXB', 18.5);

INSERT INTO bag_legs (tag_number, leg_order, flight_no) VALUES
 ('0176123456', 1, 'EK511'), ('0176123456', 2, 'EK201'),
 ('0176987654', 1, 'EK511'), ('0176987654', 2, 'EK201');

INSERT INTO scan_events (tag_number, scan_type, location, flight_no, scanned_at) VALUES
 ('0176123456', 'CHECKIN', 'DEL', NULL,    now() - interval '6 hours'),
 ('0176123456', 'LOADED',  'DEL', 'EK511', now() - interval '310 minutes'),
 ('0176123456', 'ARRIVED', 'DXB', 'EK511', now() - interval '45 minutes'),
 ('0176123456', 'SORTED',  'DXB', NULL,    now() - interval '30 minutes'),
 ('0176987654', 'CHECKIN', 'DEL', NULL,    now() - interval '6 hours'),
 ('0176987654', 'LOADED',  'DEL', 'EK511', now() - interval '305 minutes'),
 ('0176987654', 'ARRIVED', 'DXB', 'EK511', now() - interval '48 minutes'),
 ('0176987654', 'LOADED',  'DXB', 'EK201', now() - interval '35 minutes');
