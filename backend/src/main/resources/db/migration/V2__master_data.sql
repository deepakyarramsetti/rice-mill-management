CREATE TABLE master_records (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    record_type VARCHAR(32) NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(160) NOT NULL,
    details JSON NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version INT NOT NULL DEFAULT 0,
    created_by BIGINT NOT NULL,
    updated_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at TIMESTAMP(6) NULL,
    CONSTRAINT fk_master_records_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_master_records_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_master_records_updated_by FOREIGN KEY (updated_by) REFERENCES users(id),
    CONSTRAINT ck_master_record_version CHECK (version >= 0),
    UNIQUE KEY uq_master_record_code (mill_id, record_type, code),
    INDEX ix_master_records_list (mill_id, record_type, deleted_at, active, name, id)
);

CREATE TABLE opening_balance_import_batches (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    uploaded_by BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL,
    row_count INT NOT NULL,
    valid_rows INT NOT NULL,
    error_rows INT NOT NULL,
    rows_json JSON NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    committed_at TIMESTAMP(6) NULL,
    CONSTRAINT fk_opening_import_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_opening_import_user FOREIGN KEY (uploaded_by) REFERENCES users(id),
    CONSTRAINT ck_opening_import_status CHECK (status IN ('PREVIEWED', 'COMMITTED')),
    CONSTRAINT ck_opening_import_counts CHECK (row_count >= 0 AND valid_rows >= 0 AND error_rows >= 0),
    INDEX ix_opening_import_mill_created (mill_id, created_at)
);

CREATE TABLE opening_balance_entries (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    balance_type VARCHAR(16) NOT NULL,
    master_record_id BIGINT NOT NULL,
    warehouse_id BIGINT NULL,
    amount DECIMAL(19, 4) NULL,
    direction VARCHAR(2) NULL,
    quantity_kg DECIMAL(19, 4) NULL,
    bag_count BIGINT NULL,
    pieces BIGINT NULL,
    import_batch_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    warehouse_key BIGINT GENERATED ALWAYS AS (IFNULL(warehouse_id, 0)) STORED,
    CONSTRAINT fk_opening_balance_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_opening_balance_master FOREIGN KEY (master_record_id) REFERENCES master_records(id),
    CONSTRAINT fk_opening_balance_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_opening_balance_batch FOREIGN KEY (import_batch_id) REFERENCES opening_balance_import_batches(id),
    CONSTRAINT fk_opening_balance_user FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_opening_balance_type CHECK (balance_type IN ('SUPPLIER', 'CUSTOMER', 'STOCK')),
    CONSTRAINT ck_opening_balance_direction CHECK (direction IS NULL OR direction IN ('DR', 'CR')),
    CONSTRAINT ck_opening_balance_values CHECK (
        (balance_type IN ('SUPPLIER', 'CUSTOMER') AND amount IS NOT NULL AND amount >= 0
            AND direction IS NOT NULL AND quantity_kg IS NULL AND bag_count IS NULL AND pieces IS NULL
            AND warehouse_id IS NULL)
        OR
        (balance_type = 'STOCK' AND amount IS NULL AND direction IS NULL AND warehouse_id IS NOT NULL
            AND (bag_count IS NULL OR bag_count >= 0)
            AND (pieces IS NULL OR pieces >= 0)
            AND ((quantity_kg IS NOT NULL AND quantity_kg >= 0 AND pieces IS NULL)
                OR (pieces IS NOT NULL AND pieces >= 0 AND quantity_kg IS NULL)))
    ),
    UNIQUE KEY uq_opening_balance (mill_id, balance_type, master_record_id, warehouse_key),
    INDEX ix_opening_balance_master (mill_id, master_record_id, balance_type)
);

INSERT INTO permissions (code, description) VALUES
    ('MASTER_DATA_VIEW', 'View master data'),
    ('MASTER_DATA_MANAGE', 'Create, update, and deactivate master data'),
    ('OPENING_BALANCE_IMPORT', 'Preview and commit opening balance imports');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'ADMIN' AND p.code IN ('MASTER_DATA_VIEW', 'MASTER_DATA_MANAGE', 'OPENING_BALANCE_IMPORT');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code IN ('MASTER_DATA_VIEW', 'MASTER_DATA_MANAGE', 'OPENING_BALANCE_IMPORT')
WHERE r.code = 'MANAGER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code IN ('MASTER_DATA_VIEW', 'MASTER_DATA_MANAGE')
WHERE r.code = 'STOREKEEPER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code = 'MASTER_DATA_VIEW'
WHERE r.code IN ('ACCOUNTANT', 'SALES_USER');
