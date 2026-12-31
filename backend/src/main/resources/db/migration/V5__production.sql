ALTER TABLE paddy_stock_transactions
    DROP CHECK ck_paddy_stock_tx_type,
    ADD CONSTRAINT ck_paddy_stock_tx_type CHECK (
        transaction_type IN ('PURCHASE_RECEIPT', 'REVERSAL', 'PRODUCTION_ISSUE', 'PRODUCTION_REVERSAL')
    );

CREATE TABLE production_batches (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    batch_number VARCHAR(40) NOT NULL,
    production_date DATE NOT NULL,
    paddy_lot_id BIGINT NOT NULL,
    input_warehouse_id BIGINT NOT NULL,
    output_warehouse_id BIGINT NOT NULL,
    paddy_input_kg DECIMAL(19, 4) NOT NULL,
    production_line VARCHAR(120) NULL,
    machine_id BIGINT NULL,
    operator_name VARCHAR(120) NOT NULL,
    started_at TIMESTAMP(6) NULL,
    ended_at TIMESTAMP(6) NULL,
    remarks VARCHAR(1000) NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'IN_PROGRESS',
    process_loss_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    total_output_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    mass_balance_difference_kg DECIMAL(19, 4) NULL,
    tolerance_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    rice_yield_percent DECIMAL(9, 4) NULL,
    byproduct_yield_percent DECIMAL(9, 4) NULL,
    process_loss_percent DECIMAL(9, 4) NULL,
    cost_allocation_method VARCHAR(8) NOT NULL DEFAULT 'WEIGHT',
    paddy_cost_amount DECIMAL(19, 4) NOT NULL DEFAULT 0,
    expense_cost_amount DECIMAL(19, 4) NOT NULL DEFAULT 0,
    total_cost_amount DECIMAL(19, 4) NOT NULL DEFAULT 0,
    tolerance_review_reason VARCHAR(500) NULL,
    created_by BIGINT NOT NULL,
    reviewed_by BIGINT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    completed_at TIMESTAMP(6) NULL,
    CONSTRAINT fk_production_batch_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_production_batch_lot FOREIGN KEY (paddy_lot_id) REFERENCES paddy_lots(id),
    CONSTRAINT fk_production_batch_input_warehouse FOREIGN KEY (input_warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_production_batch_output_warehouse FOREIGN KEY (output_warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_production_batch_machine FOREIGN KEY (machine_id) REFERENCES master_records(id),
    CONSTRAINT fk_production_batch_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_production_batch_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(id),
    CONSTRAINT ck_production_batch_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_production_batch_input CHECK (paddy_input_kg > 0),
    CONSTRAINT ck_production_batch_values CHECK (
        process_loss_kg >= 0 AND total_output_kg >= 0 AND tolerance_kg >= 0
        AND paddy_cost_amount >= 0 AND expense_cost_amount >= 0 AND total_cost_amount >= 0
    ),
    CONSTRAINT ck_production_batch_cost_method CHECK (cost_allocation_method IN ('WEIGHT', 'NRV')),
    UNIQUE KEY uq_production_batch_number (mill_id, batch_number),
    INDEX ix_production_batch_report (mill_id, production_date, status, id),
    INDEX ix_production_batch_lot (mill_id, paddy_lot_id, status)
);

CREATE TABLE production_outputs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    output_category VARCHAR(16) NOT NULL,
    product_id BIGINT NOT NULL,
    quantity_kg DECIMAL(19, 4) NOT NULL,
    grade_id BIGINT NULL,
    bag_count BIGINT NOT NULL DEFAULT 0,
    bag_type_id BIGINT NULL,
    packaging_pieces BIGINT NOT NULL DEFAULT 0,
    nrv_per_kg DECIMAL(19, 4) NULL,
    allocated_cost DECIMAL(19, 4) NOT NULL DEFAULT 0,
    unit_cost DECIMAL(19, 4) NOT NULL DEFAULT 0,
    CONSTRAINT fk_production_output_batch FOREIGN KEY (batch_id) REFERENCES production_batches(id),
    CONSTRAINT fk_production_output_product FOREIGN KEY (product_id) REFERENCES master_records(id),
    CONSTRAINT fk_production_output_grade FOREIGN KEY (grade_id) REFERENCES master_records(id),
    CONSTRAINT fk_production_output_packaging FOREIGN KEY (bag_type_id) REFERENCES master_records(id),
    CONSTRAINT ck_production_output_category CHECK (
        output_category IN ('RICE', 'HUSK', 'BRAN', 'BROKEN_RICE', 'OTHER')
    ),
    CONSTRAINT ck_production_output_values CHECK (
        quantity_kg > 0 AND bag_count >= 0 AND packaging_pieces >= 0
        AND (nrv_per_kg IS NULL OR nrv_per_kg >= 0)
        AND allocated_cost >= 0 AND unit_cost >= 0
    ),
    INDEX ix_production_output_product (product_id, batch_id)
);

CREATE TABLE production_batch_expenses (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    expense_category VARCHAR(16) NOT NULL,
    description VARCHAR(160) NOT NULL,
    amount DECIMAL(19, 4) NOT NULL,
    CONSTRAINT fk_production_expense_batch FOREIGN KEY (batch_id) REFERENCES production_batches(id),
    CONSTRAINT ck_production_expense_category CHECK (
        expense_category IN ('ELECTRICITY', 'LABOUR', 'PACKAGING', 'OTHER')
    ),
    CONSTRAINT ck_production_expense_amount CHECK (amount >= 0),
    INDEX ix_production_expense_batch (batch_id)
);

CREATE TABLE product_stock_balances (
    mill_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    average_cost_per_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (mill_id, warehouse_id, product_id),
    CONSTRAINT fk_product_stock_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_product_stock_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_product_stock_product FOREIGN KEY (product_id) REFERENCES master_records(id),
    CONSTRAINT ck_product_stock_values CHECK (quantity_kg >= 0 AND average_cost_per_kg >= 0)
);

CREATE TABLE product_stock_transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    batch_id BIGINT NULL,
    opening_balance_entry_id BIGINT NULL,
    transaction_type VARCHAR(24) NOT NULL,
    quantity_delta_kg DECIMAL(19, 4) NOT NULL,
    unit_cost_per_kg DECIMAL(19, 4) NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_product_stock_tx_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_product_stock_tx_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_product_stock_tx_product FOREIGN KEY (product_id) REFERENCES master_records(id),
    CONSTRAINT fk_product_stock_tx_batch FOREIGN KEY (batch_id) REFERENCES production_batches(id),
    CONSTRAINT fk_product_stock_tx_opening FOREIGN KEY (opening_balance_entry_id) REFERENCES opening_balance_entries(id),
    CONSTRAINT ck_product_stock_tx_type CHECK (transaction_type IN ('OPENING_BALANCE', 'PRODUCTION_OUTPUT')),
    CONSTRAINT ck_product_stock_tx_source CHECK (
        (transaction_type = 'OPENING_BALANCE' AND batch_id IS NULL AND opening_balance_entry_id IS NOT NULL)
        OR (transaction_type = 'PRODUCTION_OUTPUT' AND batch_id IS NOT NULL AND opening_balance_entry_id IS NULL)
    ),
    CONSTRAINT ck_product_stock_tx_values CHECK (quantity_delta_kg > 0 AND unit_cost_per_kg >= 0),
    UNIQUE KEY uq_product_stock_batch_output (batch_id, product_id, warehouse_id),
    UNIQUE KEY uq_product_stock_opening_entry (opening_balance_entry_id),
    INDEX ix_product_stock_ledger (mill_id, warehouse_id, product_id, occurred_at, id)
);

