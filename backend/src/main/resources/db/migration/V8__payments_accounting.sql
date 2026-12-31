CREATE TABLE supplier_payments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    payment_number VARCHAR(40) NOT NULL,
    supplier_id BIGINT NOT NULL,
    payment_date DATE NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    payment_mode VARCHAR(20) NOT NULL,
    reference_number VARCHAR(80) NULL,
    remarks VARCHAR(1000) NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_supplier_payment_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_supplier_payment_supplier FOREIGN KEY (supplier_id) REFERENCES master_records(id),
    CONSTRAINT fk_supplier_payment_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_supplier_payment_amount CHECK (amount > 0),
    CONSTRAINT ck_supplier_payment_mode CHECK (payment_mode IN ('CASH', 'BANK_TRANSFER', 'UPI', 'CHEQUE', 'OTHER')),
    UNIQUE KEY uq_supplier_payment_number (mill_id, payment_number),
    INDEX ix_supplier_payment_date (mill_id, payment_date, id),
    INDEX ix_supplier_payment_supplier (mill_id, supplier_id, payment_date, id)
);

CREATE TABLE supplier_payment_allocations (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    payment_id BIGINT NOT NULL,
    purchase_id BIGINT NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_supplier_payment_allocation_payment FOREIGN KEY (payment_id) REFERENCES supplier_payments(id),
    CONSTRAINT fk_supplier_payment_allocation_purchase FOREIGN KEY (purchase_id) REFERENCES purchases(id),
    CONSTRAINT ck_supplier_payment_allocation_amount CHECK (amount > 0),
    UNIQUE KEY uq_supplier_payment_purchase (payment_id, purchase_id),
    INDEX ix_supplier_payment_alloc_purchase (purchase_id, payment_id)
);

CREATE TABLE broker_payments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    payment_number VARCHAR(40) NOT NULL,
    broker_id BIGINT NOT NULL,
    payment_date DATE NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    payment_mode VARCHAR(20) NOT NULL,
    reference_number VARCHAR(80) NULL,
    remarks VARCHAR(1000) NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_broker_payment_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_broker_payment_broker FOREIGN KEY (broker_id) REFERENCES master_records(id),
    CONSTRAINT fk_broker_payment_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_broker_payment_amount CHECK (amount > 0),
    CONSTRAINT ck_broker_payment_mode CHECK (payment_mode IN ('CASH', 'BANK_TRANSFER', 'UPI', 'CHEQUE', 'OTHER')),
    UNIQUE KEY uq_broker_payment_number (mill_id, payment_number),
    INDEX ix_broker_payment_date (mill_id, payment_date, id),
    INDEX ix_broker_payment_broker (mill_id, broker_id, payment_date, id)
);

CREATE TABLE broker_payment_allocations (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    payment_id BIGINT NOT NULL,
    broker_commission_id BIGINT NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_broker_payment_allocation_payment FOREIGN KEY (payment_id) REFERENCES broker_payments(id),
    CONSTRAINT fk_broker_payment_allocation_commission FOREIGN KEY (broker_commission_id) REFERENCES broker_commissions(id),
    CONSTRAINT ck_broker_payment_allocation_amount CHECK (amount > 0),
    UNIQUE KEY uq_broker_payment_commission (payment_id, broker_commission_id),
    INDEX ix_broker_payment_alloc_commission (broker_commission_id, payment_id)
);

CREATE TABLE customer_receipts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    receipt_number VARCHAR(40) NOT NULL,
    customer_id BIGINT NOT NULL,
    receipt_date DATE NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    payment_mode VARCHAR(20) NOT NULL,
    reference_number VARCHAR(80) NULL,
    remarks VARCHAR(1000) NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_customer_receipt_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_customer_receipt_customer FOREIGN KEY (customer_id) REFERENCES master_records(id),
    CONSTRAINT fk_customer_receipt_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_customer_receipt_amount CHECK (amount > 0),
    CONSTRAINT ck_customer_receipt_mode CHECK (payment_mode IN ('CASH', 'BANK_TRANSFER', 'UPI', 'CHEQUE', 'OTHER')),
    UNIQUE KEY uq_customer_receipt_number (mill_id, receipt_number),
    INDEX ix_customer_receipt_date (mill_id, receipt_date, id),
    INDEX ix_customer_receipt_customer (mill_id, customer_id, receipt_date, id)
);

CREATE TABLE customer_receipt_allocations (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    receipt_id BIGINT NOT NULL,
    invoice_id BIGINT NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_customer_receipt_allocation_receipt FOREIGN KEY (receipt_id) REFERENCES customer_receipts(id),
    CONSTRAINT fk_customer_receipt_allocation_invoice FOREIGN KEY (invoice_id) REFERENCES sales_invoices(id),
    CONSTRAINT ck_customer_receipt_allocation_amount CHECK (amount > 0),
    UNIQUE KEY uq_customer_receipt_invoice (receipt_id, invoice_id),
    INDEX ix_customer_receipt_alloc_invoice (invoice_id, receipt_id)
);

CREATE TABLE mill_expenses (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    expense_number VARCHAR(40) NOT NULL,
    expense_date DATE NOT NULL,
    category VARCHAR(32) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    payment_mode VARCHAR(20) NOT NULL,
    vendor VARCHAR(160) NULL,
    description VARCHAR(500) NOT NULL,
    remarks VARCHAR(1000) NULL,
    production_batch_id BIGINT NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_mill_expense_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_mill_expense_batch FOREIGN KEY (production_batch_id) REFERENCES production_batches(id),
    CONSTRAINT fk_mill_expense_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_mill_expense_category CHECK (
        category IN ('ELECTRICITY', 'LABOUR', 'TRANSPORT', 'MAINTENANCE', 'PACKING_MATERIALS', 'MACHINERY', 'OTHER')
    ),
    CONSTRAINT ck_mill_expense_amount CHECK (amount > 0),
    CONSTRAINT ck_mill_expense_mode CHECK (payment_mode IN ('CASH', 'BANK_TRANSFER', 'UPI', 'CHEQUE', 'OTHER')),
    UNIQUE KEY uq_mill_expense_number (mill_id, expense_number),
    INDEX ix_mill_expense_date (mill_id, expense_date, id),
    INDEX ix_mill_expense_batch (production_batch_id, id)
);

ALTER TABLE production_batch_expenses
    ADD COLUMN operational_expense_id BIGINT NULL,
    ADD CONSTRAINT fk_production_expense_operational FOREIGN KEY (operational_expense_id) REFERENCES mill_expenses(id),
    ADD UNIQUE KEY uq_production_expense_operational (operational_expense_id);

INSERT INTO permissions (code, description) VALUES
    ('SUPPLIER_PAYMENT_RECORD', 'Record supplier payments and allocations'),
    ('BROKER_PAYMENT_RECORD', 'Record broker commission payments and allocations'),
    ('CUSTOMER_RECEIPT_RECORD', 'Record customer receipts and invoice allocations');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code IN (
    'SUPPLIER_PAYMENT_RECORD', 'BROKER_PAYMENT_RECORD', 'CUSTOMER_RECEIPT_RECORD', 'EXPENSE_MANAGE'
)
WHERE r.code IN ('ADMIN', 'MANAGER', 'ACCOUNTANT')
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'CUSTOMER_RECEIPT_RECORD'
WHERE r.code = 'SALES_USER'
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );
