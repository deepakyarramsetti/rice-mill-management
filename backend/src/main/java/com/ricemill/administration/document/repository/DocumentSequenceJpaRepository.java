package com.ricemill.administration.document.repository;

import com.ricemill.administration.document.entity.DocumentSequenceEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentSequenceJpaRepository extends JpaRepository<DocumentSequenceEntity, Long> {
    @Modifying
    @Query(value = """
        INSERT IGNORE INTO document_sequences (mill_id, document_type, financial_year, next_number)
        VALUES (:millId, :documentType, :financialYear, 1)
        """, nativeQuery = true)
    int insertIfMissing(@Param("millId") long millId,
                        @Param("documentType") String documentType,
                        @Param("financialYear") String financialYear);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM DocumentSequenceEntity s
        WHERE s.millId = :millId
          AND s.documentType = :documentType
          AND s.financialYear = :financialYear
        """)
    Optional<DocumentSequenceEntity> findForUpdate(@Param("millId") long millId,
                                                    @Param("documentType") String documentType,
                                                    @Param("financialYear") String financialYear);
}