CREATE TABLE packaging_stock_balances (
    mill_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    packaging_id BIGINT NOT NULL,
    pieces BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (mill_id, warehouse_id, packaging_id),
    CONSTRAINT fk_packaging_stock_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_packaging_stock_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_packaging_stock_master FOREIGN KEY (packaging_id) REFERENCES master_records(id),
    CONSTRAINT ck_packaging_stock_pieces CHECK (pieces >= 0)
);

CREATE TABLE packaging_stock_transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    packaging_id BIGINT NOT NULL,
    transaction_type VARCHAR(32) NOT NULL,
    quantity_delta_pieces BIGINT NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    source_id BIGINT NOT NULL,
    actor_user_id BIGINT NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_packaging_stock_tx_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_packaging_stock_tx_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_packaging_stock_tx_master FOREIGN KEY (packaging_id) REFERENCES master_records(id),
    CONSTRAINT fk_packaging_stock_tx_actor FOREIGN KEY (actor_user_id) REFERENCES users(id),
    CONSTRAINT ck_packaging_stock_tx_type CHECK (
        transaction_type IN ('OPENING_BALANCE', 'PRODUCTION_CONSUMPTION')
    ),
    CONSTRAINT ck_packaging_stock_tx_quantity CHECK (quantity_delta_pieces <> 0),
    UNIQUE KEY uq_packaging_stock_source (source_type, source_id, packaging_id, warehouse_id),
    INDEX ix_packaging_stock_ledger (mill_id, warehouse_id, packaging_id, occurred_at, id)
);

