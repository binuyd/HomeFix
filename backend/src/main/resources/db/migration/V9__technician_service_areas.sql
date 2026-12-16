-- Purpose: Store declared technician service locations and their coverage radii.
-- Tables affected: technician_service_area.
-- Date: 2026-12-16

CREATE TABLE technician_service_area (
    id UUID PRIMARY KEY,
    technician_id UUID NOT NULL REFERENCES technician_profile(id) ON DELETE CASCADE,
    label VARCHAR(100) NOT NULL,
    base_lat DOUBLE PRECISION NOT NULL,
    base_lng DOUBLE PRECISION NOT NULL,
    radius_km DOUBLE PRECISION NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_technician_service_area_latitude CHECK (base_lat BETWEEN -90 AND 90),
    CONSTRAINT ck_technician_service_area_longitude CHECK (base_lng BETWEEN -180 AND 180),
    CONSTRAINT ck_technician_service_area_radius CHECK (radius_km > 0)
);

-- A technician may declare several locations, so this foreign key is intentionally not unique.
CREATE INDEX idx_technician_service_area_technician
    ON technician_service_area(technician_id);
