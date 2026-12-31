package com.ricemill.administration.masters.repository;

import com.ricemill.administration.masters.entity.PackagingStockTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PackagingStockTransactionJpaRepository
    extends JpaRepository<PackagingStockTransactionEntity, Long> {}
