ALTER TABLE item_reports ADD COLUMN color VARCHAR(80);
ALTER TABLE item_reports ADD COLUMN brand VARCHAR(120);
ALTER TABLE item_reports ADD COLUMN landmark VARCHAR(140);
ALTER TABLE item_reports ADD COLUMN distinctive_characteristics VARCHAR(1000);
ALTER TABLE item_reports ADD COLUMN latitude DOUBLE PRECISION;
ALTER TABLE item_reports ADD COLUMN longitude DOUBLE PRECISION;
ALTER TABLE item_reports ADD COLUMN time_provided BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE item_reports ALTER COLUMN image_url DROP NOT NULL;
ALTER TABLE item_reports ADD CONSTRAINT ck_item_report_coordinates
    CHECK ((latitude IS NULL AND longitude IS NULL) OR
           (latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180));

ALTER TABLE found_items ADD COLUMN visibility VARCHAR(20) NOT NULL DEFAULT 'PRIVATE';
ALTER TABLE found_items ADD CONSTRAINT ck_found_item_private_visibility CHECK (visibility = 'PRIVATE');

CREATE INDEX ix_item_reports_brand_trgm ON item_reports USING GIN (LOWER(brand) gin_trgm_ops);
CREATE INDEX ix_item_reports_color_trgm ON item_reports USING GIN (LOWER(color) gin_trgm_ops);
CREATE INDEX ix_item_reports_landmark_trgm ON item_reports USING GIN (LOWER(landmark) gin_trgm_ops);
CREATE INDEX ix_item_reports_characteristics_trgm ON item_reports USING GIN (LOWER(distinctive_characteristics) gin_trgm_ops);
CREATE INDEX ix_item_reports_city_kind_status ON item_reports (location_id, kind, status, occurred_at DESC);

CREATE TABLE item_matches (
    id UUID PRIMARY KEY,
    lost_report_id UUID NOT NULL REFERENCES lost_items(id) ON DELETE CASCADE,
    found_report_id UUID NOT NULL REFERENCES found_items(id) ON DELETE CASCADE,
    confidence_score INTEGER NOT NULL CHECK (confidence_score BETWEEN 0 AND 100),
    factor_scores VARCHAR(2000) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_item_match_report_pair UNIQUE (lost_report_id, found_report_id),
    CONSTRAINT ck_item_match_status CHECK (status IN ('POSSIBLE_MATCH', 'CLAIM_SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED', 'COMPLETED'))
);
CREATE INDEX ix_item_matches_lost_status_score ON item_matches (lost_report_id, status, confidence_score DESC);
CREATE INDEX ix_item_matches_found_status ON item_matches (found_report_id, status);

CREATE TABLE ownership_claims (
    id UUID PRIMARY KEY,
    match_id UUID NOT NULL UNIQUE REFERENCES item_matches(id) ON DELETE CASCADE,
    submitted_by_id UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
    unique_mark VARCHAR(1000) NOT NULL,
    item_contents VARCHAR(1000),
    additional_information VARCHAR(1500),
    status VARCHAR(20) NOT NULL,
    review_note VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    reviewed_at TIMESTAMPTZ,
    CONSTRAINT ck_ownership_claim_status CHECK (status IN ('SUBMITTED', 'APPROVED', 'REJECTED', 'COMPLETED'))
);
CREATE INDEX ix_claims_submitted_created ON ownership_claims (submitted_by_id, created_at DESC);
CREATE INDEX ix_claims_status_created ON ownership_claims (status, created_at DESC);

CREATE TABLE claim_messages (
    id UUID PRIMARY KEY,
    claim_id UUID NOT NULL REFERENCES ownership_claims(id) ON DELETE CASCADE,
    sender_id UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
    body VARCHAR(2000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_claim_messages_claim_created ON claim_messages (claim_id, created_at);

ALTER TABLE notifications DROP CONSTRAINT ck_notifications_type;
ALTER TABLE notifications ADD CONSTRAINT ck_notifications_type CHECK (type IN (
    'REPORT_CREATED', 'MATCH_FOUND', 'ITEM_STATUS_CHANGED', 'CLAIM_SUBMITTED',
    'CLAIM_APPROVED', 'CLAIM_REJECTED', 'CLAIM_COMPLETED'
));
