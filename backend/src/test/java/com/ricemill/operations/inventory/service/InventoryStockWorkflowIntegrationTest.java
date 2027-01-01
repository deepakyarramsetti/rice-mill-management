package com.ricemill.operations.inventory.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

import com.ricemill.administration.document.service.DocumentNumberService;
import com.ricemill.administration.masters.entity.MasterRecordEntity;
import com.ricemill.administration.masters.repository.MasterRecordJpaRepository;
import com.ricemill.administration.period.service.PeriodLockService;
import com.ricemill.operations.inventory.dto.AdjustmentRequest;
import com.ricemill.operations.inventory.dto.MovementResult;
import com.ricemill.operations.inventory.dto.TransferRequest;
import com.ricemill.operations.inventory.entity.PackagingBalanceKey;
import com.ricemill.operations.inventory.entity.PackagingStockBalanceEntity;
import com.ricemill.operations.inventory.entity.ProductBalanceKey;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.repository.InventoryNativeRepository;
import com.ricemill.operations.inventory.repository.InventoryNativeSql;
import com.ricemill.operations.inventory.repository.PackagingStockBalanceRepository;
import com.ricemill.operations.inventory.repository.ProductStockBalanceRepository;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.repository.UserJpaRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.TestingAuthenticationToken;

@DataJpaTest(properties = {
    "spring.jpa.hibernate.ddl-auto=none",
    "spring.flyway.enabled=true"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({StockBalanceLockService.class, InventoryService.class, StockBalanceJpaTestConfiguration.class})
@org.springframework.transaction.annotation.Transactional(propagation = Propagation.NOT_SUPPORTED)
class InventoryStockWorkflowIntegrationTest {
    private static final long MILL_ID = 92L;
    private static final String MILL_CODE = "TEST-INVENTORY";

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
    @SpyBean private InventoryNativeRepository inventoryRepository;
    @Autowired private InventoryService inventory;
    @Autowired private StockBalanceLockService stockLocks;
    @MockBean private DocumentNumberService documentNumbers;
    @MockBean private PeriodLockService periodLocks;
    @MockBean private com.ricemill.operations.inventory.repository.PaddyLotRepository paddyLots;
    @MockBean private com.ricemill.operations.inventory.repository.PaddyStockBalanceRepository paddyBalances;

    private final AtomicInteger movementSequence = new AtomicInteger();
    private TransactionTemplate transactions;
    private TestRecords records;

    @BeforeEach
    void setUp() {
        movementSequence.set(0);
        transactions = new TransactionTemplate(transactionManager);
        transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        records = transactions.execute(status -> {
            LocalMySqlTestDatabase.ensureMill(entityManager, MILL_ID, MILL_CODE, "Inventory test mill");
            UserEntity user = new UserEntity();
            user.setUsername("inventory-workflow-" + UUID.randomUUID());
            user.setPasswordHash("test-hash");
            user.setDisplayName("Inventory workflow test");
            long actorId = users.saveAndFlush(user).getId();
            long productId = createMaster(actorId, "PRODUCT");
            long packagingId = createMaster(actorId, "PACKAGING");
            long sourceWarehouseId = createMaster(actorId, "WAREHOUSE");
            long destinationWarehouseId = createMaster(actorId, "WAREHOUSE");
            return new TestRecords(actorId, user.getUsername(), productId, packagingId,
                sourceWarehouseId, destinationWarehouseId);
        });
        when(documentNumbers.nextNumber(eq(MILL_ID), eq("IMV"), any(LocalDate.class)))
            .thenAnswer(invocation -> "INV-" + UUID.randomUUID().toString().substring(0, 8));
    }

    @Test
    void productTransferPreservesValuationAndWritesBothLedgerEntries() {
        seedProduct(records.sourceWarehouseId(), "10.0000", "4.0000");
        seedProduct(records.destinationWarehouseId(), "5.0000", "2.0000");

        MovementResult result = withAuthentication(() -> inventory.transfer(new TransferRequest(
            "PRODUCT", records.productId(), null, records.sourceWarehouseId(),
            records.destinationWarehouseId(), new BigDecimal("3.0000"), null,
            LocalDate.of(2026, 11, 1), "integration transfer")));

        ProductStockBalanceEntity source = productBalance(records.sourceWarehouseId());
        ProductStockBalanceEntity destination = productBalance(records.destinationWarehouseId());
        assertDecimal("7.0000", source.getQuantityKg());
        assertDecimal("8.0000", destination.getQuantityKg());
        assertDecimal("2.7500", destination.getAverageCostPerKg());
        List<?> ledger = transactions.execute(status -> entityManager.createNativeQuery("""
            select warehouse_id, transaction_type, quantity_delta_kg, unit_cost_per_kg
            from product_stock_transactions where inventory_movement_id = :movementId
            order by warehouse_id
            """).setParameter("movementId", result.id()).getResultList());
        assertEquals(2, ledger.size());
        Object[] sourceEntry = (Object[]) ledger.get(0);
        Object[] destinationEntry = (Object[]) ledger.get(1);
        assertEquals("TRANSFER", sourceEntry[1]);
        assertDecimal("-3.0000", (BigDecimal) sourceEntry[2]);
        assertDecimal("3.0000", (BigDecimal) destinationEntry[2]);
        assertDecimal("4.0000", (BigDecimal) sourceEntry[3]);
        assertDecimal("4.0000", (BigDecimal) destinationEntry[3]);
    }

    @Test
    void packagingTransferMovesPiecesAndWritesBothLedgerEntries() {
        seedPackaging(records.sourceWarehouseId(), 12);
        seedPackaging(records.destinationWarehouseId(), 3);

        MovementResult result = withAuthentication(() -> inventory.transfer(new TransferRequest(
            "PACKAGING", records.packagingId(), null, records.sourceWarehouseId(),
            records.destinationWarehouseId(), null, 5L, LocalDate.of(2026, 11, 1),
            "packaging transfer")));

        assertEquals(7, packagingBalance(records.sourceWarehouseId()).getPieces());
        assertEquals(8, packagingBalance(records.destinationWarehouseId()).getPieces());
        List<?> ledger = transactions.execute(status -> entityManager.createNativeQuery("""
            select warehouse_id, transaction_type, quantity_delta_pieces
            from packaging_stock_transactions where source_id = :movementId
            order by warehouse_id
            """).setParameter("movementId", result.id()).getResultList());
        assertEquals(2, ledger.size());
        Object[] sourceEntry = (Object[]) ledger.get(0);
        Object[] destinationEntry = (Object[]) ledger.get(1);
        assertEquals("TRANSFER", sourceEntry[1]);
        assertEquals(-5L, ((Number) sourceEntry[2]).longValue());
        assertEquals(5L, ((Number) destinationEntry[2]).longValue());
    }

    @Test
    void concurrentProductTransfersCannotOverdrawStock() throws Exception {
        seedProduct(records.sourceWarehouseId(), "10.0000", "4.0000");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<MovementResult> first = executor.submit(() -> concurrentTransfer(ready, start));
            Future<MovementResult> second = executor.submit(() -> concurrentTransfer(ready, start));
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent transfer workers did not become ready.");
            }
            start.countDown();
            int successes = 0;
            int insufficientStock = 0;
            for (Future<MovementResult> future : List.of(first, second)) {
                try {
                    future.get(30, TimeUnit.SECONDS);
                    successes++;
                } catch (ExecutionException exception) {
                    if (exception.getCause() instanceof ResponseStatusException) insufficientStock++;
                    else throw exception;
                }
            }
            assertEquals(1, successes);
            assertEquals(1, insufficientStock);
        } finally {
            executor.shutdownNow();
        }

        assertDecimal("3.0000", productBalance(records.sourceWarehouseId()).getQuantityKg());
        assertDecimal("7.0000", productBalance(records.destinationWarehouseId()).getQuantityKg());
        assertEquals(1, ((Number) transactions.execute(status -> entityManager.createNativeQuery("""
            select count(distinct t.inventory_movement_id) from product_stock_transactions t
            join inventory_movements m on m.id = t.inventory_movement_id
            where m.item_id = :productId and m.movement_type = 'TRANSFER'
            """).setParameter("productId", records.productId()).getSingleResult())).intValue());
    }

    @Test
    void productAdjustmentsWritePositiveAndNegativeLedgerDeltas() {
        seedProduct(records.sourceWarehouseId(), "10.0000", "3.0000");

        MovementResult positive = withAuthentication(() -> inventory.adjust(new AdjustmentRequest(
            "PRODUCT", records.productId(), null, records.sourceWarehouseId(),
            new BigDecimal("14.0000"), null, new BigDecimal("5.0000"),
            LocalDate.of(2026, 11, 2), "positive adjustment")));
        MovementResult negative = withAuthentication(() -> inventory.adjust(new AdjustmentRequest(
            "PRODUCT", records.productId(), null, records.sourceWarehouseId(),
            new BigDecimal("9.0000"), null, null,
            LocalDate.of(2026, 11, 3), "negative adjustment")));

        ProductStockBalanceEntity balance = productBalance(records.sourceWarehouseId());
        assertDecimal("9.0000", balance.getQuantityKg());
        assertDecimal("3.5714", balance.getAverageCostPerKg());
        assertAdjustmentLedger(positive.id(), "4.0000", "5.0000");
        assertAdjustmentLedger(negative.id(), "-5.0000", "3.5714");
    }

    @Test
    void packagingAdjustmentsWritePositiveAndNegativePieceDeltas() {
        seedPackaging(records.sourceWarehouseId(), 10);

        MovementResult positive = withAuthentication(() -> inventory.adjust(new AdjustmentRequest(
            "PACKAGING", records.packagingId(), null, records.sourceWarehouseId(),
            null, 14L, null, LocalDate.of(2026, 11, 6), "positive packaging adjustment")));
        MovementResult negative = withAuthentication(() -> inventory.adjust(new AdjustmentRequest(
            "PACKAGING", records.packagingId(), null, records.sourceWarehouseId(),
            null, 9L, null, LocalDate.of(2026, 11, 7), "negative packaging adjustment")));

        assertEquals(9, packagingBalance(records.sourceWarehouseId()).getPieces());
        assertPackagingAdjustmentLedger(positive.id(), 4);
        assertPackagingAdjustmentLedger(negative.id(), -5);
    }

    @Test
    void ledgerInsertFailureRollsBackProductBalanceAndMovement() {
        seedProduct(records.sourceWarehouseId(), "10.0000", "3.0000");
        doAnswer(invocation -> {
            throw new DataIntegrityViolationException("forced test ledger failure");
        }).when(inventoryRepository).update(eq(InventoryNativeSql.Q021), any(Object[].class));

        assertThrows(DataIntegrityViolationException.class, () -> withAuthentication(() ->
            inventory.adjust(new AdjustmentRequest("PRODUCT", records.productId(), null,
                records.sourceWarehouseId(), new BigDecimal("14.0000"), null,
                new BigDecimal("5.0000"), LocalDate.of(2026, 11, 4), "rollback test"))));

        assertDecimal("10.0000", productBalance(records.sourceWarehouseId()).getQuantityKg());
        assertEquals(0, ((Number) transactions.execute(status -> entityManager.createNativeQuery("""
            select count(*) from inventory_movements
            where mill_id = :millId and item_id = :itemId and effective_date = :effectiveDate
            """).setParameter("millId", MILL_ID).setParameter("itemId", records.productId())
            .setParameter("effectiveDate", LocalDate.of(2026, 11, 4)).getSingleResult())).intValue());
    }

    private void seedProduct(long warehouseId, String quantity, String averageCost) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID, List.of(records.productId()), List.of());
            ProductBalanceKey key = new ProductBalanceKey(MILL_ID, warehouseId, records.productId());
            ProductStockBalanceEntity balance =
                stockLocks.lockProductBalances(MILL_ID, List.of(key), true).get(key);
            balance.setQuantityKg(new BigDecimal(quantity));
            balance.setAverageCostPerKg(new BigDecimal(averageCost));
            productBalances.save(balance);
        });
    }

    private void seedPackaging(long warehouseId, long pieces) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID, List.of(), List.of(records.packagingId()));
            PackagingBalanceKey key = new PackagingBalanceKey(MILL_ID, warehouseId, records.packagingId());
            PackagingStockBalanceEntity balance =
                stockLocks.lockPackagingBalances(MILL_ID, List.of(key), true).get(key);
            balance.setPieces(pieces);
            packagingBalances.save(balance);
        });
    }

    private MovementResult concurrentTransfer(CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrent transfer test did not start.");
        }
        return withAuthentication(() -> inventory.transfer(new TransferRequest(
            "PRODUCT", records.productId(), null, records.sourceWarehouseId(),
            records.destinationWarehouseId(), new BigDecimal("7.0000"), null,
            LocalDate.of(2026, 11, 5), "concurrent transfer")));
    }

    private ProductStockBalanceEntity productBalance(long warehouseId) {
        return transactions.execute(status -> productBalances.findById(
            new ProductBalanceKey(MILL_ID, warehouseId, records.productId())).orElseThrow());
    }

    private PackagingStockBalanceEntity packagingBalance(long warehouseId) {
        return transactions.execute(status -> packagingBalances.findById(
            new PackagingBalanceKey(MILL_ID, warehouseId, records.packagingId())).orElseThrow());
    }

    private void assertAdjustmentLedger(long movementId, String delta, String cost) {
        Object[] row = transactions.execute(status -> (Object[]) entityManager.createNativeQuery("""
            select transaction_type, quantity_delta_kg, unit_cost_per_kg
            from product_stock_transactions where inventory_movement_id = :movementId
            """).setParameter("movementId", movementId).getSingleResult());
        assertEquals("ADJUSTMENT", row[0]);
        assertDecimal(delta, (BigDecimal) row[1]);
        assertDecimal(cost, (BigDecimal) row[2]);
    }

    private void assertPackagingAdjustmentLedger(long movementId, long expectedDelta) {
        Object[] row = transactions.execute(status -> (Object[]) entityManager.createNativeQuery("""
            select transaction_type, quantity_delta_pieces
            from packaging_stock_transactions where source_id = :movementId
            """).setParameter("movementId", movementId).getSingleResult());
        assertEquals("ADJUSTMENT", row[0]);
        assertEquals(expectedDelta, ((Number) row[1]).longValue());
    }

    private long createMaster(long actorId, String type) {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        return masters.saveAndFlush(new MasterRecordEntity(MILL_ID, type, suffix,
            "Inventory test " + suffix, Map.of(), true, actorId)).getId();
    }

    private <T> T withAuthentication(java.util.concurrent.Callable<T> operation) {
        var previous = SecurityContextHolder.getContext();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new TestingAuthenticationToken(records.username(), "test", "ROLE_TEST"));
        SecurityContextHolder.setContext(context);
        try {
            return operation.call();
        } catch (RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }

    private static void assertDecimal(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    private record TestRecords(long actorId, String username, long productId, long packagingId,
                               long sourceWarehouseId, long destinationWarehouseId) {}
}
