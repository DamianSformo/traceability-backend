ALTER TABLE event_item
    ADD COLUMN location_before_id INT NULL,
    ADD COLUMN location_before_name VARCHAR(100) NULL,
    ADD COLUMN location_after_id INT NULL,
    ADD COLUMN location_after_name VARCHAR(100) NULL;
