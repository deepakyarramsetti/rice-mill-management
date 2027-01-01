package com.ricemill.operations.inventory.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import com.ricemill.administration.document.service.DocumentNumberService;
import com.ricemill.administration.masters.dto.ImportResult;
import com.ricemill.administration.masters.dto.ImportRow;
import com.ricemill.administration.masters.entity.ImportBatch;
import com.ricemill.administration.masters.entity.MasterRecordEntity;
import com.ricemill.administration.masters.repository.ImportBatchJpaRepository;
import com.ricemill.administration.masters.repository.MasterRecordJpaRepository;
import com.ricemill.administration.masters.service.OpeningBalanceImportService;
import com.ricemill.administration.period.service.PeriodLockService;
import com.ricemill.commercial.sales.dto.CreateOrderRequest;
import com.ricemill.commercial.sales.dto.DispatchLineRequest;
import com.ricemill.commercial.sales.dto.DispatchRequest;
import com.ricemill.commercial.sales.dto.DispatchResult;
import com.ricemill.commercial.sales.dto.OrderDetail;
import com.ricemill.commercial.sales.dto.OrderLineRequest;
import com.ricemill.commercial.sales.repository.SalesRepository;
import com.ricemill.commercial.sales.service.SalesService;
import com.ricemill.operations.inventory.entity.PackagingBalanceKey;
import com.ricemill.operations.inventory.entity.PackagingStockBalanceEntity;
import com.ricemill.operations.inventory.entity.ProductBalanceKey;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.repository.PackagingStockBalanceRepository;
import com.ricemill.operations.inventory.repository.ProductStockBalanceRepository;
import com.ricemill.operations.production.dto.BatchDetail;
import com.ricemill.operations.production.dto.CompleteBatchRequest;
import com.ricemill.operations.production.entity.ProductionBatchEntity;
import com.ricemill.operations.production.entity.ProductionOutputEntity;
import com.ricemill.operations.production.repository.ProductionNativeRepository;
import com.ricemill.operations.production.repository.ProductionOutputRepository;
import com.ricemill.operations.production.service.ProductionService;
import com.ricemill.procurement.cmr.dto.DeliveryLineRequest;
import com.ricemill.procurement.cmr.dto.DeliveryRequest;
import com.ricemill.procurement.cmr.dto.DeliveryView;
import com.ricemill.procurement.cmr.entity.CmrAgreementEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceId;
import com.ricemill.procurement.cmr.repository.CmrProductStockBalanceRepository;
import com.ricemill.procurement.cmr.service.CmrService;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.repository.UserJpaRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@DataJpaTest(properties = {
    "spring.jpa.hibernate.ddl-auto=none",
    "spring.flyway.enabled=true",
    "ricemill.cmr.enabled=true"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
    StockWorkflowJpaTestConfiguration.class,
    StockBalanceLockService.class,
    SalesService.class,
    ProductionService.class,
    OpeningBalanceImportService.class,
    CmrService.class
})
@org.springframework.transaction.annotation.Transactional(propagation = Propagation.NOT_SUPPORTED)
class StockBusinessWorkflowIntegrationTest {
    private static final long MILL_ID = 93L;
    private static final String MILL_CODE = "TEST-WORKFLOW";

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
    @Autowired private CmrProductStockBalanceRepository cmrBalances;
    @Autowired private ProductionNativeRepository productionRepository;
    @Autowired private ProductionOutputRepository productionOutputs;
    @SpyBean private StockBalanceLockService stockLocks;
    @Autowired private SalesService sales;
    @Autowired private ProductionService production;
    @Autowired private OpeningBalanceImportService openingBalances;
    @Autowired private CmrService cmr;
    @Autowired private ImportBatchJpaRepository importBatches;
    @SpyBean private SalesRepository salesRepository;

    @MockBean private DocumentNumberService documentNumbers;
    @MockBean private PeriodLockService periodLocks;
    @MockBean private com.ricemill.operations.inventory.repository.PaddyLotRepository paddyLots;
    @MockBean private com.ricemill.operations.inventory.repository.PaddyStockBalanceRepository paddyBalances;
    @MockBean private com.ricemill.operations.production.repository.ProductionCmrAgreementRepository productionCmrAgreements;
    @MockBean private com.ricemill.operations.production.repository.ProductionCmrLotRepository productionCmrLots;

    private final AtomicInteger documentSequence = new AtomicInteger();
    private final AtomicReference<CyclicBarrier> stockLockBarrier = new AtomicReference<>();
    private final AtomicReference<CyclicBarrier> importLockBarrier = new AtomicReference<>();
    private final AtomicReference<CyclicBarrier> invoiceLockBarrier = new AtomicReference<>();
    private TransactionTemplate transactions;
    private TestRecords records;

