CREATE TABLE inspections (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    package_id VARCHAR(100) NOT NULL,

    image_path TEXT NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_inspection_status
        CHECK (status IN (
            'PENDING',
            'PROCESSING',
            'FLAGGED',
            'CLEARED',
            'FAILED'
        ))
);