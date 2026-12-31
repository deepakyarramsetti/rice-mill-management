ALTER TABLE purchase_items
    ADD COLUMN rate_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN line_confirmed_at TIMESTAMP(6) NULL,
    ADD COLUMN quality_override_reason VARCHAR(500) NULL,
    ADD COLUMN quality_override_by BIGINT NULL,
    ADD COLUMN quality_override_at TIMESTAMP(6) NULL,
    ADD CONSTRAINT fk_purchase_items_quality_override_by FOREIGN KEY (quality_override_by) REFERENCES users(id);

ALTER TABLE purchase_charges
    ADD COLUMN value_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN confirmed_at TIMESTAMP(6) NULL,
    ADD COLUMN confirmation_reason VARCHAR(500) NULL;

ALTER TABLE quality_inspections
    ADD COLUMN override_rate_deduction_per_kg DECIMAL(19, 4) NULL,
    ADD COLUMN override_weight_deduction_percent DECIMAL(19, 4) NULL,
    ADD COLUMN override_reason VARCHAR(500) NULL,
    ADD COLUMN overridden_by BIGINT NULL,
    ADD COLUMN overridden_at TIMESTAMP(6) NULL,
    ADD CONSTRAINT fk_quality_inspections_overridden_by FOREIGN KEY (overridden_by) REFERENCES users(id);
