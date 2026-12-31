package com.ricemill.operations.inventory.repository;

public final class InventoryNativeSql {
    private InventoryNativeSql() {}
    public static final String FOR_UPDATE = " FOR UPDATE";

    public static final String Q005 = """
        SELECT * FROM (
                        SELECT 'PRODUCT' AS inventory_type, t.product_id AS item_id, p.code AS item_code,
                               p.name AS item_name, NULL AS lot_id, NULL AS lot_number, t.warehouse_id,
                               w.name AS warehouse_name, t.transaction_type, t.quantity_delta_kg AS quantity_delta,
                               'kg' AS unit, t.unit_cost_per_kg,
                               COALESCE(b.batch_number, CONCAT('OPENING-', t.opening_balance_entry_id),
                                   m.movement_number, si.invoice_number, sd.dispatch_number, sr.return_number) AS reference_number,
                               COALESCE(m.reason, sr.reason) AS reason, t.occurred_at,
                               COALESCE(m.effective_date, sd.dispatch_date, sr.return_date, DATE(t.occurred_at)) AS business_date
                        FROM product_stock_transactions t
                        JOIN master_records p ON p.id = t.product_id
                        JOIN master_records w ON w.id = t.warehouse_id
                        LEFT JOIN production_batches b ON b.id = t.batch_id
                        LEFT JOIN inventory_movements m ON m.id = t.inventory_movement_id
                        LEFT JOIN sales_dispatch_lines sdl ON sdl.id = t.dispatch_line_id
                        LEFT JOIN sales_dispatches sd ON sd.id = sdl.dispatch_id
                        LEFT JOIN sales_invoices si ON si.dispatch_id = sd.id
                        LEFT JOIN sales_return_lines srl ON srl.id = t.sales_return_line_id
                        LEFT JOIN sales_returns sr ON sr.id = srl.sales_return_id
                        WHERE t.mill_id = ?
                        UNION ALL
                        SELECT 'PADDY', t.variety_id, v.code, v.name, t.lot_id, l.lot_number, t.warehouse_id,
                               w.name, t.transaction_type, t.quantity_delta_kg, 'kg',
                               COALESCE(m.unit_cost_per_kg, pi.base_amount / NULLIF(pi.final_weight_kg, 0), 0),
                               COALESCE(m.movement_number, CONCAT(t.source_type, '-', t.source_id)),
                               COALESCE(t.reason, m.reason), t.occurred_at, COALESCE(m.effective_date, DATE(t.occurred_at))
                        FROM paddy_stock_transactions t
                        JOIN master_records v ON v.id = t.variety_id
                        JOIN paddy_lots l ON l.id = t.lot_id
                        JOIN purchase_items pi ON pi.id = l.purchase_item_id
                        JOIN master_records w ON w.id = t.warehouse_id
                        LEFT JOIN inventory_movements m ON m.id = t.source_id AND t.source_type LIKE 'INVENTORY_%'
                        WHERE t.mill_id = ?
                        UNION ALL
                        SELECT 'PACKAGING', t.packaging_id, p.code, p.name, NULL, NULL, t.warehouse_id,
                               w.name, t.transaction_type, CAST(t.quantity_delta_pieces AS DECIMAL(19,4)),
                               'pieces', CAST(0 AS DECIMAL(19,4)),
                               COALESCE(m.movement_number, CONCAT(t.source_type, '-', t.source_id)),
                               m.reason, t.occurred_at, COALESCE(m.effective_date, DATE(t.occurred_at))
                        FROM packaging_stock_transactions t
                        JOIN master_records p ON p.id = t.packaging_id
                        JOIN master_records w ON w.id = t.warehouse_id
                        LEFT JOIN inventory_movements m ON m.id = t.source_id AND t.source_type LIKE 'INVENTORY_%'
                        WHERE t.mill_id = ?
                    ) ledger
                    WHERE (? IS NULL OR inventory_type = ?) AND (? IS NULL OR item_id = ?)
                      AND (? IS NULL OR lot_id = ?) AND (? IS NULL OR warehouse_id = ?)
                      AND (? IS NULL OR business_date >= ?) AND (? IS NULL OR business_date <= ?)
                    ORDER BY occurred_at DESC, inventory_type, item_id, warehouse_id, lot_id DESC
                    LIMIT ?
        """;
    public static final String Q006 = """
        WITH stock_keys AS (
                            SELECT mill_id, warehouse_id, lot_id FROM paddy_stock_balances WHERE mill_id = ?
                            UNION
                            SELECT mill_id, warehouse_id, lot_id FROM paddy_stock_transactions WHERE mill_id = ?
                        ), ledger_totals AS (
                            SELECT mill_id, warehouse_id, lot_id, SUM(quantity_delta_kg) AS ledger_quantity
                            FROM paddy_stock_transactions WHERE mill_id = ? GROUP BY mill_id, warehouse_id, lot_id
                        )
                        SELECT 'PADDY' AS inventory_type, l.variety_id AS item_id, v.code AS item_code, v.name AS item_name,
                               l.id AS lot_id, l.lot_number, k.warehouse_id, w.name AS warehouse_name,
                               COALESCE(b.quantity_kg, 0) AS balance_quantity,
                               COALESCE(t.ledger_quantity, 0) AS ledger_quantity, 'kg' AS unit, CAST(0 AS DECIMAL(19,4)) AS unit_cost
                        FROM stock_keys k
                        JOIN paddy_lots l ON l.id = k.lot_id
                        JOIN master_records v ON v.id = l.variety_id
                        JOIN master_records w ON w.id = k.warehouse_id
                        LEFT JOIN paddy_stock_balances b ON b.mill_id = k.mill_id AND b.warehouse_id = k.warehouse_id AND b.lot_id = k.lot_id
                        LEFT JOIN ledger_totals t ON t.mill_id = k.mill_id AND t.warehouse_id = k.warehouse_id AND t.lot_id = k.lot_id
                        WHERE (? IS NULL OR k.warehouse_id = ?)
        """;
    public static final String Q007 = """
        WITH stock_keys AS (
                            SELECT mill_id, warehouse_id, product_id FROM product_stock_balances WHERE mill_id = ?
                            UNION
                            SELECT mill_id, warehouse_id, product_id FROM product_stock_transactions WHERE mill_id = ?
                        ), ledger_totals AS (
                            SELECT mill_id, warehouse_id, product_id, SUM(quantity_delta_kg) AS ledger_quantity
                            FROM product_stock_transactions WHERE mill_id = ? GROUP BY mill_id, warehouse_id, product_id
                        )
                        SELECT 'PRODUCT' AS inventory_type, k.product_id AS item_id, p.code AS item_code, p.name AS item_name,
                               NULL AS lot_id, NULL AS lot_number, k.warehouse_id, w.name AS warehouse_name,
                               COALESCE(b.quantity_kg, 0) AS balance_quantity,
                               COALESCE(t.ledger_quantity, 0) AS ledger_quantity, 'kg' AS unit,
                               COALESCE(b.average_cost_per_kg, 0) AS unit_cost
                        FROM stock_keys k
                        JOIN master_records p ON p.id = k.product_id
                        JOIN master_records w ON w.id = k.warehouse_id
                        LEFT JOIN product_stock_balances b ON b.mill_id = k.mill_id AND b.warehouse_id = k.warehouse_id AND b.product_id = k.product_id
                        LEFT JOIN ledger_totals t ON t.mill_id = k.mill_id AND t.warehouse_id = k.warehouse_id AND t.product_id = k.product_id
                        WHERE (? IS NULL OR k.warehouse_id = ?)
        """;
    public static final String Q008 = """
        WITH stock_keys AS (
                            SELECT mill_id, warehouse_id, packaging_id FROM packaging_stock_balances WHERE mill_id = ?
                            UNION
                            SELECT mill_id, warehouse_id, packaging_id FROM packaging_stock_transactions WHERE mill_id = ?
                        ), ledger_totals AS (
                            SELECT mill_id, warehouse_id, packaging_id, SUM(quantity_delta_pieces) AS ledger_quantity
                            FROM packaging_stock_transactions WHERE mill_id = ? GROUP BY mill_id, warehouse_id, packaging_id
                        )
                        SELECT 'PACKAGING' AS inventory_type, k.packaging_id AS item_id, p.code AS item_code, p.name AS item_name,
                               NULL AS lot_id, NULL AS lot_number, k.warehouse_id, w.name AS warehouse_name,
                               CAST(COALESCE(b.pieces, 0) AS DECIMAL(19,4)) AS balance_quantity,
                               CAST(COALESCE(t.ledger_quantity, 0) AS DECIMAL(19,4)) AS ledger_quantity, 'pieces' AS unit,
                               CAST(0 AS DECIMAL(19,4)) AS unit_cost
                        FROM stock_keys k
                        JOIN master_records p ON p.id = k.packaging_id
                        JOIN master_records w ON w.id = k.warehouse_id
                        LEFT JOIN packaging_stock_balances b ON b.mill_id = k.mill_id AND b.warehouse_id = k.warehouse_id AND b.packaging_id = k.packaging_id
                        LEFT JOIN ledger_totals t ON t.mill_id = k.mill_id AND t.warehouse_id = k.warehouse_id AND t.packaging_id = k.packaging_id
                        WHERE (? IS NULL OR k.warehouse_id = ?)
        """;
    public static final String Q013 = """
        UPDATE paddy_stock_balances SET quantity_kg = quantity_kg - ?
                    WHERE mill_id = ? AND warehouse_id = ? AND lot_id = ? AND quantity_kg >= ?
        """;
    public static final String Q014 = """
        UPDATE paddy_stock_balances SET quantity_kg = quantity_kg + ?
                    WHERE mill_id = ? AND warehouse_id = ? AND lot_id = ?
        """;
    public static final String Q017 = """
        UPDATE paddy_stock_balances SET quantity_kg = ?
                        WHERE mill_id = ? AND warehouse_id = ? AND lot_id = ?
        """;
    public static final String Q018 = """
        UPDATE paddy_stock_balances SET quantity_kg = ?
                        WHERE mill_id = ? AND warehouse_id = ? AND lot_id = ? AND quantity_kg >= ?
        """;
    public static final String Q019 = """
        UPDATE paddy_lots
                    SET available_quantity_kg = available_quantity_kg + ?,
                        status = CASE WHEN available_quantity_kg + ? = 0 THEN 'DEPLETED' ELSE 'AVAILABLE' END
                    WHERE id = ? AND mill_id = ? AND available_quantity_kg + ? >= 0 AND status <> 'CANCELLED'
        """;
    public static final String Q020 = """
        INSERT INTO product_stock_transactions (
                        mill_id, warehouse_id, product_id, inventory_movement_id, transaction_type,
                        quantity_delta_kg, unit_cost_per_kg, occurred_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?), (?, ?, ?, ?, ?, ?, ?, ?)
        """;
    public static final String Q021 = """
        INSERT INTO product_stock_transactions (
                        mill_id, warehouse_id, product_id, inventory_movement_id, transaction_type,
                        quantity_delta_kg, unit_cost_per_kg, occurred_at
                    ) VALUES (?, ?, ?, ?, 'ADJUSTMENT', ?, ?, ?)
        """;
    public static final String Q022 = """
        INSERT INTO packaging_stock_transactions (
                        mill_id, warehouse_id, packaging_id, transaction_type, quantity_delta_pieces,
                        source_type, source_id, actor_user_id, occurred_at
                    ) VALUES (?, ?, ?, ?, ?, 'INVENTORY_TRANSFER_OUT', ?, ?, ?),
                             (?, ?, ?, ?, ?, 'INVENTORY_TRANSFER_IN', ?, ?, ?)
        """;
    public static final String Q023 = """
        INSERT INTO packaging_stock_transactions (
                        mill_id, warehouse_id, packaging_id, transaction_type, quantity_delta_pieces,
                        source_type, source_id, actor_user_id, occurred_at
                    ) VALUES (?, ?, ?, 'ADJUSTMENT', ?, 'INVENTORY_ADJUSTMENT', ?, ?, ?)
        """;
    public static final String Q024 = """
        INSERT INTO paddy_stock_transactions (
                        mill_id, lot_id, variety_id, warehouse_id, transaction_type, quantity_delta_kg,
                        source_type, source_id, actor_user_id, reason
                    ) VALUES (?, ?, ?, ?, ?, ?, 'INVENTORY_TRANSFER_OUT', ?, ?, ?),
                             (?, ?, ?, ?, ?, ?, 'INVENTORY_TRANSFER_IN', ?, ?, ?)
        """;
    public static final String Q025 = """
        INSERT INTO paddy_stock_transactions (
                        mill_id, lot_id, variety_id, warehouse_id, transaction_type, quantity_delta_kg,
                        source_type, source_id, actor_user_id, reason
                    ) VALUES (?, ?, ?, ?, 'STOCK_ADJUSTMENT', ?, 'INVENTORY_ADJUSTMENT', ?, ?, ?)
        """;
    public static final String Q032 = """
        SELECT quantity_kg FROM paddy_stock_balances
                    WHERE mill_id = ? AND warehouse_id = ? AND variety_id = ? AND lot_id = ?
        """;
    public static final String Q033 = """
        INSERT IGNORE INTO paddy_stock_balances (mill_id, warehouse_id, variety_id, lot_id, quantity_kg)
                    VALUES (?, ?, ?, ?, 0)
        """;
    public static final String Q038 = """
        INSERT INTO audit_logs (mill_id, actor_user_id, action, entity_type, entity_id, new_values, reason)
                    VALUES (?, ?, ?, 'inventory_movement', ?, JSON_OBJECT(
                        'movementType', ?, 'inventoryType', ?, 'itemId', ?, 'lotId', ?,
                        'sourceWarehouseId', ?, 'destinationWarehouseId', ?, 'quantityKg', ?, 'quantityPieces', ?
                    ), ?)
        """;
}
