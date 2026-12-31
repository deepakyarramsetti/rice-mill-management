package com.ricemill.administration.masters.repository;

import com.ricemill.administration.masters.entity.ImportBatch;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface ImportBatchJpaRepository extends JpaRepository<ImportBatch, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT batch FROM ImportBatch batch
        WHERE batch.id = :batchId AND batch.millId = :millId AND batch.uploadedBy = :uploadedBy
        """)
    Optional<ImportBatch> findForCommit(@Param("batchId") long batchId, @Param("millId") long millId,
                                       @Param("uploadedBy") long uploadedBy);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE opening_balance_import_batches
        SET status = 'COMMITTED', committed_at = CURRENT_TIMESTAMP(6)
        WHERE id = :batchId AND mill_id = :millId AND uploaded_by = :uploadedBy AND status = 'PREVIEWED'
        """, nativeQuery = true)
    int markCommitted(@Param("batchId") long batchId, @Param("millId") long millId,
                      @Param("uploadedBy") long uploadedBy);
}
