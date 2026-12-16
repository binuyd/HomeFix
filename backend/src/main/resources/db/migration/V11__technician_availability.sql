-- Purpose: Store recurring weekly work windows for technician profiles.
-- Tables affected: technician_availability.
-- Date: 2026-12-16

CREATE TABLE technician_availability (
    id UUID PRIMARY KEY,
    technician_id UUID NOT NULL REFERENCES technician_profile(id) ON DELETE CASCADE,
    day_of_week VARCHAR(9) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_technician_availability_day
        CHECK (day_of_week IN ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    CONSTRAINT ck_technician_availability_time_range CHECK (end_time > start_time)
);

-- Do not make technician/day unique: a technician may have separate work windows on one day.
CREATE INDEX idx_technician_availability_technician_day
    ON technician_availability(technician_id, day_of_week);
