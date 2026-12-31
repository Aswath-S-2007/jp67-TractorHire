USE tractorhire_db;

INSERT INTO hires (
    hire_id, farmer_name, phone, implement, start_at, est_hours,
    meter_start, meter_end, bill, status
) VALUES
    (1, 'Arumugam S', '9876543210', 'Rotavator',  '2026-12-11 07:00:00', 3, 2140.5, 2143.0, 2750.00, 'PAID'),
    (2, 'Balan K',    '9876543211', 'Trailer',    '2026-12-12 09:00:00', 2, 2143.0, 2144.5, 1050.00, 'COMPLETED'),
    (3, 'Chinnaraj M','9876543212', 'Cultivator', '2026-12-13 08:00:00', 4, 2144.5, 2148.0, 3150.00, 'COMPLETED'),
    (4, 'Dhanapal R', '9876543213', 'Rotavator',  '2026-12-15 07:00:00', 3, NULL,   NULL,   NULL,    'BOOKED'),
    (5, 'Easwari P',  '9876543214', 'Trailer',    '2026-12-15 13:00:00', 2, NULL,   NULL,   NULL,    'BOOKED');
