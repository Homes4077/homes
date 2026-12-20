
-- 1. Application users
CREATE TABLE app_users (
                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                           email VARCHAR(255) NOT NULL UNIQUE,
                           password_hash VARCHAR(255) NOT NULL,
                           first_name VARCHAR(100) NOT NULL,
                           last_name VARCHAR(100) NOT NULL,
                           phone_number VARCHAR(20),
                           is_active BOOLEAN NOT NULL DEFAULT TRUE,
                           created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                           updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. User roles
CREATE TABLE user_roles (
                            user_id UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
                            role VARCHAR(30) NOT NULL
                                CHECK (role IN ('HOUSE_HUNTER', 'LANDLORD', 'AGENT', 'ADMIN')),
                            PRIMARY KEY (user_id, role)
);

-- 3. Properties
CREATE TABLE properties (
                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            created_by UUID NOT NULL REFERENCES app_users(id),
                            title VARCHAR(200) NOT NULL,
                            description TEXT,
                            listing_type VARCHAR(10) NOT NULL
                                CHECK (listing_type IN ('RENT', 'SALE')),
                            property_type VARCHAR(50) NOT NULL,
                            price NUMERIC(14, 2) NOT NULL CHECK (price > 0),
                            currency CHAR(3) NOT NULL DEFAULT 'KES',
                            bedrooms INTEGER CHECK (bedrooms >= 0),
                            bathrooms NUMERIC(4, 1) CHECK (bathrooms >= 0),
                            county VARCHAR(100) NOT NULL,
                            town VARCHAR(100) NOT NULL,
                            neighbourhood VARCHAR(150),
                            street_address VARCHAR(255),
                            status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
                                CHECK (status IN ('DRAFT', 'PUBLISHED', 'RENTED', 'SOLD', 'ARCHIVED')),
                            created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 4. Search indexes
CREATE INDEX idx_properties_county ON properties(county);
CREATE INDEX idx_properties_town ON properties(town);
CREATE INDEX idx_properties_status ON properties(status);
CREATE INDEX idx_properties_listing_type ON properties(listing_type);
CREATE INDEX idx_properties_created_by ON properties(created_by);
