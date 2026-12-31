CREATE TABLE mills (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    state_code CHAR(2) NULL,
    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Kolkata',
    financial_year_start_month TINYINT NOT NULL DEFAULT 4,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CHECK (financial_year_start_month BETWEEN 1 AND 12)
);

INSERT INTO mills (id, code, name) VALUES (1, 'MAIN', 'Mill 1');

CREATE TABLE application_settings (
    mill_id BIGINT NOT NULL,
    setting_key VARCHAR(100) NOT NULL,
    setting_value JSON NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    updated_by BIGINT NULL,
    PRIMARY KEY (mill_id, setting_key),
    CONSTRAINT fk_settings_mill FOREIGN KEY (mill_id) REFERENCES mills(id)
);

INSERT INTO application_settings (mill_id, setting_key, setting_value) VALUES
    (1, 'timezone', JSON_OBJECT('value', 'Asia/Kolkata')),
    (1, 'financialYearStartMonth', JSON_OBJECT('value', 4));

CREATE TABLE roles (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);

CREATE TABLE permissions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL
);

CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permissions_role FOREIGN KEY (role_id) REFERENCES roles(id),
    CONSTRAINT fk_role_permissions_permission FOREIGN KEY (permission_id) REFERENCES permissions(id)
);

CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(80) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    display_name VARCHAR(160) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP(6) NULL,
    must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles(id)
);

ALTER TABLE application_settings
    ADD CONSTRAINT fk_settings_updated_by FOREIGN KEY (updated_by) REFERENCES users(id);

CREATE TABLE refresh_tokens (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token_hash CHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP(6) NOT NULL,
    revoked_at TIMESTAMP(6) NULL,
    replaced_by_hash CHAR(64) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX ix_refresh_tokens_user (user_id),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE login_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NULL,
    username VARCHAR(80) NOT NULL,
    succeeded BOOLEAN NOT NULL,
    remote_address VARCHAR(64) NULL,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX ix_login_history_user_time (user_id, occurred_at),
    CONSTRAINT fk_login_history_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE audit_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    actor_user_id BIGINT NULL,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id VARCHAR(100) NOT NULL,
    previous_values JSON NULL,
    new_values JSON NULL,
    reason VARCHAR(500) NULL,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX ix_audit_entity (mill_id, entity_type, entity_id, occurred_at),
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_user_id) REFERENCES users(id),
    CONSTRAINT fk_audit_mill FOREIGN KEY (mill_id) REFERENCES mills(id)
);

CREATE TABLE document_sequences (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    document_type VARCHAR(32) NOT NULL,
    financial_year VARCHAR(7) NOT NULL,
    next_number BIGINT NOT NULL DEFAULT 1,
    UNIQUE KEY uq_document_sequence (mill_id, document_type, financial_year),
    CONSTRAINT fk_sequence_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CHECK (next_number > 0)
);

CREATE TABLE period_locks (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NOT NULL,
    reason VARCHAR(500) NOT NULL,
    locked_by BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_period_locks_user FOREIGN KEY (locked_by) REFERENCES users(id),
    CONSTRAINT fk_period_locks_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT ck_period_lock_range CHECK (starts_on <= ends_on),
    INDEX ix_period_locks_range (mill_id, starts_on, ends_on)
);

INSERT INTO roles (code, name) VALUES
    ('ADMIN', 'Admin'),
    ('MANAGER', 'Manager'),
    ('WEIGHBRIDGE_OPERATOR', 'Weighbridge Operator'),
    ('STOREKEEPER', 'Storekeeper'),
    ('ACCOUNTANT', 'Accountant'),
    ('SALES_USER', 'Sales User');

