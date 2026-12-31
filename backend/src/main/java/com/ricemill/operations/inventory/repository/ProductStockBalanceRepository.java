package com.ricemill.operations.inventory.repository;

import com.ricemill.operations.inventory.entity.ProductBalanceKey;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.entity.ProductStockView;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductStockBalanceRepository extends JpaRepository<ProductStockBalanceEntity, ProductBalanceKey> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select b from ProductStockBalanceEntity b
        where b.millId = :millId and b.warehouseId = :warehouseId and b.productId = :productId
        """)
    Optional<ProductStockBalanceEntity> findForUpdate(@Param("millId") long millId,
                                                       @Param("warehouseId") long warehouseId,
                                                       @Param("productId") long productId);

    @Query("""
        select new com.ricemill.operations.inventory.entity.ProductStockView(
            b.productId, p.code, p.name, b.warehouseId, w.name, b.quantityKg, b.averageCostPerKg)
        from ProductStockBalanceEntity b join b.product p join b.warehouse w
        where b.millId = :millId and (:warehouseId is null or b.warehouseId = :warehouseId)
          and (:pattern = '%%' or lower(concat(p.code, ' ', p.name, ' ', w.name)) like :pattern)
        order by p.name, w.name
        """)
    List<ProductStockView> findStockRows(@Param("millId") long millId, @Param("warehouseId") Long warehouseId,
                                         @Param("pattern") String pattern);
}
