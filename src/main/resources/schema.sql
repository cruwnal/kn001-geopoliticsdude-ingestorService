CREATE TABLE IF NOT EXISTS geo_events (
    id              BIGINT PRIMARY KEY,
    event_date      DATE        NOT NULL,
    event_code      VARCHAR(4)  NOT NULL,
    country_code    CHAR(2)     NOT NULL,
    region_code     VARCHAR(8)  NOT NULL
        CHECK (region_code IN ('EEUR', 'MENA', 'SSA', 'INDO-PAC', 'AMER', 'CSA')),
    severity        VARCHAR(8)  NOT NULL
        CHECK (severity IN ('CRITICAL', 'HIGH', 'ELEVATED', 'LOW')),
    actor1_name     VARCHAR(255),
    actor2_name     VARCHAR(255),
    goldstein_scale DOUBLE PRECISION,
    num_sources     INTEGER,
    avg_tone        DOUBLE PRECISION,
    latitude        DOUBLE PRECISION,
    longitude       DOUBLE PRECISION,
    location_name   VARCHAR(255),
    source_url      VARCHAR(2048)
);

CREATE INDEX IF NOT EXISTS idx_geo_events_region_severity ON geo_events (region_code, severity, event_date DESC);

CREATE TABLE IF NOT EXISTS processed_exports (
    name         VARCHAR(255) PRIMARY KEY,
    processed_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