    @BeforeEach
    void setUp() {
        documentSequence.set(0);
        stockLockBarrier.set(null);
        importLockBarrier.set(null);
        invoiceLockBarrier.set(null);
        transactions = new TransactionTemplate(transactionManager);
        transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        records = transactions.execute(status -> {
            LocalMySqlTestDatabase.ensureMill(entityManager, MILL_ID, MILL_CODE, "Stock workflow test mill");
            UserEntity user = new UserEntity();
            user.setUsername("stock-workflow-" + UUID.randomUUID());
            user.setPasswordHash("test-hash");
            user.setDisplayName("Stock workflow test");
            long actorId = users.saveAndFlush(user).getId();
            long productId = createMaster(actorId, "PRODUCT", Map.<String, Object>of("hsnCode", "10063020"));
            long secondProductId = createMaster(actorId, "PRODUCT", Map.<String, Object>of("hsnCode", "10063020"));
            long packagingId = createMaster(actorId, "PACKAGING", Map.of());
            long secondPackagingId = createMaster(actorId, "PACKAGING", Map.of());
            long warehouseId = createMaster(actorId, "WAREHOUSE", Map.of());
            long customerId = createMaster(actorId, "CUSTOMER", Map.<String, Object>of("state", "29"));
            long varietyId = createMaster(actorId, "VARIETY", Map.of());
            entityManager.createNativeQuery("update mills set state_code = '29' where id = :millId")
                .setParameter("millId", MILL_ID).executeUpdate();
            return new TestRecords(actorId, user.getUsername(), productId, secondProductId, packagingId,
                secondPackagingId, warehouseId, customerId, varietyId);
        });
        when(documentNumbers.nextNumber(eq(MILL_ID), any(), any(LocalDate.class)))
            .thenAnswer(invocation -> "S-" + documentSequence.incrementAndGet() + "-"
                + UUID.randomUUID().toString().substring(0, 8));
        doAnswer(invocation -> {
            invocation.callRealMethod();
            return null;
        }).when(stockLocks).lockStockMasters(anyLong(), anyCollection(), anyCollection());
    }

    @Test
    void concurrentSalesDispatchesDoNotOverdrawStockOrLoseLedgerEntries() throws Exception {
        seedProduct(records.productId(), records.warehouseId(), "10.0000", "4.0000");
        OrderDetail firstOrder = createOrder(records.productId(), records.warehouseId(), "7.0000");
        OrderDetail secondOrder = createOrder(records.productId(), records.warehouseId(), "7.0000");
        enableStockOverlap();

        List<Outcome<DispatchResult>> outcomes = concurrently(
            () -> dispatch(firstOrder),
            () -> dispatch(secondOrder));

        assertSingleSuccess(outcomes);
        assertDecimal("3.0000", productBalance(records.productId(), records.warehouseId()).getQuantityKg());
        assertEquals(1, scalar("""
            select count(*) from sales_dispatch_lines dl
            join sales_order_lines ol on ol.id = dl.sales_order_line_id
            where ol.sales_order_id in (:firstId, :secondId)
            """, Map.of("firstId", firstOrder.id(), "secondId", secondOrder.id())));
        assertEquals(1, scalar("""
            select count(*) from product_stock_transactions t
            join sales_dispatch_lines dl on dl.id = t.dispatch_line_id
            join sales_order_lines ol on ol.id = dl.sales_order_line_id
            where ol.sales_order_id in (:firstId, :secondId)
            """, Map.of("firstId", firstOrder.id(), "secondId", secondOrder.id())));
        assertEquals(1, scalar("""
            select count(*) from sales_invoices i
            join sales_dispatches d on d.id = i.dispatch_id
            where d.sales_order_id in (:firstId, :secondId)
            """, Map.of("firstId", firstOrder.id(), "secondId", secondOrder.id())));
        assertEquals(1, scalar("""
            select count(*) from sales_invoices i
            join sales_dispatches d on d.id = i.dispatch_id
            where d.sales_order_id in (:firstId, :secondId) and i.status = 'DRAFT'
            """, Map.of("firstId", firstOrder.id(), "secondId", secondOrder.id())));
        assertEquals(1, scalar("""
            select count(*) from sales_orders where id in (:firstId, :secondId) and status = 'COMPLETED'
            """, Map.of("firstId", firstOrder.id(), "secondId", secondOrder.id())));
        assertEquals(1, scalar("""
            select count(*) from sales_orders where id in (:firstId, :secondId) and status = 'OPEN'
            """, Map.of("firstId", firstOrder.id(), "secondId", secondOrder.id())));
    }

    @Test
    void concurrentFinalizationAllocatesTheInvoiceNumberOnce() throws Exception {
        seedProduct(records.productId(), records.warehouseId(), "10.0000", "4.0000");
        OrderDetail order = createOrder(records.productId(), records.warehouseId(), "2.0000");
        DispatchResult dispatch = dispatch(order);
        invoiceLockBarrier.set(new CyclicBarrier(2));

        List<Outcome<com.ricemill.commercial.sales.dto.InvoiceDetail>> outcomes = concurrently(
            () -> sales.finalizeInvoice(dispatch.invoiceId()),
            () -> sales.finalizeInvoice(dispatch.invoiceId()));

        assertEquals(2, outcomes.stream().filter(outcome -> outcome.failure() == null).count(),
            "Concurrent production/sales failures: " + outcomes);
        assertEquals(3, documentSequence.get());
        assertEquals("POSTED", scalarString(
            "select status from sales_invoices where id = :id", Map.of("id", dispatch.invoiceId())));
        assertEquals(1, scalar("""
            select count(*) from audit_logs
            where action = 'SALES_INVOICE_FINALIZED' and entity_id = :id
            """, Map.of("id", Long.toString(dispatch.invoiceId()))));
    }

