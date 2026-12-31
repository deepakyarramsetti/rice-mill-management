package com.ricemill.operations.production.repository;

public final class ProductionNativeSql {
    private ProductionNativeSql() {}
    public static final String FOR_UPDATE = " FOR UPDATE";

    public static final String Q003 = """
        SELECT b.id, b.batch_number, b.production_date, b.status, b.paddy_input_kg, b.total_output_kg,
                           b.process_loss_kg, b.mass_balance_difference_kg, b.rice_yield_percent,
                           b.byproduct_yield_percent, b.process_loss_percent, b.total_cost_amount,
                           b.cmr_agreement_id, b.cmr_target_otr_percent, b.cmr_actual_otr_percent,
                           COALESCE(l.lot_number, cl.lot_number) AS lot_number, v.name AS variety_name,
                           COALESCE(SUM(o.bag_count), 0) AS bag_count
                    FROM production_batches b
                    LEFT JOIN paddy_lots l ON l.id = b.paddy_lot_id
                    LEFT JOIN cmr_paddy_lots cl ON cl.id = b.cmr_paddy_lot_id
                    JOIN master_records v ON v.id = COALESCE(l.variety_id, cl.variety_id)
                    LEFT JOIN production_outputs o ON o.batch_id = b.id
                    WHERE b.mill_id = ? AND (? IS NULL OR b.production_date >= ?)
                      AND (? IS NULL OR b.production_date <= ?)
                    GROUP BY b.id, b.batch_number, b.production_date, b.status, b.paddy_input_kg,
                             b.total_output_kg, b.process_loss_kg, b.mass_balance_difference_kg,
                             b.rice_yield_percent, b.byproduct_yield_percent, b.process_loss_percent,
                             b.total_cost_amount, b.cmr_agreement_id, b.cmr_target_otr_percent, b.cmr_actual_otr_percent,
                             COALESCE(l.lot_number, cl.lot_number), v.name
                    ORDER BY b.production_date DESC, b.id DESC LIMIT ?
        """;
    public static final String Q004 = """
        SELECT b.production_date, COALESCE(m.name, 'Unassigned') AS machine_name,
                           COUNT(*) AS batch_count, SUM(b.paddy_input_kg) AS input_kg,
                           SUM(b.total_output_kg) AS output_kg, AVG(b.rice_yield_percent) AS rice_yield_percent,
                           AVG(b.byproduct_yield_percent) AS byproduct_yield_percent,
                           AVG(b.process_loss_percent) AS process_loss_percent, SUM(b.total_cost_amount) AS batch_cost
                    FROM production_batches b
                    LEFT JOIN master_records m ON m.id = b.machine_id
                    WHERE b.mill_id = ? AND b.status = 'COMPLETED'
                      AND (? IS NULL OR b.production_date >= ?) AND (? IS NULL OR b.production_date <= ?)
                    GROUP BY b.production_date, m.name
                    ORDER BY b.production_date DESC, m.name LIMIT ?
        """;
    public static final String Q010 = """
        UPDATE paddy_lots
                    SET status = CASE WHEN available_quantity_kg = ? THEN 'DEPLETED' ELSE status END,
                    available_quantity_kg = available_quantity_kg - ?,
                    consumed_quantity_kg = consumed_quantity_kg + ?
                    WHERE id = ? AND mill_id = ? AND available_quantity_kg >= ?
        """;
    public static final String Q011 = """
        UPDATE paddy_stock_balances SET quantity_kg = quantity_kg - ?
                    WHERE mill_id = ? AND lot_id = ? AND warehouse_id = ? AND quantity_kg >= ?
        """;
    public static final String Q012 = """
        INSERT INTO paddy_stock_transactions (
                        mill_id, lot_id, variety_id, warehouse_id, transaction_type, quantity_delta_kg,
                        source_type, source_id, actor_user_id, reason
                    )
                    SELECT mill_id, id, variety_id, ?, 'PRODUCTION_ISSUE', ?, 'PRODUCTION_BATCH', ?, ?, ?
                    FROM paddy_lots WHERE id = ? AND mill_id = ?
        """;
    public static final String Q016 = """
        UPDATE cmr_paddy_lots SET
                        status = CASE WHEN available_quantity_kg = ? THEN 'DEPLETED' ELSE status END,
                        available_quantity_kg = available_quantity_kg - ?,
                        consumed_quantity_kg = consumed_quantity_kg + ?
                    WHERE id = ? AND mill_id = ? AND available_quantity_kg >= ?
        """;
    public static final String Q017 = """
        INSERT INTO cmr_paddy_transactions (
                        mill_id, lot_id, transaction_type, quantity_delta_kg, source_id, actor_user_id, reason
                    ) VALUES (?, ?, 'PRODUCTION_ISSUE', ?, ?, ?, ?)
        """;
    public static final String Q023 = """
        UPDATE production_batches SET status = 'COMPLETED', ended_at = ?, process_loss_kg = ?,
                        total_output_kg = ?, mass_balance_difference_kg = ?, tolerance_kg = ?,
                        rice_yield_percent = ?, byproduct_yield_percent = ?, process_loss_percent = ?,
                        cost_allocation_method = ?, expense_cost_amount = ?, total_cost_amount = ?,
                        tolerance_review_reason = ?, reviewed_by = ?, completed_at = ?, cmr_actual_otr_percent = ?
                    WHERE id = ? AND mill_id = ? AND status = 'IN_PROGRESS'
        """;
    public static final String Q024 = """
        INSERT INTO cmr_milling_charges (
                            mill_id, agreement_id, production_batch_id, charge_date, input_quantity_kg, rate_per_quintal, amount
                        )
                        SELECT ?, a.id, ?, ?, ?, a.milling_charge_per_quintal,
                            ROUND((? / 100) * a.milling_charge_per_quintal, 4)
                        FROM cmr_agreements a WHERE a.id = ? AND a.mill_id = ?
        """;
    public static final String Q025 = """
        UPDATE cmr_paddy_lots SET available_quantity_kg = available_quantity_kg + ?,
                            consumed_quantity_kg = consumed_quantity_kg - ?, status = 'AVAILABLE'
                        WHERE id = ? AND mill_id = ? AND agreement_id = ? AND consumed_quantity_kg >= ?
        """;
    public static final String Q026 = """
        INSERT INTO cmr_paddy_transactions (
                            mill_id, lot_id, transaction_type, quantity_delta_kg, source_id, actor_user_id, reason
                        ) VALUES (?, ?, 'PRODUCTION_REVERSAL', ?, ?, ?, ?)
        """;
    public static final String Q027 = """
        UPDATE paddy_lots SET available_quantity_kg = available_quantity_kg + ?,
                        consumed_quantity_kg = consumed_quantity_kg - ?, status = 'AVAILABLE'
                    WHERE id = ? AND mill_id = ? AND consumed_quantity_kg >= ?
        """;
    public static final String Q028 = """
        UPDATE paddy_stock_balances SET quantity_kg = quantity_kg + ?
                    WHERE mill_id = ? AND lot_id = ? AND warehouse_id = ?
        """;
    public static final String Q029 = """
        INSERT INTO paddy_stock_transactions (
                        mill_id, lot_id, variety_id, warehouse_id, transaction_type, quantity_delta_kg,
                        source_type, source_id, actor_user_id, reason
                    )
                    SELECT mill_id, id, variety_id, ?, 'PRODUCTION_REVERSAL', ?, 'PRODUCTION_BATCH', ?, ?, ?
                    FROM paddy_lots WHERE id = ? AND mill_id = ?
        """;
    public static final String Q030 = "UPDATE production_batches SET status = 'CANCELLED' WHERE id = ? AND mill_id = ?";
    public static final String Q035 = """
        INSERT INTO product_stock_transactions (
                            mill_id, warehouse_id, product_id, batch_id, transaction_type,
                            quantity_delta_kg, unit_cost_per_kg
                        ) VALUES (?, ?, ?, ?, 'PRODUCTION_OUTPUT', ?, ?)
        """;
    public static final String Q039 = """
        INSERT INTO cmr_product_stock_transactions (
                                mill_id, agreement_id, warehouse_id, product_id, production_batch_id,
                                transaction_type, quantity_delta_kg, actor_user_id
                            ) VALUES (?, ?, ?, ?, ?, 'PRODUCTION_OUTPUT', ?, ?)
        """;
    public static final String Q044 = """
        INSERT INTO packaging_stock_transactions (
                            mill_id, warehouse_id, packaging_id, transaction_type, quantity_delta_pieces,
                            source_type, source_id, actor_user_id
                        ) VALUES (?, ?, ?, 'PRODUCTION_CONSUMPTION', ?, 'PRODUCTION_BATCH', ?, ?)
        """;
    public static final String Q046 = """
        SELECT b.id, b.batch_number, b.production_date, b.status, b.paddy_lot_id,
                               b.cmr_paddy_lot_id, b.cmr_agreement_id, b.cmr_target_otr_percent, b.cmr_actual_otr_percent,
                               COALESCE(l.lot_number, cl.lot_number) AS lot_number,
                               v.name AS variety_name, b.input_warehouse_id, iw.name AS input_warehouse_name,
                               b.output_warehouse_id, ow.name AS output_warehouse_name, b.paddy_input_kg,
                               b.production_line, b.machine_id, m.name AS machine_name, b.operator_name,
                               b.started_at, b.ended_at, b.remarks, b.process_loss_kg, b.total_output_kg,
                               b.mass_balance_difference_kg, b.tolerance_kg, b.rice_yield_percent,
                               b.byproduct_yield_percent, b.process_loss_percent, b.cost_allocation_method,
                               b.paddy_cost_amount, b.expense_cost_amount, b.total_cost_amount,
                               b.tolerance_review_reason, b.created_at, b.completed_at
                        FROM production_batches b
                        LEFT JOIN paddy_lots l ON l.id = b.paddy_lot_id
                        LEFT JOIN cmr_paddy_lots cl ON cl.id = b.cmr_paddy_lot_id
                        JOIN master_records v ON v.id = COALESCE(l.variety_id, cl.variety_id)
                        JOIN master_records iw ON iw.id = b.input_warehouse_id
                        JOIN master_records ow ON ow.id = b.output_warehouse_id
                        LEFT JOIN master_records m ON m.id = b.machine_id
                        WHERE b.id = ? AND b.mill_id = ?
        """;
    public static final String Q050 = """
        INSERT INTO audit_logs (mill_id, actor_user_id, action, entity_type, entity_id, new_values, reason)
                    VALUES (?, ?, ?, ?, ?, JSON_OBJECT(?, ?, ?, ?), ?)
        """;
}
