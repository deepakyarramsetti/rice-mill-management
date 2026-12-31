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

    @Query("""
        SELECT DISTINCT role.code
        FROM UserRoleEntity assignment
        JOIN assignment.role role
        WHERE assignment.userId = :userId
        """)
    List<String> findRoleCodesByUserId(@Param("userId") long userId);

    @Query("""
        SELECT COUNT(DISTINCT assignment.userId)
        FROM UserRoleEntity assignment
        JOIN assignment.role role
        JOIN assignment.user user
        WHERE role.code = 'ADMIN' AND user.active = true
        """)
    long countActiveAdmins();

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @Query("DELETE FROM UserRoleEntity assignment WHERE assignment.userId = :userId")
    int deleteAllByUserId(@Param("userId") long userId);
}
