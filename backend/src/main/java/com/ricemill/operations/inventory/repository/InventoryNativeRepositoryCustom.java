package com.ricemill.operations.inventory.repository;

import com.ricemill.operations.inventory.dto.LedgerRow;
import com.ricemill.operations.inventory.dto.ReconciliationRow;
import com.ricemill.operations.repository.NativeRow;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public interface InventoryNativeRepositoryCustom {
    <T> List<T> query(String sql, Function<NativeRow, T> mapper, Object... parameters);
    void queryEach(String sql, Consumer<NativeRow> consumer, Object... parameters);
    <T> T queryForObject(String sql, Class<T> resultType, Object... parameters);
    <T> T queryForObject(String sql, Function<NativeRow, T> mapper, Object... parameters);
    int update(String sql, Object... parameters);

    List<LedgerRow> findLedgerRows(long millId, String normalizedType, Long itemId, Long lotId, Long warehouseId,
                                   LocalDate fromDate, LocalDate toDate, int limit);
    List<ReconciliationRow> findReconciliationRows(long millId, String normalizedType, Long warehouseId);
}
