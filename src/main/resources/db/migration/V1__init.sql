CREATE TABLE category (
    id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE supplier (
    id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL UNIQUE,
    web VARCHAR(255),
    phone VARCHAR(30),
    address VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE location (
    id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE qr (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(50) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE product (
    id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL UNIQUE,
    category_id INT NULL,
    base_unit VARCHAR(10) NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category(id),
    INDEX idx_product_active (active),
    INDEX idx_product_base_unit (base_unit)
) ENGINE=InnoDB;

CREATE TABLE product_supplier (
    product_id INT NOT NULL,
    supplier_id INT NOT NULL,
    PRIMARY KEY (product_id, supplier_id),
    CONSTRAINT fk_product_supplier_product FOREIGN KEY (product_id) REFERENCES product(id),
    CONSTRAINT fk_product_supplier_supplier FOREIGN KEY (supplier_id) REFERENCES supplier(id)
) ENGINE=InnoDB;

CREATE TABLE event (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role ENUM('CREACION', 'CREACION_ITEM', 'TRANSFORMACION', 'CONSUMO', 'DESCARTE', 'AJUSTE_POSITIVO', 'AJUSTE_NEGATIVO', 'CAMBIO_UBICACION') NOT NULL,
    event_date DATETIME NOT NULL,
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE batch (
    id INT PRIMARY KEY AUTO_INCREMENT,
    product_id INT NOT NULL,
    supplier_id INT NULL,
    intake_date DATE NOT NULL,
    original_quantity DECIMAL(12,3) NOT NULL,
    price DECIMAL(12,2),
    active TINYINT(1) NOT NULL DEFAULT 1,
    original_expiration_date DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_batch_product FOREIGN KEY (product_id) REFERENCES product(id),
    CONSTRAINT fk_batch_supplier FOREIGN KEY (supplier_id) REFERENCES supplier(id),
    INDEX idx_batch_product (product_id),
    INDEX idx_batch_date (intake_date)
) ENGINE=InnoDB;

CREATE TABLE item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    product_id INT NOT NULL,
    batch_id INT NULL,
    initial_quantity DECIMAL(12,3) NOT NULL,
    current_quantity DECIMAL(12,3) NOT NULL,
    location_id INT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_date DATETIME NOT NULL,
    expiration_date DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    qr_id BIGINT NULL,
    CONSTRAINT fk_item_product FOREIGN KEY (product_id) REFERENCES product(id),
    CONSTRAINT fk_item_batch FOREIGN KEY (batch_id) REFERENCES batch(id),
    CONSTRAINT fk_item_location FOREIGN KEY (location_id) REFERENCES location(id),
    CONSTRAINT fk_item_qr FOREIGN KEY (qr_id) REFERENCES qr(id),
    CONSTRAINT chk_item_current_quantity CHECK (current_quantity >= 0),
    INDEX idx_item_product (product_id),
    INDEX idx_item_batch (batch_id),
    INDEX idx_item_location (location_id),
    INDEX idx_item_expiration (expiration_date)
) ENGINE=InnoDB;

CREATE TABLE event_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    quantity DECIMAL(12,3) NOT NULL,
    quantity_before DECIMAL(12,3) NULL,
    quantity_after DECIMAL(12,3) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_eventitem_event FOREIGN KEY (event_id) REFERENCES event(id),
    CONSTRAINT fk_eventitem_item FOREIGN KEY (item_id) REFERENCES item(id),
    INDEX idx_eventitem_event (event_id),
    INDEX idx_eventitem_item (item_id)
) ENGINE=InnoDB;

CREATE OR REPLACE VIEW vw_product_stock AS
SELECT
    p.id AS product_id,
    p.name AS product_name,
    p.base_unit AS unit,
    SUM(i.current_quantity) AS available_quantity
FROM product p
JOIN item i ON i.product_id = p.id
WHERE i.active = 1
GROUP BY p.id, p.name, p.base_unit;

CREATE OR REPLACE VIEW vw_items_expiring_soon AS
SELECT
    i.id AS item_id,
    p.name AS product,
    i.current_quantity,
    p.base_unit AS unit,
    i.expiration_date,
    l.name AS location,
    DATEDIFF(i.expiration_date, CURDATE()) AS days_remaining
FROM item i
JOIN product p ON p.id = i.product_id
LEFT JOIN location l ON l.id = i.location_id
WHERE i.expiration_date IS NOT NULL
  AND i.active = 1
ORDER BY i.expiration_date ASC;
