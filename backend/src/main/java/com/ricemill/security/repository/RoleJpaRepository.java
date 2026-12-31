package com.ricemill.security.repository;

import com.ricemill.security.entity.RoleEntity;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

public interface RoleJpaRepository extends JpaRepository<RoleEntity, Long> {
    @EntityGraph(attributePaths = "permissions")
    List<RoleEntity> findAllByOrderByNameAsc();

    Optional<RoleEntity> findByCode(String code);

    Set<RoleEntity> findAllByCodeIn(Set<String> codes);
}
