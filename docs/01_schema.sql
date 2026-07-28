-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Table: workout_sessions
CREATE TABLE workout_sessions (
    id UUID PRIMARY KEY,                   -- Generated on Android device
    phase INTEGER NOT NULL,                -- e.g., 1 (Force Base), 2 (Max Strength)
    name VARCHAR(255) NOT NULL,            -- e.g., "Heavy Lower Body"
    date TIMESTAMP WITH TIME ZONE NOT NULL,
    rpe INTEGER,                           -- Rate of Perceived Exertion (1-10)
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    deleted_at TIMESTAMP WITH TIME ZONE    -- NULL means active, populated means deleted
);

-- Table: exercise_sets
CREATE TABLE exercise_sets (
    id UUID PRIMARY KEY,
    workout_session_id UUID NOT NULL REFERENCES workout_sessions(id) ON DELETE CASCADE,
    exercise_name VARCHAR(255) NOT NULL,   -- e.g., "Bulgarian Split Squat"
    weight NUMERIC(5, 2),                  -- in kg
    reps INTEGER,
    duration_seconds INTEGER,              -- used for sprints/holds (e.g., 10s max sprint)
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- Table: health_metrics (Watch data)
CREATE TABLE health_metrics (
    id UUID PRIMARY KEY,
    date TIMESTAMP WITH TIME ZONE NOT NULL UNIQUE,
    resting_heart_rate INTEGER,            -- Alert if spiked >5bpm
    sleep_minutes INTEGER,                 -- Target: >480 (8 hours)
    active_calories INTEGER,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- Indexes to speed up Sync queries (searching by updated_at)
CREATE INDEX idx_workout_sessions_updated_at ON workout_sessions(updated_at);
CREATE INDEX idx_exercise_sets_updated_at ON exercise_sets(updated_at);
CREATE INDEX idx_health_metrics_updated_at ON health_metrics(updated_at);