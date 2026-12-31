package com.ricemill.operations.production.service;

import com.ricemill.procurement.cmr.rules.CmrRules;
import com.ricemill.administration.document.service.DocumentNumberService;
import com.ricemill.administration.period.service.PeriodLockService;
import com.ricemill.operations.production.dto.BatchDetail;
import com.ricemill.operations.production.dto.BatchSummary;
import com.ricemill.operations.production.dto.CmrBatchRequest;
import com.ricemill.operations.production.dto.CompleteBatchRequest;
import com.ricemill.operations.production.dto.CreateBatchRequest;
import com.ricemill.operations.production.dto.ExpenseRequest;
import com.ricemill.operations.production.dto.Lookups;
import com.ricemill.operations.production.dto.LotOption;
import com.ricemill.operations.production.dto.MasterOption;
import com.ricemill.operations.production.dto.Output;
import com.ricemill.operations.production.dto.OutputRequest;
import com.ricemill.operations.production.dto.PackagingStockOption;
import com.ricemill.operations.production.dto.ProductionReport;
import com.ricemill.operations.production.entity.CmrLotStock;
import com.ricemill.operations.production.entity.CmrOutputShare;
import com.ricemill.operations.production.entity.LotStock;
import com.ricemill.operations.production.entity.ProductTotals;
import com.ricemill.operations.production.entity.ProductStockTotal;
import com.ricemill.operations.production.entity.ProductionBatchEntity;
import com.ricemill.operations.production.entity.ProductionOutputEntity;
import com.ricemill.operations.production.entity.ProductionExpenseEntity;
import com.ricemill.operations.production.repository.ProductionNativeRepository;
import com.ricemill.operations.production.repository.ProductionNativeSql;
import com.ricemill.operations.production.repository.ProductionMasterRecordRepository;
import com.ricemill.operations.production.repository.ProductionUserRepository;
import com.ricemill.operations.production.repository.ProductionOutputRepository;
import com.ricemill.operations.production.repository.ProductionExpenseRepository;
import com.ricemill.operations.production.repository.ProductionCmrLotRepository;
import com.ricemill.operations.production.repository.ProductionCmrAgreementRepository;
import com.ricemill.operations.inventory.repository.PaddyLotRepository;
import com.ricemill.operations.inventory.repository.PaddyStockBalanceRepository;
import com.ricemill.operations.inventory.repository.PackagingStockBalanceRepository;
import com.ricemill.operations.inventory.repository.ProductStockBalanceRepository;
import com.ricemill.operations.inventory.entity.PackagingBalanceKey;
import com.ricemill.operations.inventory.entity.PackagingStockBalanceEntity;
import com.ricemill.operations.inventory.entity.ProductBalanceKey;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.service.StockBalanceLockService;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceId;
import com.ricemill.procurement.cmr.repository.CmrProductStockBalanceRepository;
import com.ricemill.operations.repository.NativeRow;
import com.ricemill.operations.production.rules.ProductionRules;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductionService {
    private static final BigDecimal ZERO = new BigDecimal("0.0000");
    private static final List<String> OUTPUT_CATEGORIES = List.of("RICE", "HUSK", "BRAN", "BROKEN_RICE", "OTHER");
    private static final List<String> EXPENSE_CATEGORIES = List.of("ELECTRICITY", "LABOUR", "PACKAGING", "OTHER");

    private final ProductionNativeRepository repository;
    private final ProductionMasterRecordRepository masterRecords;
    private final ProductionUserRepository users;
    private final ProductionOutputRepository outputs;
    private final ProductionExpenseRepository expenses;
    private final PaddyLotRepository paddyLots;
    private final PaddyStockBalanceRepository paddyBalances;
    private final ProductionCmrLotRepository cmrLots;
    private final ProductionCmrAgreementRepository cmrAgreements;
    private final ProductStockBalanceRepository productBalances;
    private final PackagingStockBalanceRepository packagingBalances;
    private final CmrProductStockBalanceRepository cmrProductBalances;
    private final StockBalanceLockService stockLocks;
    private final DocumentNumberService documentNumbers;
    private final PeriodLockService periodLocks;
    private final long millId;

    public ProductionService(ProductionNativeRepository repository, ProductionMasterRecordRepository masterRecords,
                            ProductionUserRepository users, ProductionOutputRepository outputs,
                            ProductionExpenseRepository expenses, PaddyLotRepository paddyLots,
                            PaddyStockBalanceRepository paddyBalances, ProductionCmrLotRepository cmrLots,
                            ProductionCmrAgreementRepository cmrAgreements,
                            ProductStockBalanceRepository productBalances,
                            PackagingStockBalanceRepository packagingBalances,
                            CmrProductStockBalanceRepository cmrProductBalances,
                            StockBalanceLockService stockLocks,
                            DocumentNumberService documentNumbers,
                            PeriodLockService periodLocks,
                            @Value("${ricemill.single-mill-id:1}") long millId) {
        this.repository = repository;
        this.masterRecords = masterRecords;
        this.users = users;
        this.outputs = outputs;
        this.expenses = expenses;
        this.paddyLots = paddyLots;
        this.paddyBalances = paddyBalances;
        this.cmrLots = cmrLots;
        this.cmrAgreements = cmrAgreements;
        this.productBalances = productBalances;
        this.packagingBalances = packagingBalances;
        this.cmrProductBalances = cmrProductBalances;
        this.stockLocks = stockLocks;
        this.documentNumbers = documentNumbers;
        this.periodLocks = periodLocks;
        this.millId = millId;
    }

    @Transactional(readOnly = true)
    public Lookups lookups() {
        List<LotOption> lots = paddyBalances.findAvailablePaddyStock(millId).stream()
            .map(row -> new LotOption(row.lotId(), row.lotNumber(), row.warehouseId(), row.varietyName(),
                row.warehouseName(), row.quantityKg(), row.purchaseId())).toList();
        return new Lookups(lots, masterOptions("WAREHOUSE"), masterOptions("PRODUCT"),
            masterOptions("PACKAGING"), masterOptions("GRADE"), masterOptions("MACHINE"),
            packagingBalances.findStockRows(millId, null, "%%").stream()
                .map(stock -> new PackagingStockOption(stock.itemId(), stock.warehouseId(),
                    stock.itemName(), stock.warehouseName(), stock.pieces())).toList());
    }

    @Transactional(readOnly = true)
    public List<BatchSummary> list(LocalDate fromDate, LocalDate toDate, int limit) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The start date must not be after the end date.");
        }
        return repository.query(ProductionNativeSql.Q003, row -> new BatchSummary(row.getLong("id"), row.getString("batch_number"),
                row.getDate("production_date").toLocalDate(), row.getString("status"), row.getString("lot_number"),
                row.getString("variety_name"), row.getBigDecimal("paddy_input_kg"), row.getBigDecimal("total_output_kg"),
                row.getBigDecimal("process_loss_kg"), row.getBigDecimal("mass_balance_difference_kg"),
                row.getBigDecimal("rice_yield_percent"), row.getBigDecimal("byproduct_yield_percent"),
                row.getBigDecimal("process_loss_percent"), row.getBigDecimal("total_cost_amount"),
                row.getLong("bag_count"), nullableLong(row, "cmr_agreement_id"),
                row.getBigDecimal("cmr_target_otr_percent"), row.getBigDecimal("cmr_actual_otr_percent")),
                millId, fromDate, fromDate, toDate, toDate, limit);
    }

    @Transactional(readOnly = true)
    public List<ProductionReport> report(LocalDate fromDate, LocalDate toDate, int limit) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The start date must not be after the end date.");
        }
        return repository.query(ProductionNativeSql.Q004, row -> new ProductionReport(row.getDate("production_date").toLocalDate(),
                row.getString("machine_name"), row.getLong("batch_count"), row.getBigDecimal("input_kg"),
                row.getBigDecimal("output_kg"), row.getBigDecimal("rice_yield_percent"),
                row.getBigDecimal("byproduct_yield_percent"), row.getBigDecimal("process_loss_percent"),
                row.getBigDecimal("batch_cost")), millId, fromDate, fromDate, toDate, toDate, limit);
    }

    @Transactional(readOnly = true)
    public BatchDetail get(long id) {
        BatchDetail batch = batch(id, false);
        return batch.withLines(outputs.findOutputLines(id), expenses.findExpenseLines(id));
    }

    @Transactional
    public BatchDetail create(CreateBatchRequest request) {
        periodLocks.assertWritable(millId, request.productionDate(), null);
        long actorId = currentUserId();
        LotStock lot = lockLot(request.paddyLotId(), request.inputWarehouseId());
        if (lot.availableKg().compareTo(request.paddyInputKg()) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The requested paddy quantity exceeds available lot stock.");
        }
        requireActiveMaster(request.inputWarehouseId(), "WAREHOUSE");
        requireActiveMaster(request.outputWarehouseId(), "WAREHOUSE");
        if (request.machineId() != null) requireActiveMaster(request.machineId(), "MACHINE");
        BigDecimal paddyUnitCost = paddyLots.findLotCost(request.paddyLotId(), millId).stream()
            .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paddy lot not found."))
            .unitCostPerKg();
        BigDecimal paddyCost = request.paddyInputKg().multiply(paddyUnitCost).setScale(4, RoundingMode.HALF_UP);
        LocalDate productionDate = request.productionDate();
        String number = documentNumbers.nextNumber(millId, "PRD", productionDate);
        Instant startedAt = parseInstant(request.startedAt());
        ProductionBatchEntity batch = repository.save(new ProductionBatchEntity(millId, number, productionDate,
            request.paddyLotId(), null, null, null, request.inputWarehouseId(), request.outputWarehouseId(),
            request.paddyInputKg(), clean(request.productionLine()), request.machineId(), request.operatorName().trim(),
            startedAt, clean(request.remarks()), configuredToleranceKg(request.paddyInputKg()), paddyCost, actorId));
        Long batchId = batch.getId();

        int lotUpdated = repository.update(ProductionNativeSql.Q010, request.paddyInputKg(), request.paddyInputKg(), request.paddyInputKg(),
            request.paddyLotId(), millId, request.paddyInputKg());
        if (lotUpdated != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Paddy lot quantity changed while the batch was being created.");
        }
        if (repository.update(ProductionNativeSql.Q011, request.paddyInputKg(), millId, request.paddyLotId(), request.inputWarehouseId(),
            request.paddyInputKg()) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Paddy stock changed while the batch was being created.");
        }
        repository.update(ProductionNativeSql.Q012, request.inputWarehouseId(), request.paddyInputKg().negate(), batchId, actorId,
            "Paddy issued to production batch " + number, request.paddyLotId(), millId);
        audit(actorId, "PRODUCTION_BATCH_CREATED", "production_batch", batchId, null,
            "batchNumber", number, "paddyInputKg", request.paddyInputKg());
        return get(batchId);
    }

    @Transactional
    public BatchDetail createCmrBatch(CmrBatchRequest request) {
        periodLocks.assertWritable(millId, request.productionDate(), null);
        long actorId = currentUserId();
        CmrLotStock lot;
        try {
            var lockedLot = cmrLots.findLockedActiveLot(request.cmrPaddyLotId(), millId).stream().findFirst()
                .orElseThrow(() -> new EmptyResultDataAccessException(1));
            BigDecimal targetOtr = cmrAgreements.findActiveTargetOtr(lockedLot.getAgreementId(), millId)
                .orElseThrow(() -> new EmptyResultDataAccessException(1));
            lot = new CmrLotStock(lockedLot.getId(), lockedLot.getAgreementId(), lockedLot.getWarehouseId(),
                lockedLot.getVarietyId(), lockedLot.getAvailableQuantityKg(), targetOtr);
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active custom milling paddy lot not found.");
        }
        if (lot.availableKg().compareTo(request.paddyInputKg()) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The requested quantity exceeds client-owned paddy stock.");
        }
        requireActiveMaster(request.inputWarehouseId(), "WAREHOUSE");
        requireActiveMaster(request.outputWarehouseId(), "WAREHOUSE");
        if (lot.warehouseId() != request.inputWarehouseId()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The input warehouse must match the selected client-owned paddy lot.");
        }
        if (request.machineId() != null) requireActiveMaster(request.machineId(), "MACHINE");
        String number = documentNumbers.nextNumber(millId, "PRD", request.productionDate());
        Instant startedAt = parseInstant(request.startedAt());
        ProductionBatchEntity batch = repository.save(new ProductionBatchEntity(millId, number, request.productionDate(),
            null, lot.id(), lot.agreementId(), lot.targetOtrPercent(), request.inputWarehouseId(),
            request.outputWarehouseId(), request.paddyInputKg(), clean(request.productionLine()), request.machineId(),
            request.operatorName().trim(), startedAt, clean(request.remarks()),
            configuredToleranceKg(request.paddyInputKg()), BigDecimal.ZERO, actorId));
        Long batchId = batch.getId();
        int updated = repository.update(ProductionNativeSql.Q016, request.paddyInputKg(), request.paddyInputKg(), request.paddyInputKg(),
            lot.id(), millId, request.paddyInputKg());
        if (updated != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Client-owned paddy stock changed while the batch was being created.");
        }
        repository.update(ProductionNativeSql.Q017, millId, lot.id(), request.paddyInputKg().negate(), batchId, actorId,
            "Client-owned paddy issued to production batch " + number);
        audit(actorId, "CMR_PRODUCTION_BATCH_CREATED", "production_batch", batchId, null,
            "batchNumber", number, "paddyInputKg", request.paddyInputKg());
        return get(batchId);
    }

    @Transactional
    public BatchDetail saveOutputs(long id, List<OutputRequest> requests) {
        BatchDetail batch = batch(id, true);
        requireInProgress(batch);
        for (OutputRequest request : requests) validateOutput(request);
        outputs.deleteByBatchId(id);
        outputs.saveAll(requests.stream().map(output -> new ProductionOutputEntity(id,
            output.category().toUpperCase(Locale.ROOT), output.productId(), output.quantityKg(), output.gradeId(),
            output.bagCount() == null ? 0 : output.bagCount(), output.packagingId(),
            output.packagingPieces() == null ? 0 : output.packagingPieces(), output.nrvPerKg())).toList());
        return get(id);
    }

    @Transactional
    public BatchDetail saveExpenses(long id, List<ExpenseRequest> requests) {
        BatchDetail batch = batch(id, true);
        requireInProgress(batch);
        for (ExpenseRequest expense : requests) validateExpense(expense);
        expenses.deleteByBatchIdAndOperationalExpenseIdIsNull(id);
        expenses.saveAll(requests.stream().map(expense -> new ProductionExpenseEntity(id,
            expense.category().toUpperCase(Locale.ROOT), expense.description().trim(), expense.amount())).toList());
        return get(id);
    }

    @Transactional
    public BatchDetail complete(long id, CompleteBatchRequest request) {
        batch(id, true);
        BatchDetail batch = get(id);
        requireInProgress(batch);
        periodLocks.assertWritable(millId, batch.productionDate(), null);
        BigDecimal loss = request.processLossKg();
        if (loss.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Process loss cannot be negative.");
        }
        String method = request.costAllocationMethod().trim().toUpperCase(Locale.ROOT);
        if (!List.of("WEIGHT", "NRV").contains(method)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cost allocation method must be WEIGHT or NRV.");
        }
        List<OutputRequest> requestedOutputs = batch.outputs().stream()
            .map(output -> new OutputRequest(output.category(), output.productId(), output.quantityKg(),
                output.gradeId(), output.bagCount(), output.bagTypeId(), output.packagingPieces(), output.nrvPerKg()))
            .toList();
        if (requestedOutputs.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Record at least one measured output before completing the batch.");
        }
        ProductionRules.MassBalance mass = ProductionRules.calculate(batch.paddyInputKg(), requestedOutputs, loss);
        BigDecimal tolerance = batch.toleranceKg();
        boolean outsideTolerance = mass.differenceKg().abs().compareTo(tolerance) > 0;
        Long reviewerId = null;
        String reason = clean(request.toleranceReviewReason());
        if (outsideTolerance) {
            if (reason == null || reason.isBlank()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Mass balance is outside the configured tolerance. An authorized review reason is required.");
            }
            requireToleranceReviewer();
            reviewerId = currentUserId();
        }
        BigDecimal expenseCost = expenses.sumForBatch(id);
        BigDecimal totalCost = batch.paddyCostAmount().add(expenseCost).setScale(4, RoundingMode.HALF_UP);
        allocateCosts(id, batch.outputs(), totalCost, method);
        long actorId = currentUserId();
        Map<Long, Long> consumedPieces = packagingUsage(id);
        Long agreementId = batch.cmrAgreementId();
        List<ProductStockTotal> productTotals = agreementId == null ? outputs.sumProductTotals(id) : List.of();
        List<CmrOutputShare> outputShares = agreementId == null ? List.of()
            : outputs.findCmrOutputShares(agreementId, id);
        Map<Long, ProductTotals> millTotals = new HashMap<>();
        Map<Long, BigDecimal> clientTotals = new HashMap<>();
        if (agreementId != null) {
            long unmatched = outputs.countCategoriesWithoutEntitlement(agreementId, id);
            if (unmatched > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The custom milling agreement is missing an entitlement for an output category in this batch.");
            }
            for (CmrOutputShare share : outputShares) {
                CmrRules.EntitlementSplit split = CmrRules.split(share.quantityKg(), share.clientPercent());
                if (split.clientKg().signum() > 0) {
                    clientTotals.merge(share.productId(), split.clientKg(), BigDecimal::add);
                }
                if (split.millKg().signum() > 0) {
                    BigDecimal millCost = share.costAmount().multiply(split.millKg())
                        .divide(share.quantityKg(), 4, RoundingMode.HALF_UP);
                    ProductTotals current = millTotals.get(share.productId());
                    millTotals.put(share.productId(), current == null
                        ? new ProductTotals(split.millKg(), millCost)
                        : new ProductTotals(current.quantityKg().add(split.millKg()),
                            current.costAmount().add(millCost)));
                }
            }
        }
        List<ProductBalanceKey> productKeys = new java.util.ArrayList<>();
        Set<Long> productIds = new HashSet<>();
        if (agreementId == null) {
            for (ProductStockTotal total : productTotals) {
                productKeys.add(new ProductBalanceKey(millId, batch.outputWarehouseId(), total.productId()));
                productIds.add(total.productId());
            }
        } else {
            for (Map.Entry<Long, ProductTotals> entry : millTotals.entrySet()) {
                productKeys.add(new ProductBalanceKey(millId, batch.outputWarehouseId(), entry.getKey()));
                productIds.add(entry.getKey());
            }
            for (Map.Entry<Long, BigDecimal> entry : clientTotals.entrySet()) productIds.add(entry.getKey());
        }
        List<PackagingBalanceKey> packagingKeys = consumedPieces.entrySet().stream()
            .filter(entry -> entry.getValue() > 0)
            .map(entry -> new PackagingBalanceKey(millId, batch.outputWarehouseId(), entry.getKey()))
            .toList();
        stockLocks.lockStockMasters(millId, productIds,
            packagingKeys.stream().map(PackagingBalanceKey::getPackagingId).toList());
        Map<ProductBalanceKey, ProductStockBalanceEntity> lockedProducts =
            stockLocks.lockProductBalances(millId, productKeys, true);
        Map<PackagingBalanceKey, PackagingStockBalanceEntity> lockedPackaging =
            stockLocks.lockPackagingBalances(millId, packagingKeys, true);
        Map<CmrProductStockBalanceId, CmrProductStockBalanceEntity> lockedCmrProducts =
            agreementId == null ? Map.of()
                : lockCmrProductBalances(agreementId, batch.outputWarehouseId(), clientTotals.keySet());
        consumePackaging(consumedPieces, batch.outputWarehouseId(), actorId, id, lockedPackaging);
        updateProductInventory(id, batch.outputWarehouseId(), agreementId, actorId, productTotals, outputShares,
            millTotals, clientTotals, lockedProducts, lockedCmrProducts);
        BigDecimal actualOtr = null;
        if (batch.cmrAgreementId() != null) {
            BigDecimal riceOutput = batch.outputs().stream()
                .filter(output -> "RICE".equals(output.category()) || "BROKEN_RICE".equals(output.category()))
                .map(Output::quantityKg).reduce(BigDecimal.ZERO, BigDecimal::add);
            actualOtr = CmrRules.actualOtr(riceOutput, batch.paddyInputKg());
        }
        Instant endedAt = Instant.now();
        repository.update(ProductionNativeSql.Q023, Timestamp.from(endedAt), loss, mass.totalOutputKg(), mass.differenceKg(), tolerance,
            mass.riceYieldPercent(), mass.byproductYieldPercent(), mass.processLossPercent(), method,
            expenseCost, totalCost, outsideTolerance ? reason.trim() : null, reviewerId, Timestamp.from(endedAt),
            actualOtr, id, millId);
        if (batch.cmrAgreementId() != null) {
            repository.update(ProductionNativeSql.Q024, millId, id, batch.productionDate(), batch.paddyInputKg(), batch.paddyInputKg(),
                batch.cmrAgreementId(), millId);
        }
        audit(currentUserId(), "PRODUCTION_BATCH_COMPLETED", "production_batch", id, reason,
            "massBalanceDifferenceKg", mass.differenceKg(), "totalCostAmount", totalCost);
        return get(id);
    }

    @Transactional
    public BatchDetail cancel(long id, String reason) {
        BatchDetail batch = batch(id, true);
        requireInProgress(batch);
        periodLocks.assertWritable(millId, batch.productionDate(), null);
        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A cancellation reason is required.");
        }
        if (batch.cmrAgreementId() != null) {
            int restored = repository.update(ProductionNativeSql.Q025, batch.paddyInputKg(), batch.paddyInputKg(), batch.cmrPaddyLotId(), millId,
                batch.cmrAgreementId(), batch.paddyInputKg());
            if (restored != 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "The client-owned paddy could not be restored; no cancellation was posted.");
            }
            repository.update(ProductionNativeSql.Q026, millId, batch.cmrPaddyLotId(), batch.paddyInputKg(), id, currentUserId(), reason.trim());
        } else {
        LotStock lot = lockLot(batch.paddyLotId(), batch.inputWarehouseId());
        int lotUpdated = repository.update(ProductionNativeSql.Q027, batch.paddyInputKg(), batch.paddyInputKg(), batch.paddyLotId(), millId, batch.paddyInputKg());
        if (lotUpdated != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The paddy lot could not be restored; no cancellation was posted.");
        }
        int balanceUpdated = repository.update(ProductionNativeSql.Q028, batch.paddyInputKg(), millId, batch.paddyLotId(), lot.warehouseId());
        if (balanceUpdated != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The paddy stock balance could not be restored; no cancellation was posted.");
        }
        repository.update(ProductionNativeSql.Q029, batch.inputWarehouseId(), batch.paddyInputKg(), id, currentUserId(), reason.trim(),
            batch.paddyLotId(), millId);
        }
        repository.update(ProductionNativeSql.Q030, id, millId);
        audit(currentUserId(), "PRODUCTION_BATCH_CANCELLED", "production_batch", id, reason.trim(),
            "paddyInputKgRestored", batch.paddyInputKg(), "status", "CANCELLED");
        return get(id);
    }

    private void allocateCosts(long batchId, List<Output> outputs, BigDecimal totalCost, String method) {
        BigDecimal denominator = BigDecimal.ZERO;
        for (Output output : outputs) {
            BigDecimal basis;
            if ("NRV".equals(method)) {
                if (output.nrvPerKg() == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "NRV allocation requires a net realizable value per kg for every output.");
                }
                basis = output.quantityKg().multiply(output.nrvPerKg());
            } else {
                basis = output.quantityKg();
            }
            denominator = denominator.add(basis);
        }
        if (denominator.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cost allocation requires a positive output allocation basis.");
        }
        BigDecimal remainingCost = totalCost;
        for (int index = 0; index < outputs.size(); index++) {
            Output output = outputs.get(index);
            BigDecimal basis = "NRV".equals(method)
                ? output.quantityKg().multiply(output.nrvPerKg()) : output.quantityKg();
            BigDecimal allocated = index == outputs.size() - 1 ? remainingCost
                : totalCost.multiply(basis).divide(denominator, 4, RoundingMode.HALF_UP)
                    .min(remainingCost).max(BigDecimal.ZERO);
            remainingCost = remainingCost.subtract(allocated);
            BigDecimal unitCost = allocated.divide(output.quantityKg(), 4, RoundingMode.HALF_UP);
            this.outputs.updateCost(output.id(), batchId, allocated, unitCost);
        }
    }

    private Map<CmrProductStockBalanceId, CmrProductStockBalanceEntity> lockCmrProductBalances(
        long agreementId, long warehouseId, Set<Long> productIds
    ) {
        Map<CmrProductStockBalanceId, CmrProductStockBalanceEntity> locked = new java.util.LinkedHashMap<>();
        for (long productId : productIds.stream().sorted().toList()) {
            CmrProductStockBalanceId key = new CmrProductStockBalanceId(millId, agreementId, warehouseId, productId);
            CmrProductStockBalanceEntity balance = cmrProductBalances.findForUpdate(
                millId, agreementId, warehouseId, productId).orElse(null);
            if (balance == null) {
                balance = cmrProductBalances.save(new CmrProductStockBalanceEntity(
                    millId, agreementId, warehouseId, productId, ZERO));
            }
            locked.put(key, balance);
        }
        return locked;
    }

    private void updateProductInventory(long batchId, long warehouseId, Long agreementId, long actorId,
                                        List<ProductStockTotal> productTotals, List<CmrOutputShare> outputShares,
                                        Map<Long, ProductTotals> millTotals, Map<Long, BigDecimal> clientTotals,
                                        Map<ProductBalanceKey, ProductStockBalanceEntity> lockedProducts,
                                        Map<CmrProductStockBalanceId, CmrProductStockBalanceEntity> lockedCmrProducts) {
        if (agreementId == null) {
            for (ProductStockTotal total : productTotals) {
                ProductBalanceKey key = new ProductBalanceKey(millId, warehouseId, total.productId());
                ProductStockBalanceEntity balance = lockedProducts.get(key);
                BigDecimal unitCost = total.costAmount().divide(total.quantityKg(), 4, RoundingMode.HALF_UP);
                BigDecimal quantity = balance.getQuantityKg().add(total.quantityKg());
                BigDecimal nextAverage = quantity.signum() == 0 ? ZERO
                    : balance.getQuantityKg().multiply(balance.getAverageCostPerKg())
                        .add(total.quantityKg().multiply(unitCost))
                        .divide(quantity, 4, RoundingMode.HALF_UP);
                balance.setQuantityKg(quantity);
                balance.setAverageCostPerKg(nextAverage);
                productBalances.save(balance);
                repository.update(ProductionNativeSql.Q035, millId, warehouseId, total.productId(),
                    batchId, total.quantityKg(), unitCost);
            }
            return;
        }

        for (CmrOutputShare share : outputShares) {
            CmrRules.EntitlementSplit split = CmrRules.split(share.quantityKg(), share.clientPercent());
            if (split.clientKg().signum() > 0) {
                CmrProductStockBalanceId key =
                    new CmrProductStockBalanceId(millId, agreementId, warehouseId, share.productId());
                CmrProductStockBalanceEntity balance = lockedCmrProducts.get(key);
                balance.setQuantityKg(balance.getQuantityKg().add(split.clientKg()));
                cmrProductBalances.save(balance);
                repository.update(ProductionNativeSql.Q039, millId, agreementId, warehouseId,
                    share.productId(), batchId, split.clientKg(), actorId);
            }
        }
        for (Map.Entry<Long, ProductTotals> entry : millTotals.entrySet()) {
            BigDecimal quantity = entry.getValue().quantityKg();
            BigDecimal unitCost = entry.getValue().costAmount().divide(quantity, 4, RoundingMode.HALF_UP);
            ProductBalanceKey key = new ProductBalanceKey(millId, warehouseId, entry.getKey());
            ProductStockBalanceEntity balance = lockedProducts.get(key);
            BigDecimal nextQuantity = balance.getQuantityKg().add(quantity);
            BigDecimal nextAverage = nextQuantity.signum() == 0 ? ZERO
                : balance.getQuantityKg().multiply(balance.getAverageCostPerKg())
                    .add(quantity.multiply(unitCost))
                    .divide(nextQuantity, 4, RoundingMode.HALF_UP);
            balance.setQuantityKg(nextQuantity);
            balance.setAverageCostPerKg(nextAverage);
            productBalances.save(balance);
            repository.update(ProductionNativeSql.Q035, millId, warehouseId, entry.getKey(),
                batchId, quantity, unitCost);
        }
    }

    private Map<Long, Long> packagingUsage(long batchId) {
        Map<Long, Long> consumedPieces = new HashMap<>();
        for (Object[] row : outputs.sumPackagingUse(batchId)) {
            consumedPieces.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return consumedPieces;
    }

    private void consumePackaging(Map<Long, Long> consumedPieces, long warehouseId, long actorId, long batchId,
                                  Map<PackagingBalanceKey, PackagingStockBalanceEntity> lockedPackaging) {
        for (Map.Entry<Long, Long> entry : consumedPieces.entrySet()) {
            long pieces = entry.getValue();
            if (pieces == 0) continue;
            PackagingBalanceKey key = new PackagingBalanceKey(millId, warehouseId, entry.getKey());
            PackagingStockBalanceEntity balance = lockedPackaging.get(key);
            if (balance.getPieces() < pieces) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Insufficient packaging stock in the selected output warehouse.");
            }
            balance.setPieces(balance.getPieces() - pieces);
            packagingBalances.save(balance);
            repository.update(ProductionNativeSql.Q044, millId, warehouseId, entry.getKey(), -pieces, batchId, actorId);
        }
    }

    private List<MasterOption> masterOptions(String type) {
        return masterRecords.findByMillIdAndRecordTypeAndActiveTrueAndDeletedAtIsNullOrderByNameAscIdAsc(millId, type)
            .stream().map(record -> new MasterOption(record.getId(), record.getCode(), record.getName())).toList();
    }

    private BatchDetail batch(long id, boolean forUpdate) {
        String suffix = forUpdate ? ProductionNativeSql.FOR_UPDATE : "";
        try {
            return repository.queryForObject(ProductionNativeSql.Q046 + suffix, row -> new BatchDetail(row.getLong("id"), row.getString("batch_number"),
                row.getDate("production_date").toLocalDate(), row.getString("status"), nullableLong(row, "paddy_lot_id"),
                row.getString("lot_number"), row.getString("variety_name"), row.getLong("input_warehouse_id"),
                row.getString("input_warehouse_name"), row.getLong("output_warehouse_id"),
                row.getString("output_warehouse_name"), row.getBigDecimal("paddy_input_kg"),
                row.getString("production_line"), nullableLong(row, "machine_id"), row.getString("machine_name"),
                row.getString("operator_name"), instant(row.getTimestamp("started_at")),
                instant(row.getTimestamp("ended_at")), row.getString("remarks"), row.getBigDecimal("process_loss_kg"),
                row.getBigDecimal("total_output_kg"), row.getBigDecimal("mass_balance_difference_kg"),
                row.getBigDecimal("tolerance_kg"), row.getBigDecimal("rice_yield_percent"),
                row.getBigDecimal("byproduct_yield_percent"), row.getBigDecimal("process_loss_percent"),
                row.getString("cost_allocation_method"), row.getBigDecimal("paddy_cost_amount"),
                row.getBigDecimal("expense_cost_amount"), row.getBigDecimal("total_cost_amount"),
                row.getString("tolerance_review_reason"), instant(row.getTimestamp("created_at")),
                instant(row.getTimestamp("completed_at")), List.of(), List.of(),
                nullableLong(row, "cmr_paddy_lot_id"), nullableLong(row, "cmr_agreement_id"),
                row.getBigDecimal("cmr_target_otr_percent"), row.getBigDecimal("cmr_actual_otr_percent")), id, millId);
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Production batch not found.");
        }
    }

    private LotStock lockLot(long lotId, long warehouseId) {
        try {
            var stock = paddyBalances.findLockedPaddyStock(millId, lotId, warehouseId).stream()
                .findFirst().orElseThrow(() -> new EmptyResultDataAccessException(1));
            return new LotStock(stock.getLotId(), stock.getWarehouseId(), stock.getVarietyId(), stock.getQuantityKg());
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Available paddy lot not found.");
        }
    }

    private void requireActiveMaster(long id, String type) {
        if (!masterRecords.existsByIdAndMillIdAndRecordTypeAndActiveTrueAndDeletedAtIsNull(id, millId, type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select an active " + type.toLowerCase(Locale.ROOT) + ".");
        }
    }

    private void validateOutput(OutputRequest output) {
        if (output.category() == null || !OUTPUT_CATEGORIES.contains(output.category().toUpperCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a supported production output category.");
        }
        if (output.quantityKg() == null || output.quantityKg().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Output quantity must be greater than zero.");
        }
        requireActiveMaster(output.productId(), "PRODUCT");
        if (output.gradeId() != null) requireActiveMaster(output.gradeId(), "GRADE");
        if (output.packagingId() != null) requireActiveMaster(output.packagingId(), "PACKAGING");
        if (output.packagingPieces() != null && output.packagingPieces() > 0 && output.packagingId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a packaging type when recording packaging pieces consumed.");
        }
        if (output.bagCount() != null && output.bagCount() < 0
            || output.packagingPieces() != null && output.packagingPieces() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bag and packaging counts cannot be negative.");
        }
        if (output.nrvPerKg() != null && output.nrvPerKg().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "NRV per kg cannot be negative.");
        }
    }

    private void validateExpense(ExpenseRequest expense) {
        if (expense.category() == null || !EXPENSE_CATEGORIES.contains(expense.category().toUpperCase(Locale.ROOT))
            || expense.description() == null || expense.description().isBlank() || expense.description().length() > 160
            || expense.amount() == null || expense.amount().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid expense category, description, and non-negative amount.");
        }
    }

    private BigDecimal configuredToleranceKg(BigDecimal inputKg) {
        return masterRecords.findActiveByTypeNewestFirst(millId, "MILLING_CONFIGURATION").stream()
            .filter(record -> "PRODUCTION_TOLERANCE".equalsIgnoreCase(
                String.valueOf(record.getDetails().get("configurationType"))))
            .findFirst()
            .map(record -> ProductionRules.tolerance(inputKg,
                decimalDetail(record.getDetails().get("toleranceKg")),
                decimalDetail(record.getDetails().get("tolerancePercent"))))
            .orElse(ZERO);
    }

    private static BigDecimal decimalDetail(Object value) {
        return value == null ? null : new BigDecimal(value.toString());
    }

    private void requireInProgress(BatchDetail batch) {
        if (!"IN_PROGRESS".equals(batch.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an in-progress production batch can be changed.");
        }
    }

    private void requireToleranceReviewer() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities().stream()
            .noneMatch(authority -> authority.getAuthority().equals("PRODUCTION_TOLERANCE_REVIEW"))) {
            throw new AccessDeniedException("Only an authorized Manager or Admin can review an out-of-tolerance batch.");
        }
    }

    private void audit(long actorId, String action, String entityType, long entityId, String reason,
                       String key1, Object value1, String key2, Object value2) {
        repository.update(ProductionNativeSql.Q050, millId, actorId, action, entityType, Long.toString(entityId), key1, value1, key2, value2,
            clean(reason));
    }

    private long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("An authenticated user is required.");
        }
        Long userId = users.findByUsername(authentication.getName()).map(user -> user.getId()).orElse(null);
        if (userId == null) throw new AccessDeniedException("The authenticated user was not found.");
        return userId;
    }

    private static Instant parseInstant(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start time must be an ISO-8601 timestamp with timezone.");
        }
    }

    private static Instant instant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    private static Long nullableLong(NativeRow row, String column) {
        long value = row.getLong(column);
        return row.wasNull() ? null : value;
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}
