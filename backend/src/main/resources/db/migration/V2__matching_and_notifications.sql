CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX ix_item_reports_title_trgm ON item_reports USING GIN (LOWER(title) gin_trgm_ops);
CREATE INDEX ix_item_reports_description_trgm ON item_reports USING GIN (LOWER(description) gin_trgm_ops);
CREATE INDEX ix_item_reports_identifying_trgm ON item_reports USING GIN (LOWER(identifying_details) gin_trgm_ops);
CREATE INDEX ix_categories_name_trgm ON categories USING GIN (LOWER(name) gin_trgm_ops);
CREATE INDEX ix_locations_name_trgm ON locations USING GIN (LOWER(name) gin_trgm_ops);
CREATE INDEX ix_cities_name_trgm ON cities USING GIN (LOWER(name) gin_trgm_ops);

CREATE TABLE dismissed_matches (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
    lost_report_id UUID NOT NULL REFERENCES lost_items(id) ON DELETE CASCADE,
    found_report_id UUID NOT NULL REFERENCES found_items(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_dismissed_match_owner_pair UNIQUE (owner_id, lost_report_id, found_report_id)
);
CREATE INDEX ix_dismissed_matches_owner ON dismissed_matches (owner_id);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
    type VARCHAR(30) NOT NULL,
    title VARCHAR(100) NOT NULL,
    message VARCHAR(500) NOT NULL,
    target_path VARCHAR(255),
    event_key VARCHAR(255) UNIQUE,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_notifications_type CHECK (type IN ('REPORT_CREATED', 'MATCH_FOUND', 'ITEM_STATUS_CHANGED'))
);
CREATE INDEX ix_notifications_user_created ON notifications (user_id, created_at DESC);
CREATE INDEX ix_notifications_unread ON notifications (user_id, created_at DESC) WHERE read_at IS NULL;
