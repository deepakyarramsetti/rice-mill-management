package com.ricemill.reporting.registers.repository;

import com.ricemill.reporting.registers.dto.RegisterFilters;
import com.ricemill.reporting.registers.dto.RegisterRow;
import com.ricemill.reporting.registers.dto.RegisterOption;
import com.ricemill.reporting.registers.dto.RegisterOptions;
import com.ricemill.reporting.registers.dto.RegisterStockMath;
import com.ricemill.reporting.registers.dto.RegisterTotals;
import com.ricemill.reporting.registers.dto.RegisterType;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RegistersRepository {
    private static final String PRODUCT_STOCK_DATE =
        "COALESCE(im.effective_date, sd.dispatch_date, DATE(DATE_ADD(t.occurred_at, INTERVAL 330 MINUTE)))";

    private final NamedParameterJdbcTemplate jdbc;

    public RegistersRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<RegisterRow> findRows(long millId, RegisterType type, RegisterFilters filters, boolean allRows) {
        MapSqlParameterSource params = parameters(millId, filters);
        String sql = rowsSql(type, filters);
        if (allRows) {
            sql += " ORDER BY register_date DESC, document_number DESC";
        } else {
            sql += " ORDER BY register_date DESC, document_number DESC LIMIT :limit OFFSET :offset";
            params.addValue("limit", filters.size()).addValue("offset", (long) filters.page() * filters.size());
        }
        return jdbc.query(sql, params, (rs, row) -> {
            BigDecimal opening = rs.getBigDecimal("opening_quantity");
            BigDecimal inward = rs.getBigDecimal("inward_quantity");
            BigDecimal outward = rs.getBigDecimal("outward_quantity");
            BigDecimal closing = type == RegisterType.STOCK
                ? RegisterStockMath.closing(opening, inward, outward) : rs.getBigDecimal("closing_quantity");
            return new RegisterRow(
                rs.getDate("register_date") == null ? null : rs.getDate("register_date").toLocalDate(),
                rs.getString("document_number"),
                rs.getString("party_name"),
                rs.getString("product_name"),
                rs.getString("warehouse_name"),
                rs.getBigDecimal("quantity"),
                rs.getString("unit"),
                rs.getBigDecimal("amount"),
                rs.getString("status"),
                rs.getString("invoice_status"),
                opening,
                inward,
                outward,
                closing
            );
        });
    }

    public long count(long millId, RegisterType type, RegisterFilters filters) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM (" + rowsSql(type, filters) + ") register_rows",
            parameters(millId, filters), Long.class);
    }

    public RegisterTotals totals(long millId, RegisterType type, RegisterFilters filters) {
        String sql = """
            SELECT COUNT(*) AS records,
                   COALESCE(SUM(CASE WHEN value_eligible = 1 THEN COALESCE(amount, 0) ELSE 0 END), 0) AS amount,
                   COALESCE(SUM(quantity), 0) AS quantity,
                   COALESCE(SUM(opening_quantity), 0) AS opening_quantity,
                   COALESCE(SUM(inward_quantity), 0) AS inward_quantity,
                   COALESCE(SUM(outward_quantity), 0) AS outward_quantity,
                   COALESCE(SUM(closing_quantity), 0) AS closing_quantity
            FROM (
            """ + rowsSql(type, filters) + ") register_rows";
        Map<String, Object> result = jdbc.queryForMap(sql, parameters(millId, filters));
        return new RegisterTotals(
            ((Number) result.get("records")).longValue(),
            decimal(result.get("quantity")),
            decimal(result.get("amount")),
            decimal(result.get("opening_quantity")),
            decimal(result.get("inward_quantity")),
            decimal(result.get("outward_quantity")),
            decimal(result.get("closing_quantity"))
        );
    }

    public RegisterOptions options(long millId, RegisterType type) {
        String partyType = switch (type) {
            case PURCHASES, INWARD -> "SUPPLIER";
            case SALES, OUTWARD -> "CUSTOMER";
            case STOCK -> null;
        };
        String productType = switch (type) {
            case PURCHASES, INWARD -> "VARIETY";
            case SALES, OUTWARD, STOCK -> "PRODUCT";
        };
        return new RegisterOptions(
            partyType == null ? List.of() : masterOptions(millId, partyType),
            masterOptions(millId, productType),
            masterOptions(millId, "WAREHOUSE")
        );
    }

    private List<RegisterOption> masterOptions(long millId, String type) {
        return jdbc.query("""
            SELECT id, code, name FROM master_records
            WHERE mill_id = :millId AND record_type = :recordType AND active = TRUE AND deleted_at IS NULL
            ORDER BY name, id
            """, new MapSqlParameterSource().addValue("millId", millId).addValue("recordType", type),
            (rs, row) -> new RegisterOption(rs.getLong("id"), rs.getString("code"), rs.getString("name")));
    }

    private String rowsSql(RegisterType type, RegisterFilters filters) {
        return switch (type) {
            case PURCHASES -> purchaseRows(filters);
            case SALES -> salesRows(filters);
            case INWARD -> inwardRows(filters);
            case OUTWARD -> outwardRows(filters);
            case STOCK -> stockRows(filters);
        };
    }

    private String purchaseRows(RegisterFilters filters) {
        StringBuilder sql = new StringBuilder("""
            SELECT p.purchase_date AS register_date, p.purchase_number AS document_number,
                   supplier.name AS party_name,
                   GROUP_CONCAT(DISTINCT variety.name ORDER BY variety.name SEPARATOR ', ') AS product_name,
                   warehouse.name AS warehouse_name,
                   COALESCE(SUM(COALESCE(pi.final_weight_kg, pi.expected_quantity_kg)), 0) AS quantity,
                   'kg' AS unit, COALESCE(p.payable_amount, 0) AS amount, p.status AS status,
                   NULL AS invoice_status, 1 AS value_eligible,
                   0 AS opening_quantity, 0 AS inward_quantity, 0 AS outward_quantity, 0 AS closing_quantity
            FROM purchases p
            JOIN master_records supplier ON supplier.id = p.supplier_id
            LEFT JOIN purchase_items pi ON pi.purchase_id = p.id
                AND (:productId IS NULL OR pi.variety_id = :productId)
            LEFT JOIN master_records variety ON variety.id = pi.variety_id
            LEFT JOIN master_records warehouse ON warehouse.id = p.unload_warehouse_id
            WHERE p.mill_id = :millId
            """);
        appendDateFilters(sql, "p.purchase_date");
        appendFilter(sql, filters.partyId(), "AND p.supplier_id = :partyId");
        appendFilter(sql, filters.warehouseId(), "AND p.unload_warehouse_id = :warehouseId");
        return sql.append("""
             GROUP BY p.id, p.purchase_date, p.purchase_number, supplier.name, warehouse.name, p.payable_amount, p.status
            """).toString();
    }

    private String salesRows(RegisterFilters filters) {
        StringBuilder sql = new StringBuilder("""
            SELECT COALESCE(i.invoice_date, d.dispatch_date) AS register_date,
                   COALESCE(i.invoice_number, d.dispatch_number) AS document_number,
                   customer.name AS party_name,
                   (SELECT GROUP_CONCAT(DISTINCT product.name ORDER BY product.name SEPARATOR ', ')
                    FROM sales_invoice_lines sil
                    JOIN master_records product ON product.id = sil.product_id
                    WHERE sil.invoice_id = i.id) AS product_name,
                   (SELECT GROUP_CONCAT(DISTINCT warehouse.name ORDER BY warehouse.name SEPARATOR ', ')
                    FROM sales_invoice_lines sil
                    JOIN master_records warehouse ON warehouse.id = sil.warehouse_id
                    WHERE sil.invoice_id = i.id) AS warehouse_name,
                   d.net_weight_kg AS quantity, 'kg' AS unit, i.total_amount AS amount,
                   i.status AS status, i.status AS invoice_status,
                   CASE WHEN i.status = 'POSTED' THEN 1 ELSE 0 END AS value_eligible,
                   0 AS opening_quantity, 0 AS inward_quantity, 0 AS outward_quantity, 0 AS closing_quantity
            FROM sales_invoices i
            JOIN sales_dispatches d ON d.id = i.dispatch_id
            JOIN master_records customer ON customer.id = i.customer_id
            WHERE i.mill_id = :millId
            """);
        appendDateFilters(sql, "COALESCE(i.invoice_date, d.dispatch_date)");
        appendFilter(sql, filters.partyId(), "AND i.customer_id = :partyId");
        appendFilter(sql, filters.productId(),
            "AND EXISTS (SELECT 1 FROM sales_invoice_lines filter_line WHERE filter_line.invoice_id = i.id "
                + "AND filter_line.product_id = :productId)");
        appendFilter(sql, filters.warehouseId(),
            "AND EXISTS (SELECT 1 FROM sales_invoice_lines filter_line WHERE filter_line.invoice_id = i.id "
                + "AND filter_line.warehouse_id = :warehouseId)");
        return sql.toString();
    }

    private String inwardRows(RegisterFilters filters) {
        StringBuilder sql = new StringBuilder("""
            SELECT DATE(DATE_ADD(t.occurred_at, INTERVAL 330 MINUTE)) AS register_date,
                   p.purchase_number AS document_number, supplier.name AS party_name,
                   variety.name AS product_name, warehouse.name AS warehouse_name,
                   t.quantity_delta_kg AS quantity, 'kg' AS unit, NULL AS amount,
                   p.status AS status, NULL AS invoice_status, 0 AS value_eligible,
                   0 AS opening_quantity, 0 AS inward_quantity, 0 AS outward_quantity, 0 AS closing_quantity
            FROM paddy_stock_transactions t
            JOIN paddy_lots lot ON lot.id = t.lot_id
            JOIN purchases p ON p.id = lot.purchase_id
            JOIN master_records supplier ON supplier.id = p.supplier_id
            JOIN master_records variety ON variety.id = t.variety_id
            JOIN master_records warehouse ON warehouse.id = t.warehouse_id
            WHERE t.mill_id = :millId AND t.transaction_type = 'PURCHASE_RECEIPT'
              AND p.status <> 'CANCELLED'
            """);
        appendDateFilters(sql, "DATE(DATE_ADD(t.occurred_at, INTERVAL 330 MINUTE))");
        appendFilter(sql, filters.partyId(), "AND p.supplier_id = :partyId");
        appendFilter(sql, filters.productId(), "AND t.variety_id = :productId");
        appendFilter(sql, filters.warehouseId(), "AND t.warehouse_id = :warehouseId");
        return sql.toString();
    }

    private String outwardRows(RegisterFilters filters) {
        StringBuilder sql = new StringBuilder("""
            SELECT d.dispatch_date AS register_date, d.dispatch_number AS document_number,
                   customer.name AS party_name, product.name AS product_name, warehouse.name AS warehouse_name,
                   dl.quantity_kg AS quantity, 'kg' AS unit,
                   CASE WHEN i.status = 'POSTED'
                        THEN il.taxable_amount + il.cgst_amount + il.sgst_amount + il.igst_amount
                        ELSE 0 END AS amount,
                   d.status AS status, COALESCE(i.status, 'DRAFT') AS invoice_status,
                   CASE WHEN i.status = 'POSTED' THEN 1 ELSE 0 END AS value_eligible,
                   0 AS opening_quantity, 0 AS inward_quantity, 0 AS outward_quantity, 0 AS closing_quantity
            FROM sales_dispatches d
            JOIN sales_orders o ON o.id = d.sales_order_id
            JOIN master_records customer ON customer.id = o.customer_id
            JOIN sales_dispatch_lines dl ON dl.dispatch_id = d.id
            JOIN sales_order_lines ol ON ol.id = dl.sales_order_line_id
            JOIN master_records product ON product.id = ol.product_id
            JOIN master_records warehouse ON warehouse.id = ol.warehouse_id
            LEFT JOIN sales_invoices i ON i.dispatch_id = d.id
            LEFT JOIN sales_invoice_lines il ON il.invoice_id = i.id AND il.sales_order_line_id = ol.id
            WHERE d.mill_id = :millId AND d.status = 'POSTED'
            """);
        appendDateFilters(sql, "d.dispatch_date");
        appendFilter(sql, filters.partyId(), "AND o.customer_id = :partyId");
        appendFilter(sql, filters.productId(), "AND ol.product_id = :productId");
        appendFilter(sql, filters.warehouseId(), "AND ol.warehouse_id = :warehouseId");
        return sql.toString();
    }

    private String stockRows(RegisterFilters filters) {
        StringBuilder sql = new StringBuilder("""
            SELECT NULL AS register_date, CONCAT(product.code, ' / ', warehouse.code) AS document_number,
                   NULL AS party_name, product.name AS product_name, warehouse.name AS warehouse_name,
                   SUM(CASE WHEN :fromDate IS NOT NULL AND
                       """ + PRODUCT_STOCK_DATE + """
                        < :fromDate THEN t.quantity_delta_kg ELSE 0 END) AS opening_quantity,
                   SUM(CASE WHEN (:fromDate IS NULL OR
                       """ + PRODUCT_STOCK_DATE + """
                        >= :fromDate) AND
                       """ + PRODUCT_STOCK_DATE + """
                        <= :stockToDate AND t.quantity_delta_kg > 0
                       THEN t.quantity_delta_kg ELSE 0 END) AS inward_quantity,
                   SUM(CASE WHEN (:fromDate IS NULL OR
                       """ + PRODUCT_STOCK_DATE + """
                        >= :fromDate) AND
                       """ + PRODUCT_STOCK_DATE + """
                        <= :stockToDate AND t.quantity_delta_kg < 0
                       THEN -t.quantity_delta_kg ELSE 0 END) AS outward_quantity,
                   SUM(CASE WHEN
                       """ + PRODUCT_STOCK_DATE + """
                        <= :stockToDate THEN t.quantity_delta_kg ELSE 0 END) AS closing_quantity,
                   'kg' AS unit, NULL AS amount, NULL AS status, NULL AS invoice_status,
                   0 AS value_eligible, 0 AS quantity
            FROM product_stock_transactions t
            JOIN master_records product ON product.id = t.product_id
            JOIN master_records warehouse ON warehouse.id = t.warehouse_id
            LEFT JOIN inventory_movements im ON im.id = t.inventory_movement_id
            LEFT JOIN sales_dispatch_lines sdl ON sdl.id = t.dispatch_line_id
            LEFT JOIN sales_dispatches sd ON sd.id = sdl.dispatch_id
            WHERE t.mill_id = :millId
            """).append(" AND ").append(PRODUCT_STOCK_DATE).append(" <= :stockToDate");
        appendFilter(sql, filters.productId(), "AND t.product_id = :productId");
        appendFilter(sql, filters.warehouseId(), "AND t.warehouse_id = :warehouseId");
        return sql.append("""
             GROUP BY product.id, product.code, product.name, warehouse.id, warehouse.code, warehouse.name
            HAVING SUM(CASE WHEN
            """).append(PRODUCT_STOCK_DATE).append("""
                            <= :stockToDate THEN t.quantity_delta_kg ELSE 0 END) <> 0
                OR SUM(CASE WHEN :fromDate IS NOT NULL AND
            """).append(PRODUCT_STOCK_DATE).append("""
                            < :fromDate THEN t.quantity_delta_kg ELSE 0 END) <> 0
                OR SUM(CASE WHEN (:fromDate IS NULL OR
            """).append(PRODUCT_STOCK_DATE).append("""
                            >= :fromDate) AND
            """).append(PRODUCT_STOCK_DATE).append("""
                            <= :stockToDate THEN ABS(t.quantity_delta_kg) ELSE 0 END) <> 0
            """).toString();
    }

    private MapSqlParameterSource parameters(long millId, RegisterFilters filters) {
        return new MapSqlParameterSource()
            .addValue("millId", millId)
            .addValue("fromDate", filters.fromDate() == null ? null : Date.valueOf(filters.fromDate()))
            .addValue("toDate", filters.toDate() == null ? null : Date.valueOf(filters.toDate()))
            .addValue("stockToDate", Date.valueOf(filters.toDate() == null
                ? LocalDate.now(ZoneId.of("Asia/Kolkata")) : filters.toDate()))
            .addValue("partyId", filters.partyId())
            .addValue("productId", filters.productId())
            .addValue("warehouseId", filters.warehouseId());
    }

    private void appendDateFilters(StringBuilder sql, String dateExpression) {
        sql.append(" AND (:fromDate IS NULL OR ").append(dateExpression).append(" >= :fromDate)")
            .append(" AND (:toDate IS NULL OR ").append(dateExpression).append(" <= :toDate)");
    }

    private void appendFilter(StringBuilder sql, Long value, String condition) {
        if (value != null) sql.append(' ').append(condition).append(' ');
    }

    private BigDecimal decimal(Object value) {
        return value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
    }
}
