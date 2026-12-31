package com.ricemill.operations.inventory.repository;

import com.ricemill.operations.inventory.entity.PackagingBalanceKey;
import com.ricemill.operations.inventory.entity.PackagingStockBalanceEntity;
import com.ricemill.operations.inventory.entity.PackagingStockView;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PackagingStockBalanceRepository extends JpaRepository<PackagingStockBalanceEntity, PackagingBalanceKey> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select b from PackagingStockBalanceEntity b
        where b.millId = :millId and b.warehouseId = :warehouseId and b.packagingId = :packagingId
        """)
    Optional<PackagingStockBalanceEntity> findForUpdate(@Param("millId") long millId,
                                                         @Param("warehouseId") long warehouseId,
                                                         @Param("packagingId") long packagingId);

    @Query("""
        select new com.ricemill.operations.inventory.entity.PackagingStockView(
            b.packagingId, p.code, p.name, b.warehouseId, w.name, b.pieces)
        from PackagingStockBalanceEntity b join b.packaging p join b.warehouse w
        where b.millId = :millId and (:warehouseId is null or b.warehouseId = :warehouseId)
          and (:pattern = '%%' or lower(concat(p.code, ' ', p.name, ' ', w.name)) like :pattern)
        order by p.name, w.name
        """)
    List<PackagingStockView> findStockRows(@Param("millId") long millId, @Param("warehouseId") Long warehouseId,
                                          @Param("pattern") String pattern);
}
