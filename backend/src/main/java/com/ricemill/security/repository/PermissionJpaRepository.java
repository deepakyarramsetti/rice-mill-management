package com.ricemill.security.repository;

import com.ricemill.security.entity.PermissionEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Collection;

public interface PermissionJpaRepository extends JpaRepository<PermissionEntity, Long> {
    List<PermissionEntity> findAllByOrderByCodeAsc();

    @Query("SELECT p.code FROM PermissionEntity p")
    List<String> findAllCodes();

    List<PermissionEntity> findAllByCodeIn(Collection<String> codes);
}
