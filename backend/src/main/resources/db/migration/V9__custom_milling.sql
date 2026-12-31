CREATE TABLE cmr_agreements (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    agreement_number VARCHAR(40) NOT NULL,
    owner_name VARCHAR(160) NOT NULL,
    owner_code VARCHAR(64) NOT NULL,
    owner_contact VARCHAR(120) NULL,
    target_otr_percent DECIMAL(9,4) NOT NULL,
    milling_charge_per_quintal DECIMAL(19,4) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_cmr_agreement_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_cmr_agreement_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_cmr_agreement_terms CHECK (
        target_otr_percent > 0 AND target_otr_percent <= 100 AND milling_charge_per_quintal >= 0
    ),
    UNIQUE KEY uq_cmr_agreement_number (mill_id, agreement_number),
    UNIQUE KEY uq_cmr_agreement_mill_id (mill_id, id),
    INDEX ix_cmr_agreement_owner (mill_id, owner_code, active)
);

CREATE TABLE cmr_agreement_entitlements (
    agreement_id BIGINT NOT NULL,
    output_category VARCHAR(16) NOT NULL,
    client_percent DECIMAL(9,4) NOT NULL,
    PRIMARY KEY (agreement_id, output_category),
    CONSTRAINT fk_cmr_entitlement_agreement FOREIGN KEY (agreement_id) REFERENCES cmr_agreements(id),
    CONSTRAINT ck_cmr_entitlement_category CHECK (
        output_category IN ('RICE', 'HUSK', 'BRAN', 'BROKEN_RICE', 'OTHER')
    ),
    CONSTRAINT ck_cmr_entitlement_percent CHECK (client_percent >= 0 AND client_percent <= 100)
);

CREATE TABLE cmr_paddy_lots (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    agreement_id BIGINT NOT NULL,
    lot_number VARCHAR(40) NOT NULL,
    variety_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    received_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    received_quantity_kg DECIMAL(19,4) NOT NULL,
    available_quantity_kg DECIMAL(19,4) NOT NULL,
    consumed_quantity_kg DECIMAL(19,4) NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT fk_cmr_lot_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_cmr_lot_agreement FOREIGN KEY (agreement_id) REFERENCES cmr_agreements(id),
    CONSTRAINT fk_cmr_lot_variety FOREIGN KEY (variety_id) REFERENCES master_records(id),
    CONSTRAINT fk_cmr_lot_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT ck_cmr_lot_quantity CHECK (
        received_quantity_kg > 0 AND available_quantity_kg >= 0 AND consumed_quantity_kg >= 0
        AND received_quantity_kg = available_quantity_kg + consumed_quantity_kg
    ),
    CONSTRAINT ck_cmr_lot_status CHECK (status IN ('AVAILABLE', 'DEPLETED')),
    UNIQUE KEY uq_cmr_lot_number (mill_id, agreement_id, lot_number),
    UNIQUE KEY uq_cmr_paddy_lot_owner (mill_id, agreement_id, id),
    INDEX ix_cmr_lot_stock (mill_id, agreement_id, warehouse_id, status)
);

CREATE TABLE cmr_paddy_transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    lot_id BIGINT NOT NULL,
    transaction_type VARCHAR(24) NOT NULL,
    quantity_delta_kg DECIMAL(19,4) NOT NULL,
    source_id BIGINT NULL,
    actor_user_id BIGINT NOT NULL,
    reason VARCHAR(500) NULL,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_cmr_paddy_tx_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_cmr_paddy_tx_lot FOREIGN KEY (lot_id) REFERENCES cmr_paddy_lots(id),
    CONSTRAINT fk_cmr_paddy_tx_actor FOREIGN KEY (actor_user_id) REFERENCES users(id),
    CONSTRAINT ck_cmr_paddy_tx_type CHECK (transaction_type IN ('RECEIPT', 'PRODUCTION_ISSUE', 'PRODUCTION_REVERSAL')),
    CONSTRAINT ck_cmr_paddy_tx_quantity CHECK (quantity_delta_kg <> 0),
    INDEX ix_cmr_paddy_ledger (mill_id, lot_id, occurred_at, id)
);

