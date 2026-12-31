package com.ricemill.security.repository;

import com.ricemill.security.entity.LoginHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoginHistoryJpaRepository extends JpaRepository<LoginHistoryEntity, Long> {}
