package com.ricemill.administration.masters.repository;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MasterRecordJpaRepository extends JpaRepository<MasterRecordEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select m from MasterRecordEntity m
        where m.id = :id and m.millId = :millId and m.recordType = :recordType
          and m.active = true and m.deletedAt is null
        """)
    Optional<MasterRecordEntity> findActiveForStockUpdate(@Param("id") long id, @Param("millId") long millId,
                                                           @Param("recordType") String recordType);

    @Query(value = """
        SELECT COUNT(*) FROM master_records
        WHERE mill_id = :millId AND record_type = :recordType AND deleted_at IS NULL
          AND (LOWER(code) LIKE :pattern OR LOWER(name) LIKE :pattern)
          AND (:active IS NULL OR active = :active)
          AND (:filterValue IS NULL OR UPPER(JSON_UNQUOTE(JSON_EXTRACT(details, :filterPath))) = :filterValue)
        """, nativeQuery = true)
    long countPage(@Param("millId") long millId, @Param("recordType") String recordType,
                   @Param("pattern") String pattern, @Param("active") Boolean active,
                   @Param("filterPath") String filterPath, @Param("filterValue") String filterValue);

    @Query(value = """
        SELECT * FROM master_records
        WHERE mill_id = :millId AND record_type = :recordType AND deleted_at IS NULL
          AND (LOWER(code) LIKE :pattern OR LOWER(name) LIKE :pattern)
          AND (:active IS NULL OR active = :active)
          AND (:filterValue IS NULL OR UPPER(JSON_UNQUOTE(JSON_EXTRACT(details, :filterPath))) = :filterValue)
        ORDER BY name, id LIMIT :limit OFFSET :offset
        """, nativeQuery = true)
    List<MasterRecordEntity> findPage(@Param("millId") long millId, @Param("recordType") String recordType,
                                      @Param("pattern") String pattern, @Param("active") Boolean active,
                                      @Param("filterPath") String filterPath, @Param("filterValue") String filterValue,
                                      @Param("limit") int limit, @Param("offset") long offset);

    @Query(value = """
        SELECT * FROM master_records
        WHERE id = :id AND mill_id = :millId AND record_type = :recordType AND deleted_at IS NULL
        """, nativeQuery = true)
    Optional<MasterRecordEntity> findVisibleById(@Param("id") long id, @Param("millId") long millId,
                                                  @Param("recordType") String recordType);

    @Query(value = """
        SELECT id FROM master_records
        WHERE mill_id = :millId AND record_type = :recordType AND code = :code
          AND active = TRUE AND deleted_at IS NULL
        """, nativeQuery = true)
    Optional<Long> findActiveIdByCode(@Param("millId") long millId, @Param("recordType") String recordType,
                                      @Param("code") String code);

    @Query(value = """
        SELECT COUNT(*) FROM master_records
        WHERE mill_id = :millId AND record_type = 'TAX_RULE' AND active = TRUE AND deleted_at IS NULL
          AND JSON_UNQUOTE(JSON_EXTRACT(details, '$.productCode')) = :productCode
          AND COALESCE(JSON_UNQUOTE(JSON_EXTRACT(details, '$.effectiveTo')), '9999-12-31') >= :startsOn
          AND COALESCE(JSON_UNQUOTE(JSON_EXTRACT(details, '$.effectiveFrom')), '1000-01-01') <= :endsOn
          AND id <> COALESCE(:recordId, 0)
        """, nativeQuery = true)
    long countOverlappingTaxRules(@Param("millId") long millId, @Param("productCode") String productCode,
                                  @Param("startsOn") String startsOn, @Param("endsOn") String endsOn,
                                  @Param("recordId") Long recordId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE master_records
        SET code = :code, name = :name, details = CAST(:details AS JSON), active = :active,
            updated_by = :actorId, version = version + 1
        WHERE id = :id AND mill_id = :millId AND record_type = :recordType
          AND deleted_at IS NULL AND version = :version
        """, nativeQuery = true)
    int updateVersioned(@Param("id") long id, @Param("millId") long millId,
                        @Param("recordType") String recordType, @Param("version") int version,
                        @Param("code") String code, @Param("name") String name,
                        @Param("details") String details, @Param("active") boolean active,
                        @Param("actorId") long actorId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE master_records
        SET active = FALSE, deleted_at = CURRENT_TIMESTAMP(6), updated_by = :actorId, version = version + 1
        WHERE id = :id AND mill_id = :millId AND record_type = :recordType
          AND deleted_at IS NULL AND version = :version
        """, nativeQuery = true)
    int softDeleteVersioned(@Param("id") long id, @Param("millId") long millId,
                            @Param("recordType") String recordType, @Param("version") int version,
                            @Param("actorId") long actorId);
}
