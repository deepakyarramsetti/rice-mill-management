CREATE TABLE purchases (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    purchase_number VARCHAR(40) NOT NULL,
    purchase_date DATE NOT NULL,
    supplier_id BIGINT NOT NULL,
    broker_id BIGINT NULL,
    vehicle_number VARCHAR(20) NOT NULL,
    driver_name VARCHAR(120) NULL,
    driver_mobile VARCHAR(20) NULL,
    expected_quantity_kg DECIMAL(19, 4) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    remarks VARCHAR(1000) NULL,
    rejection_reason VARCHAR(500) NULL,
    unload_warehouse_id BIGINT NULL,
    gross_weight_kg DECIMAL(19, 4) NULL,
    tare_weight_kg DECIMAL(19, 4) NULL,
    net_weight_kg DECIMAL(19, 4) NULL,
    weight_deduction_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    quality_rate_deduction DECIMAL(19, 4) NOT NULL DEFAULT 0,
    base_amount DECIMAL(19, 4) NULL,
    charge_amount DECIMAL(19, 4) NOT NULL DEFAULT 0,
    deduction_amount DECIMAL(19, 4) NOT NULL DEFAULT 0,
    payable_amount DECIMAL(19, 4) NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    completed_at TIMESTAMP(6) NULL,
    CONSTRAINT fk_purchases_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_purchases_supplier FOREIGN KEY (supplier_id) REFERENCES master_records(id),
    CONSTRAINT fk_purchases_broker FOREIGN KEY (broker_id) REFERENCES master_records(id),
    CONSTRAINT fk_purchases_warehouse FOREIGN KEY (unload_warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_purchases_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_purchases_status CHECK (status IN (
        'DRAFT', 'VEHICLE_ARRIVED', 'FIRST_WEIGHMENT_DONE', 'QUALITY_INSPECTED',
        'ACCEPTED', 'REJECTED', 'UNLOADED', 'SECOND_WEIGHMENT_DONE', 'COMPLETED', 'CANCELLED'
    )),
    CONSTRAINT ck_purchases_expected CHECK (expected_quantity_kg > 0),
    UNIQUE KEY uq_purchase_number (mill_id, purchase_number),
    INDEX ix_purchases_list (mill_id, purchase_date, status, id),
    INDEX ix_purchases_supplier (mill_id, supplier_id, purchase_date)
);

CREATE TABLE purchase_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    purchase_id BIGINT NOT NULL,
    line_number INT NOT NULL,
    variety_id BIGINT NOT NULL,
    expected_quantity_kg DECIMAL(19, 4) NOT NULL,
    rate DECIMAL(19, 4) NOT NULL,
    rate_unit VARCHAR(16) NOT NULL,
    bag_weight_kg DECIMAL(19, 4) NULL,
    bag_count BIGINT NULL,
    final_weight_kg DECIMAL(19, 4) NULL,
    payable_weight_kg DECIMAL(19, 4) NULL,
    rate_deduction DECIMAL(19, 4) NOT NULL DEFAULT 0,
    base_amount DECIMAL(19, 4) NULL,
    deduction_amount DECIMAL(19, 4) NOT NULL DEFAULT 0,
    CONSTRAINT fk_purchase_items_purchase FOREIGN KEY (purchase_id) REFERENCES purchases(id),
    CONSTRAINT fk_purchase_items_variety FOREIGN KEY (variety_id) REFERENCES master_records(id),
    CONSTRAINT ck_purchase_items_rate CHECK (rate >= 0),
    CONSTRAINT ck_purchase_items_rate_unit CHECK (rate_unit IN ('PER_KG', 'PER_QUINTAL', 'PER_BAG')),
    CONSTRAINT ck_purchase_items_expected CHECK (expected_quantity_kg > 0),
    CONSTRAINT ck_purchase_items_bag CHECK (
        (rate_unit <> 'PER_BAG') OR (bag_weight_kg IS NOT NULL AND bag_weight_kg > 0)
    ),
    UNIQUE KEY uq_purchase_item_line (purchase_id, line_number)
);

