package com.ricemill.operations.inventory.service;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import com.ricemill.administration.masters.repository.MasterRecordJpaRepository;
import com.ricemill.operations.inventory.entity.PackagingStockBalanceEntity;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.entity.InventoryMovementEntity;
import com.ricemill.operations.inventory.repository.InventoryMasterRecordRepository;
import com.ricemill.operations.inventory.repository.InventoryNativeRepository;
import com.ricemill.operations.inventory.repository.InventoryUserRepository;
import com.ricemill.operations.inventory.repository.PackagingStockBalanceRepository;
import com.ricemill.operations.inventory.repository.ProductStockBalanceRepository;
import com.ricemill.administration.masters.entity.PackagingStockTransactionEntity;
import com.ricemill.administration.masters.entity.ProductStockTransactionEntity;
import com.ricemill.administration.masters.repository.PackagingStockTransactionJpaRepository;
import com.ricemill.administration.masters.repository.ProductStockTransactionJpaRepository;
import com.ricemill.procurement.cmr.entity.CmrAgreementEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceEntity;
import com.ricemill.procurement.cmr.repository.CmrProductStockBalanceRepository;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.repository.UserJpaRepository;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;

@TestConfiguration(proxyBeanMethods = false)
@EnableJpaRepositories(
    basePackages = "com.ricemill",
    includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {
        MasterRecordJpaRepository.class,
        ProductStockBalanceRepository.class,
        PackagingStockBalanceRepository.class,
        CmrProductStockBalanceRepository.class,
        UserJpaRepository.class,
        InventoryNativeRepository.class,
        InventoryMasterRecordRepository.class,
        InventoryUserRepository.class,
        ProductStockTransactionJpaRepository.class,
        PackagingStockTransactionJpaRepository.class
    })
)
class StockBalanceJpaTestConfiguration {
    @Bean
    PersistenceManagedTypes stockTestManagedTypes() {
        return PersistenceManagedTypes.of(
            MasterRecordEntity.class.getName(),
            ProductStockBalanceEntity.class.getName(),
            PackagingStockBalanceEntity.class.getName(),
            InventoryMovementEntity.class.getName(),
            ProductStockTransactionEntity.class.getName(),
            PackagingStockTransactionEntity.class.getName(),
            CmrAgreementEntity.class.getName(),
            CmrProductStockBalanceEntity.class.getName(),
            UserEntity.class.getName()
        );
    }
}
