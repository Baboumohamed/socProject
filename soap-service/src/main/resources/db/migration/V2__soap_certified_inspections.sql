ALTER TABLE garage_verification ADD COLUMN IF NOT EXISTS license_number VARCHAR(80);

CREATE TABLE IF NOT EXISTS certified_inspections (
    record_id VARCHAR(64) PRIMARY KEY,
    ticket_id VARCHAR(64) NOT NULL UNIQUE,
    garage_id VARCHAR(64) NOT NULL REFERENCES garage_verification(garage_id),
    vehicle_vin VARCHAR(32) NOT NULL DEFAULT '',
    overall_verdict VARCHAR(30) NOT NULL,
    inspector_name VARCHAR(120) NOT NULL DEFAULT '',
    certified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
