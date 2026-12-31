package com.ricemill.operations.production.repository;

import com.ricemill.operations.production.dto.Expense;
import com.ricemill.operations.production.entity.ProductionExpenseEntity;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductionExpenseRepository extends JpaRepository<ProductionExpenseEntity, Long> {
    @Query("select new com.ricemill.operations.production.dto.Expense(e.id, e.expenseCategory, e.description, e.amount) "
        + "from ProductionExpenseEntity e where e.batchId = :batchId order by e.id")
    List<Expense> findExpenseLines(@Param("batchId") long batchId);

    long deleteByBatchIdAndOperationalExpenseIdIsNull(long batchId);

    @Query("select coalesce(sum(e.amount), 0) from ProductionExpenseEntity e where e.batchId = :batchId")
    BigDecimal sumForBatch(@Param("batchId") long batchId);
}
