CREATE TABLE inventory_movements (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mill_id BIGINT NOT NULL,
    movement_number VARCHAR(40) NOT NULL,
    movement_type VARCHAR(16) NOT NULL,
    inventory_type VARCHAR(16) NOT NULL,
    item_id BIGINT NOT NULL,
    lot_id BIGINT NULL,
    source_warehouse_id BIGINT NOT NULL,
    destination_warehouse_id BIGINT NULL,
    quantity_kg DECIMAL(19, 4) NULL,
    quantity_pieces BIGINT NULL,
    counted_quantity_kg DECIMAL(19, 4) NULL,
    counted_pieces BIGINT NULL,
    unit_cost_per_kg DECIMAL(19, 4) NOT NULL DEFAULT 0,
    effective_date DATE NOT NULL,
    reason VARCHAR(500) NOT NULL,
    actor_user_id BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_inventory_movement_mill FOREIGN KEY (mill_id) REFERENCES mills(id),
    CONSTRAINT fk_inventory_movement_item FOREIGN KEY (item_id) REFERENCES master_records(id),
    CONSTRAINT fk_inventory_movement_lot FOREIGN KEY (lot_id) REFERENCES paddy_lots(id),
    CONSTRAINT fk_inventory_movement_source FOREIGN KEY (source_warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_inventory_movement_destination FOREIGN KEY (destination_warehouse_id) REFERENCES master_records(id),
    CONSTRAINT fk_inventory_movement_actor FOREIGN KEY (actor_user_id) REFERENCES users(id),
    CONSTRAINT ck_inventory_movement_type CHECK (movement_type IN ('TRANSFER', 'ADJUSTMENT')),
    CONSTRAINT ck_inventory_movement_inventory_type CHECK (inventory_type IN ('PADDY', 'PRODUCT', 'PACKAGING')),
    CONSTRAINT ck_inventory_movement_item CHECK (
        (inventory_type = 'PADDY' AND lot_id IS NOT NULL AND quantity_kg IS NOT NULL
            AND quantity_pieces IS NULL AND counted_pieces IS NULL)
        OR (inventory_type = 'PRODUCT' AND lot_id IS NULL AND quantity_kg IS NOT NULL
            AND quantity_pieces IS NULL AND counted_pieces IS NULL)
        OR (inventory_type = 'PACKAGING' AND lot_id IS NULL AND quantity_kg IS NULL
            AND quantity_pieces IS NOT NULL AND counted_quantity_kg IS NULL)
    ),
    CONSTRAINT ck_inventory_movement_details CHECK (
        (movement_type = 'TRANSFER' AND destination_warehouse_id IS NOT NULL
            AND destination_warehouse_id <> source_warehouse_id AND reason <> ''
            AND ((quantity_kg IS NOT NULL AND quantity_kg > 0 AND quantity_pieces IS NULL)
                OR (quantity_pieces IS NOT NULL AND quantity_pieces > 0 AND quantity_kg IS NULL))
            AND counted_quantity_kg IS NULL AND counted_pieces IS NULL)
        OR (movement_type = 'ADJUSTMENT' AND destination_warehouse_id IS NULL AND reason <> ''
            AND ((quantity_kg IS NOT NULL AND quantity_kg <> 0 AND quantity_pieces IS NULL
                    AND counted_quantity_kg >= 0 AND counted_pieces IS NULL)
                OR (quantity_pieces IS NOT NULL AND quantity_pieces <> 0 AND quantity_kg IS NULL
                    AND counted_pieces >= 0 AND counted_quantity_kg IS NULL)))
    ),
    CONSTRAINT ck_inventory_movement_cost CHECK (unit_cost_per_kg >= 0),
    UNIQUE KEY uq_inventory_movement_number (mill_id, movement_number),
    INDEX ix_inventory_movement_date (mill_id, effective_date, id),
    INDEX ix_inventory_movement_item (mill_id, inventory_type, item_id, effective_date, id)
);

ALTER TABLE paddy_stock_transactions
    DROP CHECK ck_paddy_stock_tx_type,
    ADD CONSTRAINT ck_paddy_stock_tx_type CHECK (
        transaction_type IN (
            'PURCHASE_RECEIPT', 'REVERSAL', 'PRODUCTION_ISSUE', 'PRODUCTION_REVERSAL',
            'INVENTORY_TRANSFER', 'STOCK_ADJUSTMENT'
        )
    );

ALTER TABLE product_stock_transactions
    DROP CHECK ck_product_stock_tx_type,
    DROP CHECK ck_product_stock_tx_source,
    DROP CHECK ck_product_stock_tx_values,
    ADD COLUMN inventory_movement_id BIGINT NULL AFTER opening_balance_entry_id,
    ADD CONSTRAINT fk_product_stock_tx_inventory_movement
        FOREIGN KEY (inventory_movement_id) REFERENCES inventory_movements(id),
    ADD CONSTRAINT ck_product_stock_tx_type CHECK (
        transaction_type IN ('OPENING_BALANCE', 'PRODUCTION_OUTPUT', 'TRANSFER', 'ADJUSTMENT')
    ),
    ADD CONSTRAINT ck_product_stock_tx_source CHECK (
        (transaction_type = 'OPENING_BALANCE' AND batch_id IS NULL AND opening_balance_entry_id IS NOT NULL
            AND inventory_movement_id IS NULL)
        OR (transaction_type = 'PRODUCTION_OUTPUT' AND batch_id IS NOT NULL AND opening_balance_entry_id IS NULL
            AND inventory_movement_id IS NULL)
        OR (transaction_type IN ('TRANSFER', 'ADJUSTMENT') AND batch_id IS NULL
            AND opening_balance_entry_id IS NULL AND inventory_movement_id IS NOT NULL)
    ),
    ADD CONSTRAINT ck_product_stock_tx_values CHECK (
        quantity_delta_kg <> 0 AND unit_cost_per_kg >= 0
    ),
    ADD UNIQUE KEY uq_product_stock_inventory_movement (inventory_movement_id, warehouse_id, product_id);

ALTER TABLE packaging_stock_transactions
    DROP CHECK ck_packaging_stock_tx_type,
    ADD CONSTRAINT ck_packaging_stock_tx_type CHECK (
        transaction_type IN ('OPENING_BALANCE', 'PRODUCTION_CONSUMPTION', 'TRANSFER', 'ADJUSTMENT')
    );