INSERT INTO product_stock_balances (mill_id, warehouse_id, product_id, quantity_kg, average_cost_per_kg)
SELECT e.mill_id, e.warehouse_id, e.master_record_id, SUM(e.quantity_kg), 0
FROM opening_balance_entries e
JOIN master_records r ON r.id = e.master_record_id AND r.record_type = 'PRODUCT'
WHERE e.balance_type = 'STOCK' AND e.quantity_kg IS NOT NULL
GROUP BY e.mill_id, e.warehouse_id, e.master_record_id;

INSERT INTO product_stock_transactions (
    mill_id, warehouse_id, product_id, opening_balance_entry_id, transaction_type,
    quantity_delta_kg, unit_cost_per_kg, occurred_at
)
SELECT e.mill_id, e.warehouse_id, e.master_record_id, e.id, 'OPENING_BALANCE',
       e.quantity_kg, 0, e.created_at
FROM opening_balance_entries e
JOIN master_records r ON r.id = e.master_record_id AND r.record_type = 'PRODUCT'
WHERE e.balance_type = 'STOCK' AND e.quantity_kg > 0;

INSERT INTO packaging_stock_balances (mill_id, warehouse_id, packaging_id, pieces)
SELECT e.mill_id, e.warehouse_id, e.master_record_id, SUM(e.pieces)
FROM opening_balance_entries e
JOIN master_records r ON r.id = e.master_record_id AND r.record_type = 'PACKAGING'
WHERE e.balance_type = 'STOCK' AND e.pieces IS NOT NULL
GROUP BY e.mill_id, e.warehouse_id, e.master_record_id;

INSERT INTO packaging_stock_transactions (
    mill_id, warehouse_id, packaging_id, transaction_type, quantity_delta_pieces,
    source_type, source_id, actor_user_id, occurred_at
)
SELECT e.mill_id, e.warehouse_id, e.master_record_id, 'OPENING_BALANCE', e.pieces,
       'OPENING_BALANCE', e.id, e.created_by, e.created_at
FROM opening_balance_entries e
JOIN master_records r ON r.id = e.master_record_id AND r.record_type = 'PACKAGING'
WHERE e.balance_type = 'STOCK' AND e.pieces > 0;

INSERT INTO permissions (code, description) VALUES
    ('PRODUCTION_REPORT_VIEW', 'View production reports and cost details');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
WHERE r.code = 'ADMIN' AND p.code = 'PRODUCTION_REPORT_VIEW';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
WHERE r.code = 'MANAGER' AND p.code = 'PRODUCTION_REPORT_VIEW';
