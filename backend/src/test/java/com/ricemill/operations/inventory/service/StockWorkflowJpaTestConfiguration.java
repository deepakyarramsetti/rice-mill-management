package com.ricemill.operations.inventory.service;

import com.ricemill.administration.masters.entity.ImportBatch;
import com.ricemill.administration.masters.entity.MasterRecordEntity;
import com.ricemill.administration.masters.entity.MasterAuditLogEntity;
import com.ricemill.administration.masters.entity.OpeningBalanceEntryEntity;
import com.ricemill.administration.masters.entity.PackagingStockTransactionEntity;
import com.ricemill.administration.masters.entity.ProductStockTransactionEntity;
import com.ricemill.administration.masters.repository.ImportBatchJpaRepository;
import com.ricemill.administration.masters.repository.MasterRecordJpaRepository;
import com.ricemill.administration.masters.repository.MasterAuditLogJpaRepository;
import com.ricemill.administration.masters.repository.OpeningBalanceEntryJpaRepository;
import com.ricemill.administration.masters.repository.PackagingStockTransactionJpaRepository;
import com.ricemill.administration.masters.repository.ProductStockTransactionJpaRepository;
import com.ricemill.commercial.sales.entity.SalesMillStateEntity;
import com.ricemill.commercial.sales.entity.SalesRepositoryEntity;
import com.ricemill.commercial.sales.repository.SalesRepository;
import com.ricemill.operations.inventory.entity.PackagingStockBalanceEntity;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.repository.PackagingStockBalanceRepository;
import com.ricemill.operations.inventory.repository.ProductStockBalanceRepository;
import com.ricemill.operations.production.entity.CmrEntitlementEntity;
import com.ricemill.operations.production.entity.CmrEntitlementId;
import com.ricemill.operations.production.entity.ProductionBatchEntity;
import com.ricemill.operations.production.entity.ProductionExpenseEntity;
import com.ricemill.operations.production.entity.ProductionOutputEntity;
import com.ricemill.operations.production.repository.ProductionExpenseRepository;
import com.ricemill.operations.production.repository.ProductionNativeRepository;
import com.ricemill.operations.production.repository.ProductionOutputRepository;
import com.ricemill.operations.production.repository.ProductionMasterRecordRepository;
import com.ricemill.operations.production.repository.ProductionUserRepository;
import com.ricemill.procurement.cmr.entity.CmrAgreementEntity;
import com.ricemill.procurement.cmr.entity.CmrAuditLogEntity;
import com.ricemill.procurement.cmr.entity.CmrDeliveryEntity;
import com.ricemill.procurement.cmr.entity.CmrDeliveryLineEntity;
import com.ricemill.procurement.cmr.entity.CmrPaddyLotEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceId;
import com.ricemill.procurement.cmr.entity.CmrProductStockTransactionEntity;
import com.ricemill.procurement.cmr.entity.CmrProductionBatchRefEntity;
import com.ricemill.procurement.cmr.repository.CmrPaddyLotRepository;
import com.ricemill.procurement.cmr.repository.CmrProductStockBalanceRepository;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.repository.UserJpaRepository;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.context.annotation.Bean;

@TestConfiguration(proxyBeanMethods = false)
@EnableJpaRepositories(
    basePackages = "com.ricemill",
    includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {
        MasterRecordJpaRepository.class,
        ProductStockBalanceRepository.class,
        PackagingStockBalanceRepository.class,
        CmrProductStockBalanceRepository.class,
        UserJpaRepository.class,
        ProductStockTransactionJpaRepository.class,
        PackagingStockTransactionJpaRepository.class,
        SalesRepository.class,
        ProductionNativeRepository.class,
        ProductionOutputRepository.class,
        ProductionExpenseRepository.class,
        ProductionMasterRecordRepository.class,
        ProductionUserRepository.class,
        CmrPaddyLotRepository.class,
        ImportBatchJpaRepository.class,
        OpeningBalanceEntryJpaRepository.class,
        MasterAuditLogJpaRepository.class
    })
)
class StockWorkflowJpaTestConfiguration {
    @Bean
    PersistenceManagedTypes stockWorkflowManagedTypes() {
        return PersistenceManagedTypes.of(
            MasterRecordEntity.class.getName(),
            MasterAuditLogEntity.class.getName(),
            ProductStockBalanceEntity.class.getName(),
            PackagingStockBalanceEntity.class.getName(),
            ProductStockTransactionEntity.class.getName(),
            PackagingStockTransactionEntity.class.getName(),
            UserEntity.class.getName(),
            SalesRepositoryEntity.class.getName(),
            SalesMillStateEntity.class.getName(),
            ProductionBatchEntity.class.getName(),
            ProductionOutputEntity.class.getName(),
            ProductionExpenseEntity.class.getName(),
            CmrEntitlementEntity.class.getName(),
            CmrEntitlementId.class.getName(),
            CmrAgreementEntity.class.getName(),
            CmrPaddyLotEntity.class.getName(),
            CmrProductStockBalanceEntity.class.getName(),
            CmrProductStockBalanceId.class.getName(),
            CmrProductStockTransactionEntity.class.getName(),
            CmrDeliveryEntity.class.getName(),
            CmrDeliveryLineEntity.class.getName(),
            CmrProductionBatchRefEntity.class.getName(),
            CmrAuditLogEntity.class.getName(),
            ImportBatch.class.getName(),
            OpeningBalanceEntryEntity.class.getName()
        );
    }
}