CREATE TABLE purchase_weighments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    purchase_id BIGINT NOT NULL,
    weighment_number VARCHAR(40) NOT NULL,
    sequence_number TINYINT NOT NULL,
    weight_type VARCHAR(8) NOT NULL,
    weight_kg DECIMAL(19, 4) NOT NULL,
    tare_warning BOOLEAN NOT NULL DEFAULT FALSE,
    weighed_at TIMESTAMP(6) NOT NULL,
    operator_user_id BIGINT NOT NULL,
    remarks VARCHAR(500) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_purchase_weighments_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_purchase_weighments_purchase FOREIGN KEY (purchase_id) REFERENCES purchases(id),
    CONSTRAINT fk_purchase_weighments_operator FOREIGN KEY (operator_user_id) REFERENCES users(id),
    CONSTRAINT ck_purchase_weighments_sequence CHECK (sequence_number IN (1, 2)),
    CONSTRAINT ck_purchase_weighments_type CHECK (weight_type IN ('LOADED', 'EMPTY')),
    CONSTRAINT ck_purchase_weighments_weight CHECK (weight_kg > 0),
    UNIQUE KEY uq_purchase_weighment_sequence (purchase_id, sequence_number),
    UNIQUE KEY uq_purchase_weighment_number (mill_id, weighment_number)
);

CREATE TABLE quality_deduction_rules (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(120) NOT NULL,
    metric VARCHAR(24) NOT NULL,
    minimum_value DECIMAL(9, 4) NOT NULL,
    maximum_value DECIMAL(9, 4) NOT NULL,
    effect_type VARCHAR(24) NOT NULL,
    effect_value DECIMAL(19, 4) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_quality_rules_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_quality_rules_user FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_quality_rules_metric CHECK (metric IN ('MOISTURE', 'FOREIGN_MATERIAL', 'DAMAGED_GRAIN')),
    CONSTRAINT ck_quality_rules_range CHECK (
        minimum_value >= 0 AND maximum_value > minimum_value AND maximum_value <= 100
    ),
    CONSTRAINT ck_quality_rules_effect CHECK (effect_type IN ('RATE_PER_KG', 'WEIGHT_PERCENT')),
    CONSTRAINT ck_quality_rules_effect_value CHECK (effect_value >= 0),
    UNIQUE KEY uq_quality_rule_code (mill_id, code),
    INDEX ix_quality_rules_match (mill_id, metric, active, minimum_value, maximum_value)
);

CREATE TABLE quality_inspections (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    purchase_id BIGINT NOT NULL,
    moisture_percent DECIMAL(9, 4) NOT NULL,
    foreign_material_percent DECIMAL(9, 4) NOT NULL,
    damaged_grain_percent DECIMAL(9, 4) NOT NULL,
    grade_id BIGINT NULL,
    decision VARCHAR(8) NOT NULL,
    rejection_reason VARCHAR(500) NULL,
    rate_deduction_per_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    weight_deduction_percent DECIMAL(9, 4) NOT NULL DEFAULT 0,
    matched_rules JSON NOT NULL,
    remarks VARCHAR(1000) NULL,
    inspected_by BIGINT NOT NULL,
    inspected_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_quality_inspections_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_quality_inspections_purchase FOREIGN KEY (purchase_id) REFERENCES purchases(id),
    CONSTRAINT fk_quality_inspections_grade FOREIGN KEY (grade_id) REFERENCES master_records(id),
    CONSTRAINT fk_quality_inspections_user FOREIGN KEY (inspected_by) REFERENCES users(id),
    CONSTRAINT ck_quality_inspections_decision CHECK (decision IN ('PENDING', 'ACCEPT', 'REJECT')),
    CONSTRAINT ck_quality_inspections_metrics CHECK (
        moisture_percent >= 0 AND foreign_material_percent >= 0 AND damaged_grain_percent >= 0
    ),
    CONSTRAINT ck_quality_inspections_weight_deduction CHECK (
        weight_deduction_percent >= 0 AND weight_deduction_percent < 100
    ),
    UNIQUE KEY uq_quality_inspection_purchase (purchase_id),
    INDEX ix_quality_inspections_supplier (mill_id, inspected_at, purchase_id)
);

CREATE TABLE purchase_charges (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    purchase_id BIGINT NOT NULL,
    charge_type_id BIGINT NOT NULL,
    rate_basis VARCHAR(16) NOT NULL,
    borne_by VARCHAR(16) NOT NULL,
    rate DECIMAL(19, 4) NOT NULL,
    amount DECIMAL(19, 4) NOT NULL,
    CONSTRAINT fk_purchase_charges_purchase FOREIGN KEY (purchase_id) REFERENCES purchases(id),
    CONSTRAINT fk_purchase_charges_type FOREIGN KEY (charge_type_id) REFERENCES master_records(id),
    CONSTRAINT ck_purchase_charges_basis CHECK (rate_basis IN ('FIXED', 'PER_KG', 'PER_QUINTAL', 'PERCENTAGE')),
    CONSTRAINT ck_purchase_charges_borne CHECK (borne_by IN ('MILL', 'SUPPLIER')),
    CONSTRAINT ck_purchase_charges_amount CHECK (rate >= 0 AND amount >= 0)
);

