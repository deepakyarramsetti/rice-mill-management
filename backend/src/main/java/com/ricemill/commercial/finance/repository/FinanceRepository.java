package com.ricemill.commercial.finance.repository;

import com.ricemill.commercial.finance.entity.FinanceRepositoryEntity;
import com.ricemill.administration.masters.entity.MasterRecordEntity;
import com.ricemill.commercial.finance.entity.FinanceBatchLookupEntity;
import com.ricemill.commercial.finance.entity.SupplierPaymentAllocationEntity;
import com.ricemill.commercial.finance.entity.BrokerPaymentAllocationEntity;
import com.ricemill.commercial.finance.entity.CustomerReceiptAllocationEntity;
import com.ricemill.commercial.finance.entity.FinanceBrokerPaymentLookupEntity;
import com.ricemill.commercial.finance.entity.FinanceReceiptLookupEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface FinanceRepository extends JpaRepository<FinanceRepositoryEntity, Long>, FinanceNativeQueries {
    @Query("select m from MasterRecordEntity m where m.millId = :millId and m.recordType = :type "
        + "and m.active = true and m.deletedAt is null order by m.name")
    List<MasterRecordEntity> findActiveMasters(@Param("millId") long millId, @Param("type") String type);

    @Query("select count(m) from MasterRecordEntity m where m.id = :id and m.millId = :millId "
        + "and m.recordType = :type and m.deletedAt is null")
    long countNonDeletedMasters(@Param("id") long id, @Param("millId") long millId, @Param("type") String type);

    @Query("select u.id from UserEntity u where u.username = :username")
    Optional<Long> findUserIdByUsername(@Param("username") String username);

    @Query("select b from FinanceBatchLookupEntity b where b.millId = :millId "
        + "and b.status = 'IN_PROGRESS' order by b.productionDate, b.id")
    List<FinanceBatchLookupEntity> findInProgressBatches(@Param("millId") long millId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from FinanceBatchLookupEntity b "
        + "where b.id = :id and b.millId = :millId")
    Optional<FinanceBatchLookupEntity> findBatchForUpdate(@Param("id") long id, @Param("millId") long millId);

    @Query("select coalesce(sum(a.amount), 0) from SupplierPaymentAllocationEntity a where a.paymentId = :paymentId")
    java.math.BigDecimal sumSupplierPaymentAllocations(@Param("paymentId") long paymentId);

    @Query("select coalesce(sum(a.amount), 0) from BrokerPaymentAllocationEntity a where a.paymentId = :paymentId")
    java.math.BigDecimal sumBrokerPaymentAllocations(@Param("paymentId") long paymentId);

    @Query("select coalesce(sum(a.amount), 0) from CustomerReceiptAllocationEntity a where a.receiptId = :receiptId")
    java.math.BigDecimal sumCustomerReceiptAllocations(@Param("receiptId") long receiptId);

    @Query("select coalesce(sum(a.amount), 0) from SupplierPaymentAllocationEntity a, FinanceRepositoryEntity p "
        + "where p.id = a.paymentId and p.millId = :millId and a.purchaseId = :documentId")
    java.math.BigDecimal sumSupplierAllocationsForPurchase(@Param("documentId") long documentId,
                                                           @Param("millId") long millId);

    @Query("select coalesce(sum(a.amount), 0) from BrokerPaymentAllocationEntity a, "
        + "FinanceBrokerPaymentLookupEntity p where p.id = a.paymentId and p.millId = :millId "
        + "and a.brokerCommissionId = :documentId")
    java.math.BigDecimal sumBrokerAllocationsForCommission(@Param("documentId") long documentId,
                                                            @Param("millId") long millId);

    @Query("select coalesce(sum(a.amount), 0) from CustomerReceiptAllocationEntity a, "
        + "FinanceReceiptLookupEntity r where r.id = a.receiptId and r.millId = :millId "
        + "and a.invoiceId = :documentId")
    java.math.BigDecimal sumCustomerAllocationsForInvoice(@Param("documentId") long documentId,
                                                           @Param("millId") long millId);
}