INSERT INTO permissions (code, description) VALUES
    ('DASHBOARD_VIEW', 'View the dashboard'),
    ('USER_MANAGE', 'Manage users and roles'),
    ('PERIOD_LOCK_MANAGE', 'Create and manage accounting period locks'),
    ('PERIOD_LOCK_OVERRIDE', 'Override a locked period with an audited reason'),
    ('DOCUMENT_NUMBER_ISSUE', 'Issue financial-year document numbers'),
    ('SUPPLIER_VIEW', 'View suppliers'),
    ('SUPPLIER_MANAGE', 'Create and update suppliers'),
    ('CUSTOMER_VIEW', 'View customers'),
    ('CUSTOMER_MANAGE', 'Create and update customers'),
    ('PURCHASE_VIEW', 'View purchases'),
    ('PURCHASE_CREATE', 'Create purchases'),
    ('PURCHASE_EDIT', 'Edit draft purchases'),
    ('PURCHASE_CANCEL', 'Cancel purchases'),
    ('WEIGHMENT_VIEW', 'View weighments'),
    ('WEIGHMENT_RECORD', 'Record weighments'),
    ('WEIGHMENT_MODIFY', 'Modify a completed weighment with an audit reason'),
    ('QUALITY_VIEW', 'View quality inspections'),
    ('QUALITY_INSPECT', 'Record quality inspections and decisions'),
    ('STOCK_VIEW', 'View inventory and stock ledgers'),
    ('STOCK_TRANSFER', 'Transfer stock between warehouses'),
    ('STOCK_ADJUST', 'Adjust stock with a reason'),
    ('PRODUCTION_VIEW', 'View production batches'),
    ('PRODUCTION_CREATE', 'Create production batches'),
    ('PRODUCTION_COMPLETE', 'Complete production batches'),
    ('PRODUCTION_TOLERANCE_REVIEW', 'Review production outside configured tolerance'),
    ('SALES_VIEW', 'View sales orders and invoices'),
    ('SALES_CREATE', 'Create sales orders'),
    ('DISPATCH_VIEW', 'View dispatches'),
    ('DISPATCH_COMPLETE', 'Complete dispatches'),
    ('PAYMENT_RECORD', 'Record supplier payments and customer receipts'),
    ('EXPENSE_MANAGE', 'Record and manage expenses'),
    ('REPORT_VIEW', 'View operational reports'),
    ('REPORT_VIEW_FINANCIAL', 'View financial reports'),
    ('PACKAGING_STOCK_MANAGE', 'Manage packaging stock');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.code = 'ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_VIEW', 'PURCHASE_VIEW', 'PURCHASE_CREATE', 'PURCHASE_EDIT', 'PURCHASE_CANCEL',
    'WEIGHMENT_VIEW', 'WEIGHMENT_RECORD', 'QUALITY_VIEW', 'QUALITY_INSPECT', 'STOCK_VIEW',
    'STOCK_TRANSFER', 'STOCK_ADJUST', 'PRODUCTION_VIEW', 'PRODUCTION_CREATE', 'PRODUCTION_COMPLETE',
    'PRODUCTION_TOLERANCE_REVIEW', 'SALES_VIEW', 'SALES_CREATE', 'DISPATCH_VIEW', 'DISPATCH_COMPLETE',
    'REPORT_VIEW', 'REPORT_VIEW_FINANCIAL'
) WHERE r.code = 'MANAGER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_VIEW', 'WEIGHMENT_VIEW', 'WEIGHMENT_RECORD', 'WEIGHMENT_MODIFY'
) WHERE r.code = 'WEIGHBRIDGE_OPERATOR';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_VIEW', 'STOCK_VIEW', 'STOCK_TRANSFER', 'STOCK_ADJUST', 'PACKAGING_STOCK_MANAGE'
) WHERE r.code = 'STOREKEEPER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_VIEW', 'PURCHASE_VIEW', 'SALES_VIEW', 'PAYMENT_RECORD', 'EXPENSE_MANAGE',
    'REPORT_VIEW', 'REPORT_VIEW_FINANCIAL'
) WHERE r.code = 'ACCOUNTANT';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_VIEW', 'CUSTOMER_VIEW', 'CUSTOMER_MANAGE', 'SALES_VIEW', 'SALES_CREATE',
    'DISPATCH_VIEW', 'DISPATCH_COMPLETE', 'PAYMENT_RECORD', 'REPORT_VIEW'
) WHERE r.code = 'SALES_USER';
