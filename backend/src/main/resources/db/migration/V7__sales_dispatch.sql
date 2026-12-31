CREATE TABLE sales_orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    order_number VARCHAR(40) NOT NULL,
    customer_id BIGINT NOT NULL,
    order_date DATE NOT NULL,
    delivery_date DATE NULL,
    payment_terms VARCHAR(500) NULL,
    remarks VARCHAR(1000) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    subtotal_amount DECIMAL(19,4) NOT NULL,
    discount_amount DECIMAL(19,4) NOT NULL,
    tax_amount DECIMAL(19,4) NOT NULL,
    total_amount DECIMAL(19,4) NOT NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_sales_order_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_sales_order_customer FOREIGN KEY (customer_id) REFERENCES master_records(id),
    CONSTRAINT fk_sales_order_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_sales_order_status CHECK (status IN ('OPEN', 'PARTIALLY_DISPATCHED', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_sales_order_amounts CHECK (
        subtotal_amount >= 0 AND discount_amount >= 0 AND tax_amount >= 0 AND total_amount >= 0
    ),
    UNIQUE KEY uq_sales_order_number (mill_id, order_number),
    INDEX ix_sales_order_list (mill_id, order_date, status, id)
);

CREATE TABLE sales_order_lines (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sales_order_id BIGINT NOT NULL,
    line_number INT NOT NULL,
    product_id BIGINT NOT NULL,
    grade_id BIGINT NULL,
    warehouse_id BIGINT NOT NULL,
    quantity_kg DECIMAL(19,4) NOT NULL,
    dispatched_quantity_kg DECIMAL(19,4) NOT NULL DEFAULT 0,
    dispatched_discount_amount DECIMAL(19,4) NOT NULL DEFAULT 0,
    rate_per_kg DECIMAL(19,4) NOT NULL,
    discount_amount DECIMAL(19,4) NOT NULL DEFAULT 0,
    hsn_code VARCHAR(8) NOT NULL,
    tax_rate DECIMAL(9,4) NOT NULL,
    taxable_amount DECIMAL(19,4) NOT NULL,
    tax_amount DECIMAL(19,4) NOT NULL,
    line_total DECIMAL(19,4) NOT NULL,
    CONSTRAINT fk_sales_line_order FOREIGN KEY (sales_order_id) REFERENCES sales_orders(id),
    CONSTRAINT fk_sales_line_product FOREIGN KEY (product_id) REFERENCES master_records(id),
    CONSTRAINT fk_sales_line_grade FOREIGN KEY (grade_id) REFERENCES master_records(id),
    CONSTRAINT fk_sales_line_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT ck_sales_line_values CHECK (
        quantity_kg > 0 AND dispatched_quantity_kg >= 0 AND dispatched_quantity_kg <= quantity_kg
        AND dispatched_discount_amount >= 0 AND dispatched_discount_amount <= discount_amount
        AND rate_per_kg >= 0 AND discount_amount >= 0 AND tax_rate >= 0
        AND taxable_amount >= 0 AND tax_amount >= 0 AND line_total >= 0
    ),
    UNIQUE KEY uq_sales_line_number (sales_order_id, line_number),
    INDEX ix_sales_line_product (product_id, warehouse_id)
);

CREATE TABLE sales_dispatches (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    dispatch_number VARCHAR(40) NOT NULL,
    sales_order_id BIGINT NOT NULL,
    dispatch_date DATE NOT NULL,
    vehicle_number VARCHAR(20) NOT NULL,
    driver_name VARCHAR(120) NULL,
    gross_weight_kg DECIMAL(19,4) NOT NULL,
    tare_weight_kg DECIMAL(19,4) NOT NULL,
    net_weight_kg DECIMAL(19,4) NOT NULL,
    eway_bill_number VARCHAR(32) NULL,
    remarks VARCHAR(1000) NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_sales_dispatch_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_sales_dispatch_order FOREIGN KEY (sales_order_id) REFERENCES sales_orders(id),
    CONSTRAINT fk_sales_dispatch_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_sales_dispatch_weights CHECK (
        gross_weight_kg >= tare_weight_kg AND tare_weight_kg >= 0
        AND net_weight_kg = gross_weight_kg - tare_weight_kg AND net_weight_kg > 0
    ),
    UNIQUE KEY uq_sales_dispatch_number (mill_id, dispatch_number),
    INDEX ix_sales_dispatch_order (sales_order_id, dispatch_date, id)
);

CREATE TABLE sales_dispatch_lines (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    dispatch_id BIGINT NOT NULL,
    sales_order_line_id BIGINT NOT NULL,
    quantity_kg DECIMAL(19,4) NOT NULL,
    unit_cost_per_kg DECIMAL(19,4) NOT NULL,
    CONSTRAINT fk_sales_dispatch_line_dispatch FOREIGN KEY (dispatch_id) REFERENCES sales_dispatches(id),
    CONSTRAINT fk_sales_dispatch_line_order_line FOREIGN KEY (sales_order_line_id) REFERENCES sales_order_lines(id),
    CONSTRAINT ck_sales_dispatch_line_values CHECK (quantity_kg > 0 AND unit_cost_per_kg >= 0),
    UNIQUE KEY uq_sales_dispatch_order_line (dispatch_id, sales_order_line_id)
);

CREATE TABLE sales_invoices (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    invoice_number VARCHAR(40) NOT NULL,
    sales_order_id BIGINT NOT NULL,
    dispatch_id BIGINT NOT NULL,
    invoice_date DATE NOT NULL,
    customer_id BIGINT NOT NULL,
    customer_gstin VARCHAR(15) NULL,
    customer_state_code CHAR(2) NULL,
    mill_state_code CHAR(2) NOT NULL,
    subtotal_amount DECIMAL(19,4) NOT NULL,
    discount_amount DECIMAL(19,4) NOT NULL,
    taxable_amount DECIMAL(19,4) NOT NULL,
    cgst_amount DECIMAL(19,4) NOT NULL,
    sgst_amount DECIMAL(19,4) NOT NULL,
    igst_amount DECIMAL(19,4) NOT NULL,
    round_off_amount DECIMAL(19,4) NOT NULL,
    total_amount DECIMAL(19,2) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_sales_invoice_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_sales_invoice_order FOREIGN KEY (sales_order_id) REFERENCES sales_orders(id),
    CONSTRAINT fk_sales_invoice_dispatch FOREIGN KEY (dispatch_id) REFERENCES sales_dispatches(id),
    CONSTRAINT fk_sales_invoice_customer FOREIGN KEY (customer_id) REFERENCES master_records(id),
    CONSTRAINT ck_sales_invoice_status CHECK (status IN ('POSTED', 'CANCELLED')),
    UNIQUE KEY uq_sales_invoice_number (mill_id, invoice_number),
    UNIQUE KEY uq_sales_invoice_dispatch (dispatch_id),
    INDEX ix_sales_invoice_customer_date (mill_id, customer_id, invoice_date, id)
);

CREATE TABLE sales_invoice_lines (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    invoice_id BIGINT NOT NULL,
    sales_order_line_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    hsn_code VARCHAR(8) NOT NULL,
    quantity_kg DECIMAL(19,4) NOT NULL,
    rate_per_kg DECIMAL(19,4) NOT NULL,
    discount_amount DECIMAL(19,4) NOT NULL,
    taxable_amount DECIMAL(19,4) NOT NULL,
    tax_rate DECIMAL(9,4) NOT NULL,
    cgst_rate DECIMAL(9,4) NOT NULL,
    sgst_rate DECIMAL(9,4) NOT NULL,
    igst_rate DECIMAL(9,4) NOT NULL,
    cgst_amount DECIMAL(19,4) NOT NULL,
    sgst_amount DECIMAL(19,4) NOT NULL,
    igst_amount DECIMAL(19,4) NOT NULL,
    line_total DECIMAL(19,4) NOT NULL,
    CONSTRAINT fk_sales_invoice_line_invoice FOREIGN KEY (invoice_id) REFERENCES sales_invoices(id),
    CONSTRAINT fk_sales_invoice_line_order_line FOREIGN KEY (sales_order_line_id) REFERENCES sales_order_lines(id),
    CONSTRAINT fk_sales_invoice_line_product FOREIGN KEY (product_id) REFERENCES master_records(id),
    CONSTRAINT fk_sales_invoice_line_warehouse FOREIGN KEY (warehouse_id) REFERENCES master_records(id),
    CONSTRAINT ck_sales_invoice_line_values CHECK (
        quantity_kg > 0 AND rate_per_kg >= 0 AND discount_amount >= 0 AND taxable_amount >= 0
        AND tax_rate >= 0 AND cgst_rate >= 0 AND sgst_rate >= 0 AND igst_rate >= 0
        AND cgst_amount >= 0 AND sgst_amount >= 0 AND igst_amount >= 0 AND line_total >= 0
    ),
    INDEX ix_sales_invoice_line_product (product_id, warehouse_id)
);

CREATE TABLE sales_returns (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    return_number VARCHAR(40) NOT NULL,
    invoice_id BIGINT NOT NULL,
    return_date DATE NOT NULL,
    reason VARCHAR(500) NOT NULL,
    credit_amount DECIMAL(19,4) NOT NULL DEFAULT 0,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_sales_return_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_sales_return_invoice FOREIGN KEY (invoice_id) REFERENCES sales_invoices(id),
    CONSTRAINT fk_sales_return_creator FOREIGN KEY (created_by) REFERENCES users(id),
    UNIQUE KEY uq_sales_return_number (mill_id, return_number),
    INDEX ix_sales_return_invoice (invoice_id, return_date, id)
);

CREATE TABLE sales_return_lines (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sales_return_id BIGINT NOT NULL,
    invoice_line_id BIGINT NOT NULL,
    quantity_kg DECIMAL(19,4) NOT NULL,
    unit_cost_per_kg DECIMAL(19,4) NOT NULL,
    taxable_amount DECIMAL(19,4) NOT NULL,
    cgst_amount DECIMAL(19,4) NOT NULL,
    sgst_amount DECIMAL(19,4) NOT NULL,
    igst_amount DECIMAL(19,4) NOT NULL,
    total_amount DECIMAL(19,4) NOT NULL,
    CONSTRAINT fk_sales_return_line_return FOREIGN KEY (sales_return_id) REFERENCES sales_returns(id),
    CONSTRAINT fk_sales_return_line_invoice_line FOREIGN KEY (invoice_line_id) REFERENCES sales_invoice_lines(id),
    CONSTRAINT ck_sales_return_line_values CHECK (
        quantity_kg > 0 AND unit_cost_per_kg >= 0 AND taxable_amount >= 0
        AND cgst_amount >= 0 AND sgst_amount >= 0 AND igst_amount >= 0 AND total_amount >= 0
    ),
    UNIQUE KEY uq_sales_return_invoice_line (sales_return_id, invoice_line_id)
);

ALTER TABLE product_stock_transactions
    DROP CHECK ck_product_stock_tx_type,
    DROP CHECK ck_product_stock_tx_source,
    ADD COLUMN dispatch_line_id BIGINT NULL AFTER inventory_movement_id,
    ADD COLUMN sales_return_line_id BIGINT NULL AFTER dispatch_line_id,
    ADD CONSTRAINT fk_product_stock_tx_dispatch_line FOREIGN KEY (dispatch_line_id) REFERENCES sales_dispatch_lines(id),
    ADD CONSTRAINT fk_product_stock_tx_sales_return_line FOREIGN KEY (sales_return_line_id) REFERENCES sales_return_lines(id),
    ADD CONSTRAINT ck_product_stock_tx_type CHECK (
        transaction_type IN ('OPENING_BALANCE', 'PRODUCTION_OUTPUT', 'TRANSFER', 'ADJUSTMENT', 'SALES_DISPATCH', 'SALES_RETURN')
    ),
    ADD CONSTRAINT ck_product_stock_tx_source CHECK (
        (transaction_type = 'OPENING_BALANCE' AND batch_id IS NULL AND opening_balance_entry_id IS NOT NULL
            AND inventory_movement_id IS NULL AND dispatch_line_id IS NULL AND sales_return_line_id IS NULL)
        OR (transaction_type = 'PRODUCTION_OUTPUT' AND batch_id IS NOT NULL AND opening_balance_entry_id IS NULL
            AND inventory_movement_id IS NULL AND dispatch_line_id IS NULL AND sales_return_line_id IS NULL)
        OR (transaction_type IN ('TRANSFER', 'ADJUSTMENT') AND batch_id IS NULL
            AND opening_balance_entry_id IS NULL AND inventory_movement_id IS NOT NULL
            AND dispatch_line_id IS NULL AND sales_return_line_id IS NULL)
        OR (transaction_type = 'SALES_DISPATCH' AND batch_id IS NULL AND opening_balance_entry_id IS NULL
            AND inventory_movement_id IS NULL AND dispatch_line_id IS NOT NULL AND sales_return_line_id IS NULL)
        OR (transaction_type = 'SALES_RETURN' AND batch_id IS NULL AND opening_balance_entry_id IS NULL
            AND inventory_movement_id IS NULL AND dispatch_line_id IS NULL AND sales_return_line_id IS NOT NULL)
    ),
    ADD UNIQUE KEY uq_product_stock_dispatch_line (dispatch_line_id),
    ADD UNIQUE KEY uq_product_stock_sales_return_line (sales_return_line_id);

INSERT INTO permissions (code, description) VALUES
    ('SALES_RETURN', 'Create and post sales returns');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'SALES_RETURN'
WHERE r.code IN ('ADMIN', 'MANAGER', 'ACCOUNTANT', 'SALES_USER');