    @Test
    void finalizedInvoicePartyDetailsStayUnchangedWhenMastersChange() {
        seedProduct(records.productId(), records.warehouseId(), "10.0000", "4.0000");
        OrderDetail order = createOrder(records.productId(), records.warehouseId(), "2.0000");
        DispatchResult dispatch = dispatch(order);
        String productCode = masters.findById(records.productId()).orElseThrow().getCode();
        LocalDate finalizeDate = LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        createMaster(records.actorId(), "TAX_RULE", Map.of(
            "productCode", productCode, "effectiveFrom", finalizeDate.toString(), "taxRate", "18.0000"));
        transactions.executeWithoutResult(status -> {
            entityManager.createNativeQuery("""
                update mills
                set name = 'Snapshot Seller', address = 'Seller address at finalize',
                    gstin = '29ABCDE1234F1Z5', phone = '1111111111',
                    bank_name = 'Snapshot Bank', bank_account_number = '12345678',
                    bank_ifsc = 'ABCD0123456'
                where id = :millId
                """).setParameter("millId", MILL_ID).executeUpdate();
            entityManager.createNativeQuery("""
                update master_records
                set name = 'Snapshot Buyer',
                    details = JSON_SET(details, '$.address', 'Buyer address at finalize',
                        '$.state', 'Telangana', '$.gstNumber', '36ABCDE1234F1Z5')
                where id = :id
                """).setParameter("id", records.customerId()).executeUpdate();
        });

        var finalized = withAuthentication(() -> sales.finalizeInvoice(dispatch.invoiceId()));

        assertTrue(finalized.printDetails().snapshotAvailable());
        assertEquals("Snapshot Seller", finalized.printDetails().seller().name());
        assertEquals("Seller address at finalize", finalized.printDetails().seller().address());
        assertEquals("Snapshot Buyer", finalized.printDetails().buyer().name());
        assertEquals("Buyer address at finalize", finalized.printDetails().buyer().address());
        assertEquals("36", finalized.customerStateCode());
        assertEquals("36", finalized.printDetails().buyer().stateCode());
        assertEquals(new BigDecimal("18.0000"), finalized.lines().get(0).igstRate());
        assertEquals(BigDecimal.ZERO.setScale(4), finalized.lines().get(0).cgstRate());
        transactions.executeWithoutResult(status -> {
            entityManager.createNativeQuery("""
                update mills
                set name = 'Changed Seller', address = 'Changed seller address',
                    gstin = null, phone = null, bank_name = 'Changed Bank'
                where id = :millId
                """).setParameter("millId", MILL_ID).executeUpdate();
            entityManager.createNativeQuery("""
                update master_records
                set name = 'Changed Buyer',
                    details = JSON_SET(details, '$.address', 'Changed buyer address',
                        '$.state', 'Odisha', '$.gstNumber', '21ABCDE1234F1Z5')
                where id = :id
                """).setParameter("id", records.customerId()).executeUpdate();
        });

        var reloaded = withAuthentication(() -> sales.invoiceDetail(dispatch.invoiceId()));

        assertEquals(finalized.printDetails(), reloaded.printDetails());
        assertEquals(1, scalar("select count(*) from sales_invoice_print_snapshots where invoice_id = :id",
            Map.of("id", dispatch.invoiceId())));
    }

    @Test
    void concurrentDraftCancellationRestoresStockOnlyOnce() throws Exception {
        seedProduct(records.productId(), records.warehouseId(), "10.0000", "4.0000");
        OrderDetail order = createOrder(records.productId(), records.warehouseId(), "2.0000");
        DispatchResult dispatch = dispatch(order);
        invoiceLockBarrier.set(new CyclicBarrier(2));

        List<Outcome<com.ricemill.commercial.sales.dto.InvoiceDetail>> outcomes = concurrently(
            () -> sales.cancelDispatch(dispatch.id(), "duplicate request race"),
            () -> sales.cancelDispatch(dispatch.id(), "duplicate request race"));

        assertSingleSuccess(outcomes);
        assertEquals("CANCELLED", scalarString(
            "select status from sales_invoices where id = :id", Map.of("id", dispatch.invoiceId())));
        assertDecimal("10.0000", productBalance(records.productId(), records.warehouseId()).getQuantityKg());
        assertEquals(0, scalar("""
            select dispatched_quantity_kg from sales_order_lines where sales_order_id = :id
            """, Map.of("id", order.id())));
        assertEquals(1, scalar("""
            select count(*) from product_stock_transactions
            where dispatch_line_id = (
                select id from sales_dispatch_lines where dispatch_id = :dispatchId
            ) and transaction_type = 'SALES_DISPATCH_CANCEL'
            """, Map.of("dispatchId", dispatch.id())));
    }

