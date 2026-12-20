
-- Exact geographic coordinates for property listings
ALTER TABLE properties
    ADD COLUMN latitude NUMERIC(10, 7),
    ADD COLUMN longitude NUMERIC(10, 7);

-- Validate latitude and longitude ranges
ALTER TABLE properties
    ADD CONSTRAINT chk_properties_latitude
        CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT chk_properties_longitude
        CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180);

-- Coordinates must either both be provided or both be absent
ALTER TABLE properties
    ADD CONSTRAINT chk_properties_coordinates_pair
        CHECK (
            (latitude IS NULL AND longitude IS NULL)
                OR
            (latitude IS NOT NULL AND longitude IS NOT NULL)
            );
