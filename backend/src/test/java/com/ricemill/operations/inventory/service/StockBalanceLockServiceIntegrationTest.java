package com.ricemill.operations.inventory.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import com.ricemill.administration.masters.repository.MasterRecordJpaRepository;
import com.ricemill.operations.inventory.entity.PackagingBalanceKey;
import com.ricemill.operations.inventory.entity.PackagingStockBalanceEntity;
import com.ricemill.operations.inventory.entity.ProductBalanceKey;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.repository.PackagingStockBalanceRepository;
import com.ricemill.operations.inventory.repository.ProductStockBalanceRepository;
import com.ricemill.procurement.cmr.entity.CmrAgreementEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceId;
import com.ricemill.procurement.cmr.repository.CmrProductStockBalanceRepository;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.repository.UserJpaRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest(properties = {
    "spring.jpa.hibernate.ddl-auto=none",
    "spring.flyway.enabled=true"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({StockBalanceLockService.class, StockBalanceJpaTestConfiguration.class})
@Testcontainers(disabledWithoutDocker = true)
@org.springframework.transaction.annotation.Transactional(
    propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
class StockBalanceLockServiceIntegrationTest {
    @Container
    private static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0.36")
        .withDatabaseName("ricemill")
        .withUsername("test")
        .withPassword("test");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private EntityManager entityManager;
    @Autowired private UserJpaRepository users;
    @Autowired private MasterRecordJpaRepository masters;
    @Autowired private ProductStockBalanceRepository productBalances;
    @Autowired private PackagingStockBalanceRepository packagingBalances;
    @Autowired private CmrProductStockBalanceRepository cmrProductBalances;
    @Autowired private StockBalanceLockService stockLocks;

    private TransactionTemplate transactions;
    private TestRecords records;

    @BeforeEach
    void setUp() {
        transactions = new TransactionTemplate(transactionManager);
        transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        records = transactions.execute(status -> {
            UserEntity user = new UserEntity();
            user.setUsername("stock-test-" + UUID.randomUUID());
            user.setPasswordHash("test-hash");
            user.setDisplayName("Stock test");
            long actorId = users.saveAndFlush(user).getId();
            long productId = createMaster(actorId, "PRODUCT");
            long secondProductId = createMaster(actorId, "PRODUCT");
            long packagingId = createMaster(actorId, "PACKAGING");
            long warehouseId = createMaster(actorId, "WAREHOUSE");
            long secondWarehouseId = createMaster(actorId, "WAREHOUSE");
            CmrAgreementEntity agreement = entityManager.merge(new CmrAgreementEntity(
                1, "T-" + UUID.randomUUID(), "Test owner", "T-" + UUID.randomUUID(),
                null, new BigDecimal("30.0000"), BigDecimal.ZERO, actorId));
            entityManager.flush();
            return new TestRecords(actorId, productId, secondProductId, packagingId,
                warehouseId, secondWarehouseId, agreement.getId());
        });
    }

    @Test
    void concurrentFirstProductBalanceCreationSerializesOnProductMaster() throws Exception {
        concurrently(
            () -> incrementProduct(records.productId(), records.warehouseId(), new BigDecimal("1.2500")),
            () -> incrementProduct(records.productId(), records.warehouseId(), new BigDecimal("2.7500")));

        ProductStockBalanceEntity balance = productBalances.findById(
            new ProductBalanceKey(1, records.warehouseId(), records.productId())).orElseThrow();
        assertEquals(0, new BigDecimal("4.0000").compareTo(balance.getQuantityKg()));
    }

    @Test
    void concurrentFirstPackagingBalanceCreationSerializesOnPackagingMaster() throws Exception {
        concurrently(
            () -> incrementPackaging(records.packagingId(), records.warehouseId(), 4),
            () -> incrementPackaging(records.packagingId(), records.warehouseId(), 7));

        PackagingStockBalanceEntity balance = packagingBalances.findById(
            new PackagingBalanceKey(1, records.warehouseId(), records.packagingId())).orElseThrow();
        assertEquals(11, balance.getPieces());
    }

    @Test
    void existingUpdatesAndReversedMultiItemInputOrderDoNotLoseQuantities() throws Exception {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(1, List.of(records.productId(), records.secondProductId()), List.of());
            Map<ProductBalanceKey, ProductStockBalanceEntity> balances = stockLocks.lockProductBalances(1, List.of(
                productKey(records.productId()), productKey(records.secondProductId())), true);
            balances.get(productKey(records.productId())).setQuantityKg(new BigDecimal("5.0000"));
            balances.get(productKey(records.secondProductId())).setQuantityKg(new BigDecimal("8.0000"));
            productBalances.saveAll(balances.values());
        });
        concurrently(
            () -> incrementProducts(List.of(records.productId(), records.secondProductId())),
            () -> incrementProducts(List.of(records.secondProductId(), records.productId())));

        assertProductQuantity(records.productId(), "7.0000");
        assertProductQuantity(records.secondProductId(), "10.0000");
    }

    @Test
    void transferLocksAndUpdatesBothWarehouseBalances() {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(1, List.of(records.productId()), List.of());
            Map<ProductBalanceKey, ProductStockBalanceEntity> balances = stockLocks.lockProductBalances(1, List.of(
                productKey(records.productId()), productKeyAt(records.productId(), records.secondWarehouseId())), true);
            ProductStockBalanceEntity source = balances.get(productKey(records.productId()));
            ProductStockBalanceEntity destination = balances.get(productKeyAt(records.productId(), records.secondWarehouseId()));
            source.setQuantityKg(new BigDecimal("6.0000"));
            destination.setQuantityKg(new BigDecimal("7.0000"));
            productBalances.saveAll(List.of(source, destination));
        });

        assertProductQuantity(records.productId(), "6.0000");
        assertProductQuantityAt(records.productId(), records.secondWarehouseId(), "7.0000");
    }

    @Test
    void failedTransactionRollsBackNewBalanceCreation() {
        assertThrows(IllegalStateException.class, () -> transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(1, List.of(records.productId()), List.of());
            ProductBalanceKey key = productKey(records.productId());
            ProductStockBalanceEntity balance = stockLocks.lockProductBalances(1, List.of(key), true).get(key);
            balance.setQuantityKg(new BigDecimal("9.0000"));
            productBalances.save(balance);
            throw new IllegalStateException("force rollback");
        }));

        assertFalse(productBalances.findById(productKey(records.productId())).isPresent());
    }

    @Test
    void concurrentCmrProductBalanceCreationUsesSameProductAnchor() throws Exception {
        concurrently(
            () -> incrementCmrProduct(new BigDecimal("2.0000")),
            () -> incrementCmrProduct(new BigDecimal("3.0000")));

        CmrProductStockBalanceEntity balance = cmrProductBalances.findById(new CmrProductStockBalanceId(
            1L, records.agreementId(), records.warehouseId(), records.productId())).orElseThrow();
        assertEquals(0, new BigDecimal("5.0000").compareTo(balance.getQuantityKg()));
    }

    private void incrementProduct(long productId, long warehouseId, BigDecimal quantity) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(1, List.of(productId), List.of());
            ProductBalanceKey key = new ProductBalanceKey(1, warehouseId, productId);
            ProductStockBalanceEntity balance = stockLocks.lockProductBalances(1, List.of(key), true).get(key);
            balance.setQuantityKg(balance.getQuantityKg().add(quantity));
            productBalances.save(balance);
        });
    }

    private void incrementPackaging(long packagingId, long warehouseId, long pieces) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(1, List.of(), List.of(packagingId));
            PackagingBalanceKey key = new PackagingBalanceKey(1, warehouseId, packagingId);
            PackagingStockBalanceEntity balance = stockLocks.lockPackagingBalances(1, List.of(key), true).get(key);
            balance.setPieces(balance.getPieces() + pieces);
            packagingBalances.save(balance);
        });
    }

    private void incrementProducts(List<Long> productIds) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(1, productIds, List.of());
            List<ProductBalanceKey> keys = new ArrayList<>();
            for (long productId : productIds) keys.add(productKey(productId));
            Map<ProductBalanceKey, ProductStockBalanceEntity> balances =
                stockLocks.lockProductBalances(1, keys, true);
            for (long productId : productIds) {
                ProductBalanceKey key = productKey(productId);
                ProductStockBalanceEntity balance = balances.get(key);
                balance.setQuantityKg(balance.getQuantityKg().add(BigDecimal.ONE));
                productBalances.save(balance);
            }
        });
    }

    private void incrementCmrProduct(BigDecimal quantity) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(1, List.of(records.productId()), List.of());
            CmrProductStockBalanceEntity balance = cmrProductBalances.findForUpdate(
                1, records.agreementId(), records.warehouseId(), records.productId()).orElseGet(() ->
                    cmrProductBalances.save(new CmrProductStockBalanceEntity(1, records.agreementId(),
                        records.warehouseId(), records.productId(), BigDecimal.ZERO)));
            balance.setQuantityKg(balance.getQuantityKg().add(quantity));
            cmrProductBalances.save(balance);
        });
    }

    private void concurrently(Runnable first, Runnable second) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<?>> futures = new ArrayList<>();
            futures.add(executor.submit(() -> awaitAndRun(ready, start, first)));
            futures.add(executor.submit(() -> awaitAndRun(ready, start, second)));
            if (!ready.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Concurrent workers did not become ready.");
            start.countDown();
            for (Future<?> future : futures) future.get(30, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    private static void awaitAndRun(CountDownLatch ready, CountDownLatch start, Runnable operation) {
        ready.countDown();
        try {
            if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Concurrent test did not start.");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Concurrent test was interrupted.", exception);
        }
        operation.run();
    }

    private long createMaster(long actorId, String type) {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        MasterRecordEntity master = masters.saveAndFlush(new MasterRecordEntity(
            1, type, suffix, "Stock test " + suffix, Map.of(), true, actorId));
        return master.getId();
    }

    private ProductBalanceKey productKey(long productId) {
        return new ProductBalanceKey(1, records.warehouseId(), productId);
    }

    private ProductBalanceKey productKeyAt(long productId, long warehouseId) {
        return new ProductBalanceKey(1, warehouseId, productId);
    }

    private void assertProductQuantity(long productId, String expected) {
        assertProductQuantityAt(productId, records.warehouseId(), expected);
    }

    private void assertProductQuantityAt(long productId, long warehouseId, String expected) {
        ProductBalanceKey key = new ProductBalanceKey(1, warehouseId, productId);
        assertEquals(0, new BigDecimal(expected).compareTo(productBalances.findById(key).orElseThrow().getQuantityKg()));
    }

    private record TestRecords(long actorId, long productId, long secondProductId, long packagingId,
                               long warehouseId, long secondWarehouseId, long agreementId) {}
}
