ALTER TABLE properties
DROP CONSTRAINT properties_status_check;

ALTER TABLE properties
    ADD CONSTRAINT chk_properties_status
        CHECK (
            status IN (
                       'DRAFT',
                       'PUBLISHED',
                       'RENTED',
                       'SOLD',
                       'ARCHIVED',
                       'SUSPENDED'
                )
            );