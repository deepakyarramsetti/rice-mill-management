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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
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
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.support.TransactionTemplate;

@DataJpaTest(properties = {"spring.jpa.hibernate.ddl-auto=none", "spring.flyway.enabled=true"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({StockBalanceLockService.class, StockBalanceJpaTestConfiguration.class})
@org.springframework.transaction.annotation.Transactional(propagation = Propagation.NOT_SUPPORTED)
class StockBalanceLockServiceLocalMySqlTest {
    private static final long MILL_ID = 94L;
    private static final String MILL_CODE = "TEST-STOCK-LOCAL";

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        LocalMySqlTestDatabase.registerProperties(registry, MILL_ID);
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
    private LocalRecords records;

    @BeforeEach
    void setUp() {
        transactions = new TransactionTemplate(transactionManager);
        transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        records = transactions.execute(status -> {
            LocalMySqlTestDatabase.ensureMill(entityManager, MILL_ID, MILL_CODE, "Local stock test mill");
            UserEntity user = new UserEntity();
            user.setUsername("local-stock-test-" + UUID.randomUUID());
            user.setPasswordHash("test-hash");
            user.setDisplayName("Local stock test");
            long actorId = users.saveAndFlush(user).getId();
            long productId = createMaster(actorId, "PRODUCT");
            long secondProductId = createMaster(actorId, "PRODUCT");
            long packagingId = createMaster(actorId, "PACKAGING");
            long warehouseId = createMaster(actorId, "WAREHOUSE");
            long secondWarehouseId = createMaster(actorId, "WAREHOUSE");
            CmrAgreementEntity agreement = entityManager.merge(new CmrAgreementEntity(
                MILL_ID, "T-" + UUID.randomUUID(), "Test owner", "T-" + UUID.randomUUID(),
                null, new BigDecimal("30.0000"), BigDecimal.ZERO, actorId));
            entityManager.flush();
            return new LocalRecords(productId, secondProductId, packagingId, warehouseId,
                secondWarehouseId, agreement.getId());
        });
    }

    @Test
    void simultaneousFirstWritesRemainAccurateForProductPackagingAndCmrStock() throws Exception {
        concurrently(
            () -> incrementProduct(new BigDecimal("1.0000")),
            () -> incrementProduct(new BigDecimal("2.0000")),
            () -> incrementPackaging(2),
            () -> incrementPackaging(3),
            () -> incrementCmrProduct(new BigDecimal("4.0000")),
            () -> incrementCmrProduct(new BigDecimal("5.0000")));

        ProductStockBalanceEntity product = productBalances.findById(
            new ProductBalanceKey(MILL_ID, records.warehouseId(), records.productId())).orElseThrow();
        PackagingStockBalanceEntity packaging = packagingBalances.findById(
            new PackagingBalanceKey(MILL_ID, records.warehouseId(), records.packagingId())).orElseThrow();
        CmrProductStockBalanceEntity cmr = cmrProductBalances.findById(new CmrProductStockBalanceId(
            MILL_ID, records.agreementId(), records.warehouseId(), records.productId())).orElseThrow();
        assertEquals(0, new BigDecimal("3.0000").compareTo(product.getQuantityKg()));
        assertEquals(5, packaging.getPieces());
        assertEquals(0, new BigDecimal("9.0000").compareTo(cmr.getQuantityKg()));
    }

    @Test
    void concurrentUpdatesWithReversedItemOrderPreserveBothBalances() throws Exception {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID,
                List.of(records.productId(), records.secondProductId()), List.of());
            Map<ProductBalanceKey, ProductStockBalanceEntity> balances = stockLocks.lockProductBalances(MILL_ID, List.of(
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
    void transferUpdatesBothLockedWarehouseBalances() {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID, List.of(records.productId()), List.of());
            Map<ProductBalanceKey, ProductStockBalanceEntity> balances = stockLocks.lockProductBalances(MILL_ID, List.of(
                productKey(records.productId()),
                productKeyAt(records.productId(), records.secondWarehouseId())), true);
            ProductStockBalanceEntity source = balances.get(productKey(records.productId()));
            ProductStockBalanceEntity destination =
                balances.get(productKeyAt(records.productId(), records.secondWarehouseId()));
            source.setQuantityKg(new BigDecimal("6.0000"));
            destination.setQuantityKg(new BigDecimal("7.0000"));
            productBalances.saveAll(List.of(source, destination));
        });

        assertProductQuantity(records.productId(), records.warehouseId(), "6.0000");
        assertProductQuantity(records.productId(), records.secondWarehouseId(), "7.0000");
    }

    @Test
    void rollbackRemovesNewBalanceRow() {
        assertThrows(IllegalStateException.class, () -> transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID, List.of(records.productId()), List.of());
            ProductBalanceKey key = productKey(records.productId());
            ProductStockBalanceEntity balance = stockLocks.lockProductBalances(MILL_ID, List.of(key), true).get(key);
            balance.setQuantityKg(new BigDecimal("9.0000"));
            productBalances.save(balance);
            throw new IllegalStateException("force rollback");
        }));

        assertFalse(productBalances.findById(productKey(records.productId())).isPresent());
    }

    @Test
    void concurrentPackagingUpdatesPreservePieces() throws Exception {
        incrementPackaging(5);
        concurrently(() -> incrementPackaging(2), () -> incrementPackaging(3));

        PackagingStockBalanceEntity balance = packagingBalances.findById(
            new PackagingBalanceKey(MILL_ID, records.warehouseId(), records.packagingId())).orElseThrow();
        assertEquals(10, balance.getPieces());
    }

    private void incrementProduct(BigDecimal quantity) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID, List.of(records.productId()), List.of());
            ProductBalanceKey key = new ProductBalanceKey(MILL_ID, records.warehouseId(), records.productId());
            ProductStockBalanceEntity balance =
                stockLocks.lockProductBalances(MILL_ID, List.of(key), true).get(key);
            balance.setQuantityKg(balance.getQuantityKg().add(quantity));
            productBalances.save(balance);
        });
    }

    private void incrementPackaging(long pieces) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID, List.of(), List.of(records.packagingId()));
            PackagingBalanceKey key = new PackagingBalanceKey(MILL_ID, records.warehouseId(), records.packagingId());
            PackagingStockBalanceEntity balance =
                stockLocks.lockPackagingBalances(MILL_ID, List.of(key), true).get(key);
            balance.setPieces(balance.getPieces() + pieces);
            packagingBalances.save(balance);
        });
    }

    private void incrementCmrProduct(BigDecimal quantity) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID, List.of(records.productId()), List.of());
            CmrProductStockBalanceEntity balance = cmrProductBalances.findForUpdate(
                MILL_ID, records.agreementId(), records.warehouseId(), records.productId()).orElseGet(() ->
                    cmrProductBalances.save(new CmrProductStockBalanceEntity(MILL_ID, records.agreementId(),
                        records.warehouseId(), records.productId(), BigDecimal.ZERO)));
            balance.setQuantityKg(balance.getQuantityKg().add(quantity));
            cmrProductBalances.save(balance);
        });
    }

    private void incrementProducts(List<Long> productIds) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID, productIds, List.of());
            List<ProductBalanceKey> keys = new ArrayList<>();
            for (long productId : productIds) keys.add(productKey(productId));
            Map<ProductBalanceKey, ProductStockBalanceEntity> balances =
                stockLocks.lockProductBalances(MILL_ID, keys, true);
            for (long productId : productIds) {
                ProductBalanceKey key = productKey(productId);
                ProductStockBalanceEntity balance = balances.get(key);
                balance.setQuantityKg(balance.getQuantityKg().add(BigDecimal.ONE));
                productBalances.save(balance);
            }
        });
    }

    private void concurrently(Runnable... operations) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(operations.length);
        CountDownLatch ready = new CountDownLatch(operations.length);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<?>> futures = new java.util.ArrayList<>();
            for (Runnable operation : operations) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Concurrent test did not start.");
                    }
                    operation.run();
                    return null;
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Workers did not become ready.");
            start.countDown();
            for (Future<?> future : futures) future.get(30, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    private long createMaster(long actorId, String type) {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        return masters.saveAndFlush(new MasterRecordEntity(
            MILL_ID, type, suffix, "Local stock test " + suffix, Map.of(), true, actorId)).getId();
    }

    private ProductBalanceKey productKey(long productId) {
        return productKeyAt(productId, records.warehouseId());
    }

    private ProductBalanceKey productKeyAt(long productId, long warehouseId) {
        return new ProductBalanceKey(MILL_ID, warehouseId, productId);
    }

    private void assertProductQuantity(long productId, String expected) {
        assertProductQuantity(productId, records.warehouseId(), expected);
    }

    private void assertProductQuantity(long productId, long warehouseId, String expected) {
        ProductBalanceKey key = productKeyAt(productId, warehouseId);
        assertEquals(0, new BigDecimal(expected).compareTo(productBalances.findById(key).orElseThrow().getQuantityKg()));
    }

    private record LocalRecords(long productId, long secondProductId, long packagingId, long warehouseId,
                                long secondWarehouseId, long agreementId) {}
}