    @Test
    void cancellationRejectsLockedPeriodsAndFinalizedInvoicesAndDoesNotRepeat() {
        seedProduct(records.productId(), records.warehouseId(), "10.0000", "4.0000");
        OrderDetail lockedOrder = createOrder(records.productId(), records.warehouseId(), "2.0000");
        DispatchResult lockedDispatch = dispatch(lockedOrder);
        LocalDate dispatchDate = LocalDate.of(2026, 11, 11);
        doThrow(new ResponseStatusException(HttpStatus.LOCKED, "Period is locked."))
            .when(periodLocks).assertWritable(eq(MILL_ID), eq(dispatchDate), isNull());

        ResponseStatusException locked = assertThrows(ResponseStatusException.class,
            () -> withAuthentication(() -> sales.cancelDispatch(lockedDispatch.id(), "locked-period test")));
        assertEquals(HttpStatus.LOCKED, locked.getStatusCode());
        assertEquals("DRAFT", scalarString(
            "select status from sales_invoices where id = :id", Map.of("id", lockedDispatch.invoiceId())));
        doAnswer(invocation -> null).when(periodLocks).assertWritable(eq(MILL_ID), eq(dispatchDate), isNull());

        seedProduct(records.secondProductId(), records.warehouseId(), "10.0000", "4.0000");
        OrderDetail finalizedOrder = createOrder(records.secondProductId(), records.warehouseId(), "2.0000");
        DispatchResult finalizedDispatch = dispatch(finalizedOrder);
        withAuthentication(() -> sales.finalizeInvoice(finalizedDispatch.invoiceId()));
        ResponseStatusException finalized = assertThrows(ResponseStatusException.class,
            () -> withAuthentication(() -> sales.cancelDispatch(finalizedDispatch.id(), "finalized test")));
        assertEquals(HttpStatus.CONFLICT, finalized.getStatusCode());

        doAnswer(invocation -> null).when(periodLocks).assertWritable(eq(MILL_ID), eq(dispatchDate), isNull());
        withAuthentication(() -> sales.cancelDispatch(lockedDispatch.id(), "first cancellation"));
        ResponseStatusException repeated = assertThrows(ResponseStatusException.class,
            () -> withAuthentication(() -> sales.cancelDispatch(lockedDispatch.id(), "second cancellation")));
        assertEquals(HttpStatus.CONFLICT, repeated.getStatusCode());
        assertDecimal("10.0000", productBalance(records.productId(), records.warehouseId()).getQuantityKg());
        assertEquals(1, scalar("""
            select count(*) from product_stock_transactions
            where transaction_type = 'SALES_DISPATCH_CANCEL'
              and dispatch_line_id in (select id from sales_dispatch_lines where dispatch_id = :dispatchId)
            """, Map.of("dispatchId", lockedDispatch.id())));
    }

    @Test
    void finalizationUsesTheTaxRuleEffectiveOnTheInvoiceDate() {
        LocalDate invoiceDate = LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        LocalDate dispatchDate = invoiceDate.minusDays(1);
        seedProduct(records.productId(), records.warehouseId(), "10.0000", "4.0000");
        String productCode = masters.findById(records.productId()).orElseThrow().getCode();
        createMaster(records.actorId(), "TAX_RULE", Map.of(
            "productCode", productCode,
            "effectiveFrom", dispatchDate.toString(),
            "effectiveTo", dispatchDate.toString(),
            "taxRate", "5.0000"));
        createMaster(records.actorId(), "TAX_RULE", Map.of(
            "productCode", productCode,
            "effectiveFrom", invoiceDate.toString(),
            "taxRate", "18.0000"));
        OrderDetail order = withAuthentication(() -> sales.createOrder(new CreateOrderRequest(
            records.customerId(), dispatchDate.minusDays(1), null, "test", "invoice date tax rule",
            List.of(new OrderLineRequest(records.productId(), null, records.warehouseId(),
                new BigDecimal("2.0000"), BigDecimal.ONE, BigDecimal.ZERO)))));
        DispatchResult dispatch = dispatch(order, dispatchDate);

        withAuthentication(() -> sales.finalizeInvoice(dispatch.invoiceId()));

        assertDecimal("18.0000", scalarDecimal("""
            select tax_rate from sales_invoice_lines where invoice_id = :id
            """, Map.of("id", dispatch.invoiceId())));
        assertEquals(invoiceDate.toString(), scalarString("""
            select cast(invoice_date as char) from sales_invoices where id = :id
            """, Map.of("id", dispatch.invoiceId())));
    }

