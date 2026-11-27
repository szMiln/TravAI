
PRAGMA foreign_keys = ON;

BEGIN TRANSACTION;

-- ==========================================
-- TravAI - SQLite Database Schema
-- Version: 1.0
-- ==========================================


-- 1. USERS

CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    email TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    role TEXT NOT NULL DEFAULT 'USER'
        CHECK (role IN ('USER', 'ADMIN')),
    active INTEGER NOT NULL DEFAULT 1
        CHECK (active IN (0, 1))
);


-- 2. DESTINATIONS

CREATE TABLE IF NOT EXISTS destinations (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    country TEXT NOT NULL,
    UNIQUE (name, country)
);


-- 3. ATTRACTION CATEGORIES

CREATE TABLE IF NOT EXISTS attraction_categories (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE
);


-- 4. EXPENSE CATEGORIES

CREATE TABLE IF NOT EXISTS expense_categories (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE
);


-- 5. ATTRACTIONS

CREATE TABLE IF NOT EXISTS attractions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    destination_id INTEGER NOT NULL,
    category_id INTEGER NOT NULL,
    name TEXT NOT NULL,
    price INTEGER NOT NULL CHECK (price >= 0),
    duration_minutes INTEGER NOT NULL
        CHECK (duration_minutes > 0),
    opening_time TEXT NOT NULL,
    closing_time TEXT NOT NULL,

    FOREIGN KEY (destination_id)
        REFERENCES destinations(id)
        ON DELETE RESTRICT,

    FOREIGN KEY (category_id)
        REFERENCES attraction_categories(id)
        ON DELETE RESTRICT,

    CHECK (opening_time < closing_time)
);


-- 6. ACCOMMODATIONS

CREATE TABLE IF NOT EXISTS accommodations (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    destination_id INTEGER NOT NULL,
    name TEXT NOT NULL,
    price_per_night INTEGER NOT NULL
        CHECK (price_per_night >= 0),
    capacity INTEGER NOT NULL CHECK (capacity > 0),

    FOREIGN KEY (destination_id)
        REFERENCES destinations(id)
        ON DELETE RESTRICT
);


-- 7. TRANSPORT OPTIONS

CREATE TABLE IF NOT EXISTS transport_options (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    destination_id INTEGER NOT NULL,
    name TEXT NOT NULL,
    type TEXT NOT NULL,
    price INTEGER NOT NULL CHECK (price >= 0),
    duration_minutes INTEGER NOT NULL
        CHECK (duration_minutes > 0),

    FOREIGN KEY (destination_id)
        REFERENCES destinations(id)
        ON DELETE RESTRICT
);


-- 8. TRIPS

CREATE TABLE IF NOT EXISTS trips (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    destination_id INTEGER NOT NULL,
    name TEXT NOT NULL,
    start_date TEXT NOT NULL,
    end_date TEXT NOT NULL,
    traveler_count INTEGER NOT NULL
        CHECK (traveler_count > 0),
    budget INTEGER NOT NULL CHECK (budget > 0),

    FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    FOREIGN KEY (destination_id)
        REFERENCES destinations(id)
        ON DELETE RESTRICT,

    CHECK (start_date <= end_date)
);


-- 9. TRAVEL PLANS

CREATE TABLE IF NOT EXISTS travel_plans (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    trip_id INTEGER NOT NULL,
    accommodation_id INTEGER,
    profile_type TEXT NOT NULL
        CHECK (profile_type IN (
            'ECONOMY',
            'BALANCED',
            'EXPERIENCE'
        )),
    total_cost INTEGER NOT NULL DEFAULT 0
        CHECK (total_cost >= 0),
    score REAL NOT NULL DEFAULT 0
        CHECK (score >= 0 AND score <= 1),
    valid INTEGER NOT NULL DEFAULT 0
        CHECK (valid IN (0, 1)),

    FOREIGN KEY (trip_id)
        REFERENCES trips(id)
        ON DELETE CASCADE,

    FOREIGN KEY (accommodation_id)
        REFERENCES accommodations(id)
        ON DELETE RESTRICT
);


-- 10. ITINERARY DAYS

CREATE TABLE IF NOT EXISTS itinerary_days (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    travel_plan_id INTEGER NOT NULL,
    date TEXT NOT NULL,
    available_minutes INTEGER NOT NULL
        CHECK (
            available_minutes > 0
            AND available_minutes <= 1440
        ),

    FOREIGN KEY (travel_plan_id)
        REFERENCES travel_plans(id)
        ON DELETE CASCADE,

    UNIQUE (travel_plan_id, date)
);


