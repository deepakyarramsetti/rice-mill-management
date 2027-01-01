CREATE TABLE sales_invoice_print_snapshots (
    invoice_id BIGINT PRIMARY KEY,
    seller_name VARCHAR(160) NOT NULL,
    seller_address VARCHAR(500) NULL,
    seller_gstin VARCHAR(15) NULL,
    seller_state_code CHAR(2) NULL,
    seller_phone VARCHAR(30) NULL,
    seller_bank_name VARCHAR(160) NULL,
    seller_bank_account_number VARCHAR(80) NULL,
    seller_bank_ifsc VARCHAR(11) NULL,
    seller_logo_content_type VARCHAR(100) NULL,
    seller_logo_data MEDIUMBLOB NULL,
    buyer_name VARCHAR(160) NOT NULL,
    buyer_address VARCHAR(500) NULL,
    buyer_state_name VARCHAR(100) NULL,
    buyer_state_code CHAR(2) NULL,
    buyer_gstin VARCHAR(15) NULL,
    CONSTRAINT fk_sales_invoice_print_snapshot_invoice
        FOREIGN KEY (invoice_id) REFERENCES sales_invoices(id)
);
