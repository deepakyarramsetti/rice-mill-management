package com.ricemill.administration.masters.repository;

import com.ricemill.administration.masters.entity.ProductStockTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductStockTransactionJpaRepository extends JpaRepository<ProductStockTransactionEntity, Long> {}