-- 11. ITINERARY ITEMS

CREATE TABLE IF NOT EXISTS itinerary_items (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    itinerary_day_id INTEGER NOT NULL,
    attraction_id INTEGER,
    name TEXT NOT NULL,
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL,
    cost INTEGER NOT NULL CHECK (cost >= 0),

    FOREIGN KEY (itinerary_day_id)
        REFERENCES itinerary_days(id)
        ON DELETE CASCADE,

    FOREIGN KEY (attraction_id)
        REFERENCES attractions(id)
        ON DELETE RESTRICT,

    CHECK (start_time < end_time)
);


-- 12. EXPENSES

CREATE TABLE IF NOT EXISTS expenses (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    travel_plan_id INTEGER NOT NULL,
    category_id INTEGER NOT NULL,
    description TEXT NOT NULL,
    estimated_amount INTEGER NOT NULL
        CHECK (estimated_amount >= 0),
    actual_amount INTEGER
        CHECK (actual_amount >= 0),

    FOREIGN KEY (travel_plan_id)
        REFERENCES travel_plans(id)
        ON DELETE CASCADE,

    FOREIGN KEY (category_id)
        REFERENCES expense_categories(id)
        ON DELETE RESTRICT
);


-- 13. TRAVEL CONSTRAINTS

CREATE TABLE IF NOT EXISTS travel_constraints (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    trip_id INTEGER NOT NULL,
    type TEXT NOT NULL,
    value TEXT NOT NULL,

    FOREIGN KEY (trip_id)
        REFERENCES trips(id)
        ON DELETE CASCADE
);


-- 14. PREFERENCES

CREATE TABLE IF NOT EXISTS preferences (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    trip_id INTEGER NOT NULL,
    category_id INTEGER NOT NULL,
    weight REAL NOT NULL
        CHECK (weight >= 0 AND weight <= 1),

    FOREIGN KEY (trip_id)
        REFERENCES trips(id)
        ON DELETE CASCADE,

    FOREIGN KEY (category_id)
        REFERENCES attraction_categories(id)
        ON DELETE RESTRICT,

    UNIQUE (trip_id, category_id)
);


-- 15. PLAN TRANSPORT OPTIONS

CREATE TABLE IF NOT EXISTS plan_transport_options (
    travel_plan_id INTEGER NOT NULL,
    transport_option_id INTEGER NOT NULL,

    PRIMARY KEY (travel_plan_id, transport_option_id),

    FOREIGN KEY (travel_plan_id)
        REFERENCES travel_plans(id)
        ON DELETE CASCADE,

    FOREIGN KEY (transport_option_id)
        REFERENCES transport_options(id)
        ON DELETE RESTRICT
);


-- ==========================================
-- INDEXES
-- ==========================================

CREATE INDEX IF NOT EXISTS idx_trips_user
    ON trips(user_id);

CREATE INDEX IF NOT EXISTS idx_trips_destination
    ON trips(destination_id);

CREATE INDEX IF NOT EXISTS idx_attractions_destination
    ON attractions(destination_id);

CREATE INDEX IF NOT EXISTS idx_attractions_category
    ON attractions(category_id);

CREATE INDEX IF NOT EXISTS idx_accommodations_destination
    ON accommodations(destination_id);

CREATE INDEX IF NOT EXISTS idx_transport_destination
    ON transport_options(destination_id);

CREATE INDEX IF NOT EXISTS idx_plans_trip
    ON travel_plans(trip_id);

CREATE INDEX IF NOT EXISTS idx_plans_accommodation
    ON travel_plans(accommodation_id);

CREATE INDEX IF NOT EXISTS idx_items_day
    ON itinerary_items(itinerary_day_id);

CREATE INDEX IF NOT EXISTS idx_items_attraction
    ON itinerary_items(attraction_id);

CREATE INDEX IF NOT EXISTS idx_expenses_plan
    ON expenses(travel_plan_id);

CREATE INDEX IF NOT EXISTS idx_expenses_category
    ON expenses(category_id);

CREATE INDEX IF NOT EXISTS idx_constraints_trip
    ON travel_constraints(trip_id);

CREATE INDEX IF NOT EXISTS idx_preferences_category
    ON preferences(category_id);

CREATE INDEX IF NOT EXISTS idx_plan_transport_option
    ON plan_transport_options(transport_option_id);

COMMIT;