    @Test
    void productionCompletionAndSalesDispatchSerializeForTheSameProduct() throws Exception {
        seedProduct(records.productId(), records.warehouseId(), "7.0000", "5.0000");
        OrderDetail order = createOrder(records.productId(), records.warehouseId(), "7.0000");
        ProductionFixture batch = createCmrBatch(
            List.of(new OutputSeed("RICE", records.productId(), "10.0000", null, 0)),
            "10.0000", "100.0000", "0.0000");
        enableStockOverlap();

        List<Outcome<Object>> outcomes = concurrently(
            () -> production.complete(batch.batchId(), completeRequest()),
            () -> retryLock(() -> dispatch(order)));

        assertEquals(2, outcomes.stream().filter(outcome -> outcome.failure() == null).count(),
            "Concurrent production/sales failures: " + outcomes);
        assertDecimal("10.0000", productBalance(records.productId(), records.warehouseId()).getQuantityKg());
        BigDecimal dispatchUnitCost = scalarDecimal("""
            select t.unit_cost_per_kg from product_stock_transactions t
            join sales_dispatch_lines dl on dl.id = t.dispatch_line_id
            join sales_order_lines ol on ol.id = dl.sales_order_line_id
            where ol.sales_order_id = :orderId
            """, Map.of("orderId", order.id()));
        assertTrue(dispatchUnitCost.compareTo(new BigDecimal("5.0000")) == 0
            || dispatchUnitCost.compareTo(new BigDecimal("7.9412")) == 0);
        BigDecimal expectedAverageCost = dispatchUnitCost.compareTo(new BigDecimal("5.0000")) == 0
            ? new BigDecimal("10.0000") : dispatchUnitCost;
        assertDecimal(expectedAverageCost.toPlainString(),
            productBalance(records.productId(), records.warehouseId()).getAverageCostPerKg());
        assertEquals("COMPLETED", scalarString(
            "select status from production_batches where id = :id", Map.of("id", batch.batchId())));
        assertEquals("COMPLETED", scalarString(
            "select status from sales_orders where id = :id", Map.of("id", order.id())));
        assertEquals(1, scalar("""
            select count(*) from product_stock_transactions
            where batch_id = :batchId and transaction_type = 'PRODUCTION_OUTPUT'
            and quantity_delta_kg = 10.0000
            and unit_cost_per_kg = 10.0000
            """, Map.of("batchId", batch.batchId())));
        assertEquals(1, scalar("""
            select count(*) from product_stock_transactions t
            join sales_dispatch_lines dl on dl.id = t.dispatch_line_id
            join sales_order_lines ol on ol.id = dl.sales_order_line_id
            where ol.sales_order_id = :orderId and t.quantity_delta_kg = -7.0000
            """, Map.of("orderId", order.id())));
        assertEquals(1, scalar("select count(*) from sales_invoices where sales_order_id = :id",
            Map.of("id", order.id())));
    }

    @Test
    void productionConsumesMultiplePackagingItemsAndAddsFinishedProducts() {
        seedPackaging(records.packagingId(), records.warehouseId(), 10);
        seedPackaging(records.secondPackagingId(), records.warehouseId(), 12);
        ProductionFixture batch = createCmrBatch(List.of(
            new OutputSeed("RICE", records.productId(), "6.0000", records.packagingId(), 2),
            new OutputSeed("HUSK", records.secondProductId(), "4.0000", records.secondPackagingId(), 3)
        ), "10.0000", "100.0000", "0.0000");

        BatchDetail completed = withAuthentication(() -> production.complete(batch.batchId(), completeRequest()));

        assertEquals("COMPLETED", completed.status());
        assertDecimal("6.0000", productBalance(records.productId(), records.warehouseId()).getQuantityKg());
        assertDecimal("4.0000", productBalance(records.secondProductId(), records.warehouseId()).getQuantityKg());
        assertDecimal("10.0000",
            productBalance(records.productId(), records.warehouseId()).getAverageCostPerKg());
        assertDecimal("10.0000",
            productBalance(records.secondProductId(), records.warehouseId()).getAverageCostPerKg());
        assertEquals(8, packagingBalance(records.packagingId(), records.warehouseId()).getPieces());
        assertEquals(9, packagingBalance(records.secondPackagingId(), records.warehouseId()).getPieces());
        assertEquals(2, scalar("""
            select count(*) from product_stock_transactions
            where batch_id = :batchId and transaction_type = 'PRODUCTION_OUTPUT'
            """, Map.of("batchId", batch.batchId())));
        assertEquals(2, scalar("""
            select count(distinct packaging_id) from packaging_stock_transactions
            where mill_id = :millId and source_id = :batchId
            and transaction_type = 'PRODUCTION_CONSUMPTION'
            """, Map.of("millId", MILL_ID, "batchId", batch.batchId())));
        assertEquals(2, scalar("""
            select count(distinct packaging_id) from packaging_stock_transactions
            where mill_id = :millId and source_id = :batchId and quantity_delta_pieces < 0
            """, Map.of("millId", MILL_ID, "batchId", batch.batchId())));
    }

