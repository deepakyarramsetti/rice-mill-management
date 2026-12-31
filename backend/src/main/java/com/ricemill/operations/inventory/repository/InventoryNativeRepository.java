package com.ricemill.operations.inventory.repository;

import com.ricemill.operations.inventory.entity.InventoryMovementEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryNativeRepository extends JpaRepository<InventoryMovementEntity, Long>,
    InventoryNativeRepositoryCustom {}
