CREATE TABLE event_operation (
    operation_key CHAR(36) NOT NULL PRIMARY KEY,
    request_hash CHAR(64) NOT NULL,
    response_json TEXT NULL
) ENGINE=InnoDB;