    @Test
    void concurrentDuplicateOpeningBalanceCommitsCreateOneBalanceAndLedgerRow() throws Exception {
        ImportBatch batch = createOpeningBalanceBatch();
        assertEquals(1, scalar("""
            select count(*) from opening_balance_import_batches
            where id = :id and mill_id = :millId and uploaded_by = :actorId and status = 'PREVIEWED'
            """, Map.of("id", batch.getId(), "millId", MILL_ID, "actorId", records.actorId())));
        importLockBarrier.set(new CyclicBarrier(2));

        List<Outcome<ImportResult>> outcomes = concurrently(
            () -> withAuthentication(() -> openingBalances.commit(batch.getId())),
            () -> withAuthentication(() -> openingBalances.commit(batch.getId())));

        assertSingleSuccess(outcomes);
        assertEquals("COMMITTED", scalarString(
            "select status from opening_balance_import_batches where id = :id", Map.of("id", batch.getId())));
        assertDecimal("5.0000", productBalance(records.productId(), records.warehouseId()).getQuantityKg());
        assertDecimal("0.0000",
            productBalance(records.productId(), records.warehouseId()).getAverageCostPerKg());
        assertEquals(1, scalar("""
            select count(*) from opening_balance_entries where import_batch_id = :id
            """, Map.of("id", batch.getId())));
        assertEquals(1, scalar("""
            select count(*) from product_stock_transactions where opening_balance_entry_id in
            (select id from opening_balance_entries where import_batch_id = :id)
            """, Map.of("id", batch.getId())));
    }

    @Test
    void cmrProductionAndConcurrentDeliveriesPreserveAgreementStock() throws Exception {
        ProductionFixture batch = createCmrBatch(
            List.of(new OutputSeed("RICE", records.productId(), "20.0000", null, 0)),
            "20.0000", "200.0000", "50.0000");
        withAuthentication(() -> production.complete(batch.batchId(), completeRequest()));
        CmrProductStockBalanceEntity produced = cmrBalance(batch.agreementId(), records.productId());
        assertDecimal("10.0000", produced.getQuantityKg());

        DeliveryRequest delivery = new DeliveryRequest(batch.agreementId(), LocalDate.of(2026, 11, 12),
            "RCPT-" + UUID.randomUUID(), "concurrent CMR delivery",
            List.of(new DeliveryLineRequest(records.productId(), records.warehouseId(), new BigDecimal("7.0000"))));
        enableStockOverlap();
        List<Outcome<DeliveryView>> outcomes = concurrently(
            () -> withAuthentication(() -> cmr.deliver(delivery)),
            () -> withAuthentication(() -> cmr.deliver(delivery)));

        assertSingleSuccess(outcomes);
        assertDecimal("3.0000", cmrBalance(batch.agreementId(), records.productId()).getQuantityKg());
        assertDecimal("10.0000", productBalance(records.productId(), records.warehouseId()).getQuantityKg());
        assertEquals(1, scalar("select count(*) from cmr_deliveries where agreement_id = :id",
            Map.of("id", batch.agreementId())));
        assertEquals(2, scalar("""
            select count(*) from cmr_product_stock_transactions
            where agreement_id = :id and product_id = :productId
            """, Map.of("id", batch.agreementId(), "productId", records.productId())));
        assertEquals(1, scalar("""
            select count(*) from cmr_product_stock_transactions
            where agreement_id = :id and transaction_type = 'PRODUCTION_OUTPUT'
            and quantity_delta_kg = 10.0000
            """, Map.of("id", batch.agreementId())));
        assertEquals(1, scalar("""
            select count(*) from cmr_product_stock_transactions
            where agreement_id = :id and transaction_type = 'DELIVERY'
            and quantity_delta_kg = -7.0000
            """, Map.of("id", batch.agreementId())));
        assertEquals(1, scalar("select count(*) from cmr_delivery_lines dl join cmr_deliveries d "
            + "on d.id = dl.delivery_id where d.agreement_id = :id", Map.of("id", batch.agreementId())));
    }

    @Test
    void salesLedgerFailureRollsBackStockDispatchInvoiceAndOrderStatus() {
        seedProduct(records.productId(), records.warehouseId(), "10.0000", "4.0000");
        OrderDetail order = createOrder(records.productId(), records.warehouseId(), "4.0000");
        doAnswer(invocation -> {
            throw new DataIntegrityViolationException("forced test ledger failure");
        }).when(salesRepository).update(eq("Q016"), any(Object[].class));

        org.junit.jupiter.api.Assertions.assertThrows(DataIntegrityViolationException.class,
            () -> dispatch(order));

        assertDecimal("10.0000", productBalance(records.productId(), records.warehouseId()).getQuantityKg());
        assertEquals("OPEN", scalarString("select status from sales_orders where id = :id",
            Map.of("id", order.id())));
        assertEquals(0, scalar("""
            select count(*) from sales_dispatches where sales_order_id = :id
            """, Map.of("id", order.id())));
        assertEquals(0, scalar("select count(*) from sales_invoices where sales_order_id = :id",
            Map.of("id", order.id())));
        assertEquals(0, scalar("""
            select count(*) from product_stock_transactions t
            join sales_dispatch_lines dl on dl.id = t.dispatch_line_id
            join sales_order_lines ol on ol.id = dl.sales_order_line_id
            where ol.sales_order_id = :id
            """, Map.of("id", order.id())));
    }

    private OrderDetail createOrder(long productId, long warehouseId, String quantity) {
        return withAuthentication(() -> sales.createOrder(new CreateOrderRequest(
            records.customerId(), LocalDate.of(2026, 11, 10), null, "test", "stock workflow",
            List.of(new OrderLineRequest(productId, null, warehouseId, new BigDecimal(quantity),
                BigDecimal.ONE, BigDecimal.ZERO)))));
    }

