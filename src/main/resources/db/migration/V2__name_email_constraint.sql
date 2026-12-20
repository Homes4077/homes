ALTER TABLE app_users
DROP CONSTRAINT app_users_email_key;

ALTER TABLE app_users
    ADD CONSTRAINT uk_app_users_email UNIQUE (email);