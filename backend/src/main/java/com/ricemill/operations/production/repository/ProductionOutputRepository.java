package com.ricemill.operations.production.repository;

import com.ricemill.operations.production.dto.Output;
import com.ricemill.operations.production.entity.CmrEntitlementEntity;
import com.ricemill.operations.production.entity.ProductionOutputEntity;
import com.ricemill.operations.production.entity.CmrOutputShare;
import com.ricemill.operations.production.entity.ProductTotals;
import com.ricemill.operations.production.entity.ProductStockTotal;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductionOutputRepository extends JpaRepository<ProductionOutputEntity, Long> {
    @Query("""
        select new com.ricemill.operations.production.dto.Output(
            o.id, o.outputCategory, o.productId, p.code, p.name, o.quantityKg,
            o.gradeId, g.name, o.bagCount, o.bagTypeId, x.name, o.packagingPieces,
            o.nrvPerKg, o.allocatedCost, o.unitCost)
        from ProductionOutputEntity o
        join o.product p
        left join o.grade g
        left join o.bagType x
        where o.batchId = :batchId
        order by o.id
        """)
    List<Output> findOutputLines(@Param("batchId") long batchId);

    @Query("select new com.ricemill.operations.production.entity.ProductStockTotal("
        + "o.productId, sum(o.quantityKg), sum(o.allocatedCost)) from ProductionOutputEntity o "
        + "where o.batchId = :batchId group by o.productId")
    List<ProductStockTotal> sumProductTotals(@Param("batchId") long batchId);

    @Query("select count(distinct o.outputCategory) from ProductionOutputEntity o "
        + "where o.batchId = :batchId and not exists "
        + "(select e from CmrEntitlementEntity e where e.id.agreementId = :agreementId "
        + "and e.id.outputCategory = o.outputCategory)")
    long countCategoriesWithoutEntitlement(@Param("agreementId") long agreementId, @Param("batchId") long batchId);

    @Query("select new com.ricemill.operations.production.entity.CmrOutputShare("
        + "o.productId, sum(o.quantityKg), sum(o.allocatedCost), e.clientPercent) "
        + "from ProductionOutputEntity o, CmrEntitlementEntity e "
        + "where e.id.agreementId = :agreementId and e.id.outputCategory = o.outputCategory "
        + "and o.batchId = :batchId group by o.outputCategory, o.productId, e.clientPercent")
    List<CmrOutputShare> findCmrOutputShares(@Param("agreementId") long agreementId, @Param("batchId") long batchId);

    long deleteByBatchId(long batchId);

    @Modifying
    @Query("update ProductionOutputEntity o set o.allocatedCost = :cost, o.unitCost = :unitCost where o.id = :id and o.batchId = :batchId")
    int updateCost(@Param("id") long id, @Param("batchId") long batchId,
                   @Param("cost") BigDecimal cost, @Param("unitCost") BigDecimal unitCost);

    @Query("select o.bagTypeId, sum(case when o.packagingPieces > 0 then o.packagingPieces else o.bagCount end) "
        + "from ProductionOutputEntity o where o.batchId = :batchId and o.bagTypeId is not null group by o.bagTypeId")
    List<Object[]> sumPackagingUse(@Param("batchId") long batchId);
}