    private DispatchResult dispatch(OrderDetail order) {
        return dispatch(order, LocalDate.of(2026, 11, 11));
    }

    private DispatchResult dispatch(OrderDetail order, LocalDate dispatchDate) {
        BigDecimal quantity = order.lines().get(0).quantityKg();
        return withAuthentication(() -> sales.dispatch(order.id(), new DispatchRequest(
            dispatchDate, "TEST-123", "Test driver", quantity,
            BigDecimal.ZERO, null, "concurrent dispatch",
            List.of(new DispatchLineRequest(order.lines().get(0).id(), quantity)))));
    }

    private ProductionFixture createCmrBatch(List<OutputSeed> outputSeeds, String input, String cost,
                                               String clientPercent) {
        return transactions.execute(status -> {
            String suffix = UUID.randomUUID().toString().replace("-", "");
            CmrAgreementEntity agreement = entityManager.merge(new CmrAgreementEntity(MILL_ID,
                "CMR-" + suffix.substring(0, 8), "Stock workflow owner",
                "OWN-" + suffix.substring(0, 8), null,
                new BigDecimal("50.0000"), BigDecimal.ZERO, records.actorId()));
            entityManager.flush();
            for (String category : outputSeeds.stream().map(OutputSeed::category).distinct().toList()) {
                entityManager.createNativeQuery("""
                    insert into cmr_agreement_entitlements (agreement_id, output_category, client_percent)
                    values (:agreementId, :category, :percent)
                    """).setParameter("agreementId", agreement.getId())
                    .setParameter("category", category)
                    .setParameter("percent", new BigDecimal(clientPercent)).executeUpdate();
            }
            entityManager.createNativeQuery("""
                insert into cmr_paddy_lots
                    (mill_id, agreement_id, lot_number, variety_id, warehouse_id, received_at,
                     received_quantity_kg, available_quantity_kg, consumed_quantity_kg, status)
                values (:millId, :agreementId, :lotNumber, :varietyId, :warehouseId, :receivedAt,
                        :input, 0, :input, 'DEPLETED')
                """).setParameter("millId", MILL_ID).setParameter("agreementId", agreement.getId())
                .setParameter("lotNumber", "L-" + suffix.substring(0, 8))
                .setParameter("varietyId", records.varietyId())
                .setParameter("warehouseId", records.warehouseId())
                .setParameter("receivedAt", Instant.now())
                .setParameter("input", new BigDecimal(input)).executeUpdate();
            long lotId = ((Number) entityManager.createNativeQuery("select last_insert_id()")
                .getSingleResult()).longValue();
            ProductionBatchEntity batch = productionRepository.saveAndFlush(new ProductionBatchEntity(
                MILL_ID, "B-" + suffix.substring(0, 8), LocalDate.of(2026, 11, 10), null, lotId, agreement.getId(),
                new BigDecimal("50.0000"), records.warehouseId(), records.warehouseId(),
                new BigDecimal(input), "test line", null, "Test operator", Instant.now(),
                "stock workflow fixture", new BigDecimal("1000.0000"), new BigDecimal(cost), records.actorId()));
            List<ProductionOutputEntity> outputs = outputSeeds.stream().map(seed ->
                new ProductionOutputEntity(batch.getId(), seed.category(), seed.productId(),
                    new BigDecimal(seed.quantity()), null, seed.packagingPieces(), seed.packagingId(),
                    seed.packagingPieces(), null)).toList();
            productionOutputs.saveAll(outputs);
            productionOutputs.flush();
            return new ProductionFixture(batch.getId(), agreement.getId());
        });
    }

    private ImportBatch createOpeningBalanceBatch() {
        return transactions.execute(status -> {
            String productCode = masters.findById(records.productId()).orElseThrow().getCode();
            String warehouseCode = masters.findById(records.warehouseId()).orElseThrow().getCode();
            ImportRow row = new ImportRow(2, "STOCK", "PRODUCT", productCode, null, null,
                new BigDecimal("5.0000"), 0L, null, warehouseCode, List.of(),
                records.productId(), records.warehouseId());
            ImportBatch batch = new ImportBatch(MILL_ID, records.actorId(), "PREVIEWED", 1, 1, 0, List.of(row));
            return importBatches.saveAndFlush(batch);
        });
    }