ALTER TABLE production_batches
    MODIFY COLUMN paddy_lot_id BIGINT NULL,
    ADD COLUMN cmr_paddy_lot_id BIGINT NULL AFTER paddy_lot_id,
    ADD COLUMN cmr_agreement_id BIGINT NULL AFTER cmr_paddy_lot_id,
    ADD COLUMN cmr_target_otr_percent DECIMAL(9,4) NULL AFTER cmr_agreement_id,
    ADD COLUMN cmr_actual_otr_percent DECIMAL(9,4) NULL AFTER cmr_target_otr_percent,
    ADD CONSTRAINT fk_production_batch_cmr_lot_owner
        FOREIGN KEY (mill_id, cmr_agreement_id, cmr_paddy_lot_id)
        REFERENCES cmr_paddy_lots(mill_id, agreement_id, id),
    ADD CONSTRAINT ck_production_batch_input_source CHECK (
        (paddy_lot_id IS NOT NULL AND cmr_paddy_lot_id IS NULL AND cmr_agreement_id IS NULL)
        OR (paddy_lot_id IS NULL AND cmr_paddy_lot_id IS NOT NULL AND cmr_agreement_id IS NOT NULL)
    ),
    ADD INDEX ix_production_batch_cmr (mill_id, cmr_agreement_id, production_date, status);

CREATE TABLE cmr_product_stock_balances (
    mill_id BIGINT NOT NULL,
    agreement_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity_kg DECIMAL(19,4) NOT NULL DEFAULT 0,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (mill_id, agreement_id, warehouse_id, product_id),
    CONSTRAINT fk_cmr_product_stock_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_cmr_product_stock_agreement FOREIGN KEY (agreement_id) REFERENCES cmr_agreements(id),
    CONSTRAINT fk_cmr_product_stock_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_cmr_product_stock_product FOREIGN KEY (product_id) REFERENCES master_records(id),
    CONSTRAINT ck_cmr_product_stock_quantity CHECK (quantity_kg >= 0)
);

CREATE TABLE cmr_product_stock_transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    agreement_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    production_batch_id BIGINT NULL,
    delivery_id BIGINT NULL,
    transaction_type VARCHAR(16) NOT NULL,
    quantity_delta_kg DECIMAL(19,4) NOT NULL,
    actor_user_id BIGINT NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_cmr_product_tx_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_cmr_product_tx_agreement FOREIGN KEY (agreement_id) REFERENCES cmr_agreements(id),
    CONSTRAINT fk_cmr_product_tx_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_cmr_product_tx_product FOREIGN KEY (product_id) REFERENCES master_records(id),
    CONSTRAINT fk_cmr_product_tx_batch FOREIGN KEY (production_batch_id) REFERENCES production_batches(id),
    CONSTRAINT fk_cmr_product_tx_actor FOREIGN KEY (actor_user_id) REFERENCES users(id),
    CONSTRAINT ck_cmr_product_tx_type CHECK (transaction_type IN ('PRODUCTION_OUTPUT', 'DELIVERY')),
    CONSTRAINT ck_cmr_product_tx_quantity CHECK (quantity_delta_kg <> 0),
    INDEX ix_cmr_product_ledger (mill_id, agreement_id, warehouse_id, occurred_at, id)
);

CREATE TABLE cmr_deliveries (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    agreement_id BIGINT NOT NULL,
    delivery_number VARCHAR(40) NOT NULL,
    delivery_date DATE NOT NULL,
    receipt_reference VARCHAR(120) NOT NULL,
    remarks VARCHAR(500) NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_cmr_delivery_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_cmr_delivery_agreement FOREIGN KEY (agreement_id) REFERENCES cmr_agreements(id),
    CONSTRAINT fk_cmr_delivery_creator FOREIGN KEY (created_by) REFERENCES users(id),
    UNIQUE KEY uq_cmr_delivery_number (mill_id, delivery_number),
    INDEX ix_cmr_delivery_report (mill_id, agreement_id, delivery_date, id)
);

ALTER TABLE cmr_product_stock_transactions
    ADD CONSTRAINT fk_cmr_product_tx_delivery FOREIGN KEY (delivery_id) REFERENCES cmr_deliveries(id);

