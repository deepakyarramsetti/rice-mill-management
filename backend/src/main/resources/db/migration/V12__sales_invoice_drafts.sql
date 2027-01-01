ALTER TABLE sales_dispatches
    ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    ADD COLUMN cancelled_at TIMESTAMP(6) NULL,
    ADD COLUMN cancelled_by BIGINT NULL,
    ADD COLUMN cancellation_reason VARCHAR(500) NULL,
    ADD CONSTRAINT fk_sales_dispatch_cancelled_by FOREIGN KEY (cancelled_by) REFERENCES users(id),
    ADD CONSTRAINT ck_sales_dispatch_status CHECK (status IN ('POSTED', 'CANCELLED'));

ALTER TABLE sales_dispatch_lines
    ADD COLUMN discount_amount DECIMAL(19,4) NOT NULL DEFAULT 0 AFTER quantity_kg;

ALTER TABLE sales_invoices
    MODIFY COLUMN invoice_number VARCHAR(40) NULL,
    MODIFY COLUMN invoice_date DATE NULL,
    MODIFY COLUMN status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    ADD COLUMN remarks VARCHAR(1000) NULL,
    ADD COLUMN finalized_at TIMESTAMP(6) NULL,
    DROP CHECK ck_sales_invoice_status,
    ADD CONSTRAINT ck_sales_invoice_status CHECK (status IN ('DRAFT', 'POSTED', 'CANCELLED'));

ALTER TABLE product_stock_transactions
    DROP CHECK ck_product_stock_tx_type,
    DROP CHECK ck_product_stock_tx_source,
    DROP INDEX uq_product_stock_dispatch_line,
    ADD CONSTRAINT ck_product_stock_tx_type CHECK (
        transaction_type IN ('OPENING_BALANCE', 'PRODUCTION_OUTPUT', 'TRANSFER', 'ADJUSTMENT',
                             'SALES_DISPATCH', 'SALES_RETURN', 'SALES_DISPATCH_CANCEL')
    ),
    ADD CONSTRAINT ck_product_stock_tx_source CHECK (
        (transaction_type = 'OPENING_BALANCE' AND batch_id IS NULL AND opening_balance_entry_id IS NOT NULL
            AND inventory_movement_id IS NULL AND dispatch_line_id IS NULL AND sales_return_line_id IS NULL)
        OR (transaction_type = 'PRODUCTION_OUTPUT' AND batch_id IS NOT NULL AND opening_balance_entry_id IS NULL
            AND inventory_movement_id IS NULL AND dispatch_line_id IS NULL AND sales_return_line_id IS NULL)
        OR (transaction_type IN ('TRANSFER', 'ADJUSTMENT') AND batch_id IS NULL
            AND opening_balance_entry_id IS NULL AND inventory_movement_id IS NOT NULL
            AND dispatch_line_id IS NULL AND sales_return_line_id IS NULL)
        OR (transaction_type IN ('SALES_DISPATCH', 'SALES_DISPATCH_CANCEL') AND batch_id IS NULL
            AND opening_balance_entry_id IS NULL AND inventory_movement_id IS NULL
            AND dispatch_line_id IS NOT NULL AND sales_return_line_id IS NULL)
        OR (transaction_type = 'SALES_RETURN' AND batch_id IS NULL
            AND opening_balance_entry_id IS NULL AND inventory_movement_id IS NULL
            AND dispatch_line_id IS NULL AND sales_return_line_id IS NOT NULL)
    ),
    ADD UNIQUE KEY uq_product_stock_dispatch_line_type (dispatch_line_id, transaction_type);

INSERT INTO permissions (code, description) VALUES
    ('SALES_INVOICE_FINALIZE', 'Finalize and number sales invoice drafts');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'SALES_INVOICE_FINALIZE'
WHERE r.code IN ('ADMIN', 'MANAGER', 'SALES_USER');
