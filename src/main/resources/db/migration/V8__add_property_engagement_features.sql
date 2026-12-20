-- House-hunter bookmarks
CREATE TABLE saved_properties (
    user_id UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
    property_id UUID NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    saved_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, property_id)
);
CREATE INDEX idx_saved_properties_user_saved_at
    ON saved_properties(user_id, saved_at DESC);

-- Enquiries sent by house hunters to listing owners
CREATE TABLE property_enquiries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    property_id UUID NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    sender_id UUID NOT NULL REFERENCES app_users(id) ON DELETE RESTRICT,
    owner_id UUID NOT NULL REFERENCES app_users(id) ON DELETE RESTRICT,
    message VARCHAR(2000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'RESPONDED', 'CLOSED')),
    owner_response VARCHAR(2000),
    responded_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_enquiry_sender_not_owner CHECK (sender_id <> owner_id)
);
CREATE INDEX idx_property_enquiries_sender ON property_enquiries(sender_id, created_at DESC);
CREATE INDEX idx_property_enquiries_owner ON property_enquiries(owner_id, status, created_at DESC);
CREATE INDEX idx_property_enquiries_property ON property_enquiries(property_id);

-- Viewing requests and owner decisions
CREATE TABLE property_viewing_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    property_id UUID NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    requester_id UUID NOT NULL REFERENCES app_users(id) ON DELETE RESTRICT,
    owner_id UUID NOT NULL REFERENCES app_users(id) ON DELETE RESTRICT,
    requested_for TIMESTAMPTZ NOT NULL,
    message VARCHAR(1000),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED', 'COMPLETED')),
    owner_response VARCHAR(1000),
    responded_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_viewing_requester_not_owner CHECK (requester_id <> owner_id)
);
CREATE INDEX idx_viewing_requests_requester ON property_viewing_requests(requester_id, created_at DESC);
CREATE INDEX idx_viewing_requests_owner ON property_viewing_requests(owner_id, status, requested_for);
CREATE INDEX idx_viewing_requests_property ON property_viewing_requests(property_id);

-- Reports submitted by users and reviewed by administrators
CREATE TABLE property_reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    property_id UUID NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    reporter_id UUID NOT NULL REFERENCES app_users(id) ON DELETE RESTRICT,
    category VARCHAR(40) NOT NULL
        CHECK (category IN ('FRAUD', 'MISLEADING_INFORMATION', 'DUPLICATE', 'UNAVAILABLE', 'OTHER')),
    details VARCHAR(2000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'UNDER_REVIEW', 'RESOLVED', 'DISMISSED')),
    reviewed_by UUID REFERENCES app_users(id) ON DELETE RESTRICT,
    resolution_note VARCHAR(2000),
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX uk_property_report_active_user_property
    ON property_reports(property_id, reporter_id)
    WHERE status IN ('OPEN', 'UNDER_REVIEW');
CREATE INDEX idx_property_reports_status_created ON property_reports(status, created_at DESC);
CREATE INDEX idx_property_reports_reporter ON property_reports(reporter_id, created_at DESC);