CREATE TABLE cmr_delivery_lines (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    delivery_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    quantity_kg DECIMAL(19,4) NOT NULL,
    CONSTRAINT fk_cmr_delivery_line_delivery FOREIGN KEY (delivery_id) REFERENCES cmr_deliveries(id),
    CONSTRAINT fk_cmr_delivery_line_product FOREIGN KEY (product_id) REFERENCES master_records(id),
    CONSTRAINT fk_cmr_delivery_line_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT ck_cmr_delivery_line_quantity CHECK (quantity_kg > 0),
    INDEX ix_cmr_delivery_line_delivery (delivery_id, product_id)
);

CREATE TABLE cmr_milling_charges (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    agreement_id BIGINT NOT NULL,
    production_batch_id BIGINT NOT NULL,
    charge_date DATE NOT NULL,
    input_quantity_kg DECIMAL(19,4) NOT NULL,
    rate_per_quintal DECIMAL(19,4) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    settled_amount DECIMAL(19,4) NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_cmr_charge_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_cmr_charge_agreement FOREIGN KEY (agreement_id) REFERENCES cmr_agreements(id),
    CONSTRAINT fk_cmr_charge_batch FOREIGN KEY (production_batch_id) REFERENCES production_batches(id),
    CONSTRAINT ck_cmr_charge_values CHECK (
        input_quantity_kg > 0 AND rate_per_quintal >= 0 AND amount >= 0 AND settled_amount >= 0 AND settled_amount <= amount
    ),
    UNIQUE KEY uq_cmr_charge_batch (production_batch_id),
    INDEX ix_cmr_charge_outstanding (mill_id, agreement_id, charge_date)
);

CREATE TABLE cmr_charge_receipts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    agreement_id BIGINT NOT NULL,
    receipt_number VARCHAR(40) NOT NULL,
    receipt_date DATE NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    payment_mode VARCHAR(20) NOT NULL,
    reference_number VARCHAR(80) NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_cmr_charge_receipt_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_cmr_charge_receipt_agreement FOREIGN KEY (agreement_id) REFERENCES cmr_agreements(id),
    CONSTRAINT fk_cmr_charge_receipt_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_cmr_charge_receipt_amount CHECK (amount > 0),
    CONSTRAINT ck_cmr_charge_receipt_mode CHECK (payment_mode IN ('CASH', 'BANK_TRANSFER', 'UPI', 'CHEQUE', 'OTHER')),
    UNIQUE KEY uq_cmr_charge_receipt_number (mill_id, receipt_number),
    INDEX ix_cmr_charge_receipt_agreement (mill_id, agreement_id, receipt_date, id)
);

CREATE TABLE cmr_charge_receipt_allocations (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    receipt_id BIGINT NOT NULL,
    charge_id BIGINT NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_cmr_charge_allocation_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_cmr_charge_allocation_receipt FOREIGN KEY (receipt_id) REFERENCES cmr_charge_receipts(id),
    CONSTRAINT fk_cmr_charge_allocation_charge FOREIGN KEY (charge_id) REFERENCES cmr_milling_charges(id),
    CONSTRAINT ck_cmr_charge_allocation_amount CHECK (amount > 0),
    UNIQUE KEY uq_cmr_charge_allocation (receipt_id, charge_id),
    INDEX ix_cmr_charge_allocation_charge (charge_id, receipt_id)
);

INSERT INTO permissions (code, description) VALUES
    ('CMR_VIEW', 'View custom milling agreements, stock, deliveries, and receivables'),
    ('CMR_MANAGE', 'Manage custom milling agreements, receipts, and production batches'),
    ('CMR_DELIVER', 'Post custom milling product deliveries'),
    ('CMR_RECEIVE', 'Record custom milling charge receipts');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code IN ('CMR_VIEW', 'CMR_MANAGE', 'CMR_DELIVER', 'CMR_RECEIVE')
WHERE r.code IN ('ADMIN', 'MANAGER')
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code IN ('CMR_VIEW', 'CMR_RECEIVE')
WHERE r.code = 'ACCOUNTANT'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );
