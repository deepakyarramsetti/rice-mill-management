CREATE TABLE broker_commissions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    purchase_id BIGINT NOT NULL,
    broker_id BIGINT NOT NULL,
    commission_basis VARCHAR(16) NOT NULL,
    commission_rate DECIMAL(19, 4) NOT NULL,
    calculation_base DECIMAL(19, 4) NOT NULL,
    commission_amount DECIMAL(19, 4) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PAYABLE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_broker_commission_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_broker_commission_purchase FOREIGN KEY (purchase_id) REFERENCES purchases(id),
    CONSTRAINT fk_broker_commission_broker FOREIGN KEY (broker_id) REFERENCES master_records(id),
    CONSTRAINT ck_broker_commission_basis CHECK (commission_basis IN ('PER_KG', 'PER_QUINTAL', 'PERCENTAGE')),
    CONSTRAINT ck_broker_commission_values CHECK (
        commission_rate >= 0 AND calculation_base >= 0 AND commission_amount >= 0
    ),
    CONSTRAINT ck_broker_commission_status CHECK (status IN ('PAYABLE', 'PAID', 'CANCELLED')),
    UNIQUE KEY uq_broker_commission_purchase (purchase_id),
    INDEX ix_broker_commission_report (mill_id, broker_id, created_at, status)
);

INSERT INTO permissions (code, description) VALUES
    ('BROKER_COMMISSION_VIEW', 'View broker commission payables and reports');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'BROKER_COMMISSION_VIEW'
WHERE r.code IN ('ADMIN', 'MANAGER', 'ACCOUNTANT');