CREATE TABLE paddy_lots (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    lot_number VARCHAR(40) NOT NULL,
    purchase_id BIGINT NOT NULL,
    purchase_item_id BIGINT NOT NULL,
    supplier_id BIGINT NOT NULL,
    variety_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    received_at TIMESTAMP(6) NOT NULL,
    received_quantity_kg DECIMAL(19, 4) NOT NULL,
    available_quantity_kg DECIMAL(19, 4) NOT NULL,
    reserved_quantity_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    consumed_quantity_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    grade_id BIGINT NULL,
    moisture_percent DECIMAL(9, 4) NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT fk_paddy_lots_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_paddy_lots_purchase FOREIGN KEY (purchase_id) REFERENCES purchases(id),
    CONSTRAINT fk_paddy_lots_item FOREIGN KEY (purchase_item_id) REFERENCES purchase_items(id),
    CONSTRAINT fk_paddy_lots_supplier FOREIGN KEY (supplier_id) REFERENCES master_records(id),
    CONSTRAINT fk_paddy_lots_variety FOREIGN KEY (variety_id) REFERENCES master_records(id),
    CONSTRAINT fk_paddy_lots_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_paddy_lots_grade FOREIGN KEY (grade_id) REFERENCES master_records(id),
    CONSTRAINT ck_paddy_lots_quantity CHECK (
        received_quantity_kg > 0 AND available_quantity_kg >= 0
        AND reserved_quantity_kg >= 0 AND consumed_quantity_kg >= 0
    ),
    CONSTRAINT ck_paddy_lots_status CHECK (status IN ('AVAILABLE', 'DEPLETED', 'CANCELLED')),
    UNIQUE KEY uq_paddy_lot_number (mill_id, lot_number),
    UNIQUE KEY uq_paddy_lot_purchase_item (purchase_item_id),
    INDEX ix_paddy_lots_warehouse (mill_id, warehouse_id, status)
);

CREATE TABLE paddy_stock_transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    lot_id BIGINT NOT NULL,
    variety_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    transaction_type VARCHAR(24) NOT NULL,
    quantity_delta_kg DECIMAL(19, 4) NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    source_id BIGINT NOT NULL,
    actor_user_id BIGINT NOT NULL,
    reason VARCHAR(500) NULL,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_paddy_stock_tx_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_paddy_stock_tx_lot FOREIGN KEY (lot_id) REFERENCES paddy_lots(id),
    CONSTRAINT fk_paddy_stock_tx_variety FOREIGN KEY (variety_id) REFERENCES master_records(id),
    CONSTRAINT fk_paddy_stock_tx_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_paddy_stock_tx_actor FOREIGN KEY (actor_user_id) REFERENCES users(id),
    CONSTRAINT ck_paddy_stock_tx_type CHECK (transaction_type IN ('PURCHASE_RECEIPT', 'REVERSAL')),
    CONSTRAINT ck_paddy_stock_tx_quantity CHECK (quantity_delta_kg <> 0),
    UNIQUE KEY uq_paddy_stock_source (mill_id, source_type, source_id, transaction_type),
    INDEX ix_paddy_stock_ledger (mill_id, warehouse_id, variety_id, occurred_at, id)
);

CREATE TABLE paddy_stock_balances (
    mill_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    variety_id BIGINT NOT NULL,
    lot_id BIGINT NOT NULL,
    quantity_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (mill_id, warehouse_id, variety_id, lot_id),
    CONSTRAINT fk_paddy_stock_bal_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_paddy_stock_bal_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_paddy_stock_bal_variety FOREIGN KEY (variety_id) REFERENCES master_records(id),
    CONSTRAINT fk_paddy_stock_bal_lot FOREIGN KEY (lot_id) REFERENCES paddy_lots(id),
    CONSTRAINT ck_paddy_stock_balance CHECK (quantity_kg >= 0)
);

INSERT INTO permissions (code, description) VALUES
    ('QUALITY_RULE_MANAGE', 'Configure paddy quality deduction rules');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'QUALITY_RULE_MANAGE'
WHERE r.code IN ('ADMIN', 'MANAGER');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'PURCHASE_VIEW'
WHERE r.code = 'WEIGHBRIDGE_OPERATOR';
