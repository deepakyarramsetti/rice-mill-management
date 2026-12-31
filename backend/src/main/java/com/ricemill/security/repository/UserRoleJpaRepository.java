package com.ricemill.security.repository;

import com.ricemill.security.entity.UserRoleEntity;
import com.ricemill.security.entity.UserRoleId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRoleJpaRepository extends JpaRepository<UserRoleEntity, UserRoleId> {
    @Query("""
        SELECT DISTINCT permission.code
        FROM UserRoleEntity assignment
        JOIN assignment.role assignedRole
        JOIN assignedRole.permissions permission
        WHERE assignment.userId = :userId
        """)
    List<String> findPermissionCodesByUserId(@Param("userId") long userId);
}
