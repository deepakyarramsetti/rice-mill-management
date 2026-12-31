package com.ricemill.operations.inventory.repository;

import com.ricemill.operations.inventory.dto.LedgerRow;
import com.ricemill.operations.inventory.dto.ReconciliationRow;
import com.ricemill.operations.inventory.dto.StockRow;
import com.ricemill.operations.repository.NativeQueryExecutor;
import com.ricemill.operations.repository.NativeRow;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public class InventoryNativeRepositoryCustomImpl extends NativeQueryExecutor implements InventoryNativeRepositoryCustom {
    public InventoryNativeRepositoryCustomImpl(EntityManager entityManager) {
        super(entityManager);
    }

    @Override public <T> List<T> query(String sql, Function<NativeRow, T> mapper, Object... parameters) {
        return super.query(sql, mapper, parameters);
    }
    @Override public void queryEach(String sql, Consumer<NativeRow> consumer, Object... parameters) {
        super.queryEach(sql, consumer, parameters);
    }
    @Override public <T> T queryForObject(String sql, Class<T> resultType, Object... parameters) {
        return super.queryForObject(sql, resultType, parameters);
    }
    @Override public <T> T queryForObject(String sql, Function<NativeRow, T> mapper, Object... parameters) {
        return super.queryForObject(sql, mapper, parameters);
    }
    @Override public int update(String sql, Object... parameters) {
        return super.update(sql, parameters);
    }

    @Override
    public List<LedgerRow> findLedgerRows(long millId, String normalizedType, Long itemId, Long lotId, Long warehouseId,
                                        LocalDate fromDate, LocalDate toDate, int limit) {
        return query(InventoryNativeSql.Q005, row -> {
                Long lotReferenceId = row.getLong("lot_id");
                if (row.wasNull()) lotReferenceId = null;
                return new LedgerRow(row.getString("inventory_type"), row.getLong("item_id"),
                    row.getString("item_code"), row.getString("item_name"), lotReferenceId,
                    row.getString("lot_number"), row.getLong("warehouse_id"), row.getString("warehouse_name"),
                    row.getString("transaction_type"), row.getBigDecimal("quantity_delta"), row.getString("unit"),
                    row.getBigDecimal("unit_cost_per_kg"), row.getString("reference_number"), row.getString("reason"),
                    row.getDate("business_date").toLocalDate());
            },
            millId, millId, millId, normalizedType, normalizedType, itemId, itemId, lotId, lotId,
            warehouseId, warehouseId, fromDate, fromDate, toDate, toDate, limit);
    }

    @Override
    public List<ReconciliationRow> findReconciliationRows(long millId, String normalizedType, Long warehouseId) {
        List<ReconciliationRow> rows = new ArrayList<>();
        if (normalizedType == null || "PADDY".equals(normalizedType)) {
            rows.addAll(query(InventoryNativeSql.Q006, this::reconcileRow, millId, millId, millId, warehouseId, warehouseId));
        }
        if (normalizedType == null || "PRODUCT".equals(normalizedType)) {
            rows.addAll(query(InventoryNativeSql.Q007, this::reconcileRow, millId, millId, millId, warehouseId, warehouseId));
        }
        if (normalizedType == null || "PACKAGING".equals(normalizedType)) {
            rows.addAll(query(InventoryNativeSql.Q008, this::reconcileRow, millId, millId, millId, warehouseId, warehouseId));
        }
        return rows;
    }

    private ReconciliationRow reconcileRow(NativeRow row) {
        BigDecimal balance = row.getBigDecimal("balance_quantity");
        if (balance == null) balance = BigDecimal.ZERO;
        BigDecimal ledger = row.getBigDecimal("ledger_quantity");
        if (ledger == null) ledger = BigDecimal.ZERO;
        BigDecimal unitCost = row.getBigDecimal("unit_cost");
        if (unitCost == null) unitCost = BigDecimal.ZERO;
        Long lotId = row.getLong("lot_id");
        if (row.wasNull()) lotId = null;
        StockRow stock = new StockRow(row.getString("inventory_type"), row.getLong("item_id"), row.getString("item_code"),
            row.getString("item_name"), lotId, row.getString("lot_number"), row.getLong("warehouse_id"),
            row.getString("warehouse_name"), balance, row.getString("unit"), unitCost,
            balance.multiply(unitCost).setScale(4, RoundingMode.HALF_UP));
        return new ReconciliationRow(stock, ledger, ledger.subtract(balance).setScale(4, RoundingMode.HALF_UP));
    }
}
