
PRAGMA foreign_keys = ON;

BEGIN TRANSACTION;

-- ==========================================
-- TravAI - Initial Seed Data
-- Version: 1.0
-- ==========================================


-- 1. DESTINATIONS

INSERT INTO destinations (id, name, country)
VALUES
    (1, 'Budapest', 'Hungary'),
    (2, 'Vienna', 'Austria'),
    (3, 'Rome', 'Italy')
ON CONFLICT(id) DO NOTHING;


-- 2. ATTRACTION CATEGORIES

INSERT INTO attraction_categories (id, name)
VALUES
    (1, 'Culture'),
    (2, 'History'),
    (3, 'Nature'),
    (4, 'Museum'),
    (5, 'Entertainment'),
    (6, 'Gastronomy'),
    (7, 'Architecture'),
    (8, 'Relaxation')
ON CONFLICT(id) DO NOTHING;


-- 3. EXPENSE CATEGORIES

INSERT INTO expense_categories (id, name)
VALUES
    (1, 'Transport'),
    (2, 'Accommodation'),
    (3, 'Food'),
    (4, 'Activities'),
    (5, 'Shopping'),
    (6, 'Other')
ON CONFLICT(id) DO NOTHING;


-- 4. ATTRACTIONS - BUDAPEST

INSERT INTO attractions (
    id,
    destination_id,
    category_id,
    name,
    price,
    duration_minutes,
    opening_time,
    closing_time
)
VALUES
    (1, 1, 7, 'Hungarian Parliament',
     6500, 60, '08:00', '16:00'),

    (2, 1, 2, 'Buda Castle',
     0, 120, '08:00', '20:00'),

    (3, 1, 7, 'Fishermans Bastion',
     1500, 60, '09:00', '19:00'),

    (4, 1, 8, 'Szechenyi Thermal Bath',
     12000, 180, '08:00', '20:00'),

    (5, 1, 3, 'Margaret Island',
     0, 120, '06:00', '22:00'),

    (6, 1, 4, 'Hungarian National Museum',
     3500, 120, '10:00', '18:00'),

    (7, 1, 6, 'Great Market Hall',
     0, 60, '09:00', '17:00'),

    (8, 1, 5, 'Budapest Zoo',
     5500, 180, '09:00', '17:00')
ON CONFLICT(id) DO NOTHING;


-- 5. ATTRACTIONS - VIENNA

INSERT INTO attractions (
    id,
    destination_id,
    category_id,
    name,
    price,
    duration_minutes,
    opening_time,
    closing_time
)
VALUES
    (9, 2, 2, 'Schonbrunn Palace',
     14000, 150, '09:00', '17:00'),

    (10, 2, 7, 'St. Stephens Cathedral',
     3000, 60, '09:00', '17:00'),

    (11, 2, 5, 'Prater',
     6000, 180, '10:00', '22:00'),

    (12, 2, 4, 'Belvedere Museum',
     7500, 120, '09:00', '18:00'),

    (13, 2, 2, 'Hofburg Palace',
     8500, 120, '09:00', '17:00'),

    (14, 2, 3, 'Stadtpark',
     0, 60, '07:00', '21:00'),

    (15, 2, 6, 'Naschmarkt',
     0, 90, '09:00', '18:00'),

    (16, 2, 4, 'Natural History Museum',
     7200, 150, '09:00', '18:00')
ON CONFLICT(id) DO NOTHING;


-- 6. ATTRACTIONS - ROME

INSERT INTO attractions (
    id,
    destination_id,
    category_id,
    name,
    price,
    duration_minutes,
    opening_time,
    closing_time
)
VALUES
    (17, 3, 2, 'Colosseum',
     8500, 120, '09:00', '17:00'),

    (18, 3, 2, 'Roman Forum',
     8000, 120, '09:00', '17:00'),

    (19, 3, 7, 'Pantheon',
     2500, 60, '09:00', '19:00'),

    (20, 3, 7, 'Trevi Fountain',
     0, 30, '06:00', '23:00'),

    (21, 3, 1, 'St. Peters Basilica',
     0, 90, '08:00', '18:00'),

    (22, 3, 4, 'Vatican Museums',
     11000, 180, '09:00', '18:00'),

    (23, 3, 3, 'Villa Borghese Gardens',
     0, 120, '07:00', '20:00'),

    (24, 3, 6, 'Campo de Fiori Market',
     0, 60, '08:00', '14:00')
ON CONFLICT(id) DO NOTHING;


-- 7. ACCOMMODATIONS
-- Fictional accommodation test data

INSERT INTO accommodations (
    id,
    destination_id,
    name,
    price_per_night,
    capacity
)
VALUES
    (1, 1, 'Budapest Budget Hostel', 12000, 2),
    (2, 1, 'Budapest City Hotel', 28000, 2),
    (3, 1, 'Budapest Premium Hotel', 55000, 2),

    (4, 2, 'Vienna Budget Hostel', 18000, 2),
    (5, 2, 'Vienna City Hotel', 38000, 2),
    (6, 2, 'Vienna Premium Hotel', 72000, 2),

    (7, 3, 'Rome Budget Hostel', 20000, 2),
    (8, 3, 'Rome City Hotel', 42000, 2),
    (9, 3, 'Rome Premium Hotel', 85000, 2)
ON CONFLICT(id) DO NOTHING;


-- 8. TRANSPORT OPTIONS
-- Estimated round-trip costs from Budapest
-- Except Budapest local transport

INSERT INTO transport_options (
    id,
    destination_id,
    name,
    type,
    price,
    duration_minutes
)
VALUES
    (1, 1, 'Budapest Public Transport',
     'PUBLIC_TRANSPORT', 5500, 45),

    (2, 1, 'Budapest Taxi',
     'TAXI', 15000, 30),

    (3, 1, 'Budapest Walking',
     'WALKING', 0, 60),

    (4, 2, 'Budapest - Vienna Train',
     'TRAIN', 18000, 330),

    (5, 2, 'Budapest - Vienna Bus',
     'BUS', 14000, 360),

    (6, 2, 'Budapest - Vienna Car',
     'CAR', 35000, 330),

    (7, 3, 'Budapest - Rome Flight',
     'FLIGHT', 45000, 210),

    (8, 3, 'Budapest - Rome Bus',
     'BUS', 35000, 2400),

    (9, 3, 'Budapest - Rome Car',
     'CAR', 140000, 2400)
ON CONFLICT(id) DO NOTHING;


COMMIT;