    private void seedProduct(long productId, long warehouseId, String quantity, String averageCost) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID, List.of(productId), List.of());
            ProductBalanceKey key = new ProductBalanceKey(MILL_ID, warehouseId, productId);
            ProductStockBalanceEntity balance =
                stockLocks.lockProductBalances(MILL_ID, List.of(key), true).get(key);
            balance.setQuantityKg(new BigDecimal(quantity));
            balance.setAverageCostPerKg(new BigDecimal(averageCost));
            productBalances.save(balance);
        });
    }

    private void seedPackaging(long packagingId, long warehouseId, long pieces) {
        transactions.executeWithoutResult(status -> {
            stockLocks.lockStockMasters(MILL_ID, List.of(), List.of(packagingId));
            PackagingBalanceKey key = new PackagingBalanceKey(MILL_ID, warehouseId, packagingId);
            PackagingStockBalanceEntity balance =
                stockLocks.lockPackagingBalances(MILL_ID, List.of(key), true).get(key);
            balance.setPieces(pieces);
            packagingBalances.save(balance);
        });
    }

    private ProductStockBalanceEntity productBalance(long productId, long warehouseId) {
        return transactions.execute(status -> productBalances.findById(
            new ProductBalanceKey(MILL_ID, warehouseId, productId)).orElseThrow());
    }

    private PackagingStockBalanceEntity packagingBalance(long packagingId, long warehouseId) {
        return transactions.execute(status -> packagingBalances.findById(
            new PackagingBalanceKey(MILL_ID, warehouseId, packagingId)).orElseThrow());
    }

    private CmrProductStockBalanceEntity cmrBalance(long agreementId, long productId) {
        return transactions.execute(status -> {
            CmrProductStockBalanceId id = new CmrProductStockBalanceId(
                MILL_ID, agreementId, records.warehouseId(), productId);
            return cmrBalances.findById(id).orElseThrow();
        });
    }

    private long createMaster(long actorId, String type, Map<String, Object> details) {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        MasterRecordEntity master = new MasterRecordEntity(MILL_ID, type, suffix, "Stock workflow " + suffix,
            details, true, actorId);
        return masters.saveAndFlush(master).getId();
    }

    private int scalar(String sql, Map<String, ?> parameters) {
        return transactions.execute(status -> {
            var query = entityManager.createNativeQuery(sql);
            parameters.forEach(query::setParameter);
            return ((Number) query.getSingleResult()).intValue();
        });
    }

    private String scalarString(String sql, Map<String, ?> parameters) {
        return transactions.execute(status -> {
            var query = entityManager.createNativeQuery(sql);
            parameters.forEach(query::setParameter);
            return query.getSingleResult().toString();
        });
    }

    private BigDecimal scalarDecimal(String sql, Map<String, ?> parameters) {
        return transactions.execute(status -> {
            var query = entityManager.createNativeQuery(sql);
            parameters.forEach(query::setParameter);
            return (BigDecimal) query.getSingleResult();
        });
    }

    private void enableStockOverlap() {
        stockLockBarrier.set(new CyclicBarrier(2));
    }

    private <T> List<Outcome<T>> concurrently(Callable<T> first, Callable<T> second) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<T> firstResult = executor.submit(() -> concurrentCall(first, ready, start));
            Future<T> secondResult = executor.submit(() -> concurrentCall(second, ready, start));
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent service workers did not become ready.");
            }
            start.countDown();
            List<Outcome<T>> outcomes = new ArrayList<>();
            for (Future<T> result : List.of(firstResult, secondResult)) {
                try {
                    outcomes.add(new Outcome<>(result.get(45, TimeUnit.SECONDS), null));
                } catch (ExecutionException exception) {
                    outcomes.add(new Outcome<>(null, exception.getCause()));
                }
            }
            return outcomes;
        } finally {
            stockLockBarrier.set(null);
            importLockBarrier.set(null);
            invoiceLockBarrier.set(null);
            executor.shutdownNow();
        }
    }

    private <T> T concurrentCall(Callable<T> operation, CountDownLatch ready, CountDownLatch start)
        throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrent service test did not start.");
        }
        return withAuthentication(operation);
    }

    private <T> T retryLock(Callable<T> operation) throws Exception {
        CannotAcquireLockException lastFailure = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                return withAuthentication(operation);
            } catch (CannotAcquireLockException exception) {
                lastFailure = exception;
                Thread.sleep(100);
            }
        }
        throw lastFailure;
    }

    private <T> T withAuthentication(Callable<T> operation) {
        SecurityContext previous = SecurityContextHolder.getContext();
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

    private static void awaitBarrier(CyclicBarrier barrier) throws Exception {
        if (barrier != null) {
            barrier.await(20, TimeUnit.SECONDS);
        }
    }

    private static void assertSingleSuccess(List<? extends Outcome<?>> outcomes) {
        assertEquals(1, outcomes.stream().filter(outcome -> outcome.failure() == null).count(),
            "Concurrent outcomes: " + outcomes);
        Outcome<?> failure = outcomes.stream().filter(outcome -> outcome.failure() != null).findFirst().orElseThrow();
        assertTrue(failure.failure() instanceof ResponseStatusException);
        assertEquals(HttpStatus.CONFLICT, ((ResponseStatusException) failure.failure()).getStatusCode());
    }

    private static CompleteBatchRequest completeRequest() {
        return new CompleteBatchRequest(BigDecimal.ZERO, "WEIGHT", null);
    }

    private static void assertDecimal(String expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    private record TestRecords(long actorId, String username, long productId, long secondProductId,
                               long packagingId, long secondPackagingId, long warehouseId,
                               long customerId, long varietyId) {}
    private record OutputSeed(String category, long productId, String quantity, Long packagingId,
                              long packagingPieces) {}
    private record ProductionFixture(long batchId, long agreementId) {}
    private record Outcome<T>(T value, Throwable failure) {}
}
