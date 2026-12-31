package com.ricemill.security.repository;

import com.ricemill.security.entity.SecurityAuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SecurityAuditLogJpaRepository extends JpaRepository<SecurityAuditLogEntity, Long> {}
