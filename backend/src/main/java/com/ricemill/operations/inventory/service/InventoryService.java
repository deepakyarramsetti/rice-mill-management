package com.ricemill.operations.inventory.service;

import com.ricemill.administration.document.service.DocumentNumberService;
import com.ricemill.operations.inventory.dto.AdjustmentRequest;
import com.ricemill.operations.inventory.dto.InventoryLookups;
import com.ricemill.operations.inventory.dto.LedgerRow;
import com.ricemill.operations.inventory.dto.MasterOption;
import com.ricemill.operations.inventory.dto.MovementResult;
import com.ricemill.operations.inventory.dto.PaddyOption;
import com.ricemill.operations.inventory.dto.ReconciliationRow;
import com.ricemill.operations.inventory.dto.StockRow;
import com.ricemill.operations.inventory.dto.TransferRequest;
import com.ricemill.operations.inventory.entity.PaddyLot;
import com.ricemill.operations.inventory.entity.PaddyLotEntity;
import com.ricemill.operations.inventory.entity.ProductBalanceKey;
import com.ricemill.operations.inventory.entity.PackagingBalanceKey;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.entity.PackagingStockBalanceEntity;
import com.ricemill.operations.inventory.entity.InventoryMovementEntity;
import com.ricemill.operations.inventory.repository.InventoryNativeRepository;
import com.ricemill.operations.inventory.repository.InventoryNativeSql;
import com.ricemill.operations.inventory.repository.InventoryMasterRecordRepository;
import com.ricemill.operations.inventory.repository.InventoryUserRepository;
import com.ricemill.operations.inventory.repository.PaddyLotRepository;
import com.ricemill.operations.inventory.repository.PaddyStockBalanceRepository;
import com.ricemill.operations.inventory.repository.ProductStockBalanceRepository;
import com.ricemill.operations.inventory.repository.PackagingStockBalanceRepository;
import com.ricemill.administration.period.service.PeriodLockService;
import com.ricemill.operations.repository.NativeRow;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
public class InventoryService {
    private static final BigDecimal ZERO = new BigDecimal("0.0000");

    private final InventoryNativeRepository repository;
    private final InventoryMasterRecordRepository masterRecords;
    private final InventoryUserRepository users;
    private final PaddyLotRepository paddyLots;
    private final PaddyStockBalanceRepository paddyBalances;
    private final ProductStockBalanceRepository productBalances;
    private final PackagingStockBalanceRepository packagingBalances;
    private final DocumentNumberService documentNumbers;
    private final PeriodLockService periodLocks;
    private final StockBalanceLockService stockLocks;
    private final long millId;
    private final ZoneId businessZone;

    public InventoryService(InventoryNativeRepository repository, InventoryMasterRecordRepository masterRecords,
                            InventoryUserRepository users, PaddyLotRepository paddyLots,
                            PaddyStockBalanceRepository paddyBalances, ProductStockBalanceRepository productBalances,
                            PackagingStockBalanceRepository packagingBalances, DocumentNumberService documentNumbers,
                            PeriodLockService periodLocks, StockBalanceLockService stockLocks,
                            @Value("${ricemill.single-mill-id:1}") long millId,
                            @Value("${ricemill.timezone:Asia/Kolkata}") String businessTimezone) {
        this.repository = repository;
        this.masterRecords = masterRecords;
        this.users = users;
        this.paddyLots = paddyLots;
        this.paddyBalances = paddyBalances;
        this.productBalances = productBalances;
        this.packagingBalances = packagingBalances;
        this.documentNumbers = documentNumbers;
        this.periodLocks = periodLocks;
        this.stockLocks = stockLocks;
        this.millId = millId;
        this.businessZone = ZoneId.of(businessTimezone);
    }

    @Transactional(readOnly = true)
    public InventoryLookups lookups() {
        return new InventoryLookups(masterOptions("WAREHOUSE"), masterOptions("PRODUCT"), masterOptions("PACKAGING"),
            paddyBalances.findPaddyStock(millId).stream().map(row -> new PaddyOption(row.lotId(), row.varietyId(),
                row.varietyCode(), row.varietyName(), row.warehouseId(), row.warehouseName(), row.quantityKg())).toList());
    }

    @Transactional(readOnly = true)
    public List<StockRow> balances(String inventoryType, Long warehouseId, String search) {
        String normalizedType = optionalType(inventoryType);
        String pattern = "%" + (search == null ? "" : search.trim().toLowerCase(Locale.ROOT)) + "%";
        List<StockRow> rows = new ArrayList<>();
        if (normalizedType == null || "PADDY".equals(normalizedType)) {
            rows.addAll(paddyBalances.findPaddyStockRows(millId, warehouseId, pattern).stream()
                .map(stock -> stockRow("PADDY", stock.varietyId(), stock.varietyCode(), stock.varietyName(),
                    stock.lotId(), stock.lotNumber(), stock.warehouseId(), stock.warehouseName(),
                    stock.quantityKg(), "kg", stock.unitCostPerKg())).toList());
        }
        if (normalizedType == null || "PRODUCT".equals(normalizedType)) {
            rows.addAll(productBalances.findStockRows(millId, warehouseId, pattern).stream()
                .map(stock -> stockRow("PRODUCT", stock.itemId(), stock.itemCode(), stock.itemName(), null, null,
                    stock.warehouseId(), stock.warehouseName(), stock.quantityKg(), "kg", stock.unitCostPerKg())).toList());
        }
        if (normalizedType == null || "PACKAGING".equals(normalizedType)) {
            rows.addAll(packagingBalances.findStockRows(millId, warehouseId, pattern).stream()
                .map(stock -> stockRow("PACKAGING", stock.itemId(), stock.itemCode(), stock.itemName(), null, null,
                    stock.warehouseId(), stock.warehouseName(), BigDecimal.valueOf(stock.pieces()), "pieces", ZERO)).toList());
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public List<LedgerRow> ledger(String inventoryType, Long itemId, Long lotId, Long warehouseId,
                                  LocalDate fromDate, LocalDate toDate, int limit) {
        String normalizedType = optionalType(inventoryType);
        validateDateRange(fromDate, toDate);
        return repository.query(InventoryNativeSql.Q005, row -> new LedgerRow(row.getString("inventory_type"), row.getLong("item_id"),
            row.getString("item_code"), row.getString("item_name"), nullableLong(row, "lot_id"),
            row.getString("lot_number"), row.getLong("warehouse_id"), row.getString("warehouse_name"),
            row.getString("transaction_type"), row.getBigDecimal("quantity_delta"), row.getString("unit"),
            row.getBigDecimal("unit_cost_per_kg"), row.getString("reference_number"), row.getString("reason"),
            row.getDate("business_date").toLocalDate()),
            millId, millId, millId, normalizedType, normalizedType, itemId, itemId, lotId, lotId,
            warehouseId, warehouseId, fromDate, fromDate, toDate, toDate, limit);
    }

    @Transactional(readOnly = true)
    public List<ReconciliationRow> reconciliation(String inventoryType, Long warehouseId) {
        String normalizedType = optionalType(inventoryType);
        List<ReconciliationRow> rows = new ArrayList<>();
        if (normalizedType == null || "PADDY".equals(normalizedType)) {
            rows.addAll(repository.query(InventoryNativeSql.Q006, row -> reconciliationRow(row, "balance_quantity", "ledger_quantity"),
                millId, millId, millId, warehouseId, warehouseId));
        }
        if (normalizedType == null || "PRODUCT".equals(normalizedType)) {
            rows.addAll(repository.query(InventoryNativeSql.Q007, row -> reconciliationRow(row, "balance_quantity", "ledger_quantity"),
                millId, millId, millId, warehouseId, warehouseId));
        }
        if (normalizedType == null || "PACKAGING".equals(normalizedType)) {
            rows.addAll(repository.query(InventoryNativeSql.Q008, row -> reconciliationRow(row, "balance_quantity", "ledger_quantity"),
                millId, millId, millId, warehouseId, warehouseId));
        }
        return rows.stream().filter(row -> row.difference().signum() != 0).toList();
    }

    @Transactional
    public MovementResult transfer(TransferRequest request) {
        String type = normalizeType(request.inventoryType());
        LocalDate date = request.effectiveDate();
        if (date == null) throw badRequest("An effective date is required.");
        if (request.sourceWarehouseId() == request.destinationWarehouseId()) {
            throw badRequest("Choose different source and destination warehouses.");
        }
        requireReason(request.reason());
        periodLocks.assertWritable(millId, date, null);
        requireWarehouse(request.sourceWarehouseId());
        requireWarehouse(request.destinationWarehouseId());
        long actorId = currentUserId();
        BigDecimal quantityKg = null;
        Long quantityPieces = null;
        BigDecimal unitCost = ZERO;

        if ("PRODUCT".equals(type)) {
            if (request.lotId() != null) throw badRequest("A paddy lot is only valid for paddy transfers.");
            requireActiveMaster(request.itemId(), "PRODUCT");
            quantityKg = positiveKg(request.quantityKg(), request.quantityPieces());
            stockLocks.lockStockMasters(millId, List.of(request.itemId()), List.of());
            Map<ProductBalanceKey, ProductStockBalanceEntity> productBalancesByKey =
                stockLocks.lockProductBalances(millId, List.of(
                    new ProductBalanceKey(millId, request.sourceWarehouseId(), request.itemId()),
                    new ProductBalanceKey(millId, request.destinationWarehouseId(), request.itemId())), true);
            ProductBalanceKey productSourceKey = new ProductBalanceKey(millId, request.sourceWarehouseId(), request.itemId());
            ProductBalanceKey productDestinationKey = new ProductBalanceKey(millId, request.destinationWarehouseId(), request.itemId());
            ProductStockBalanceEntity productSource = productBalancesByKey.get(productSourceKey);
            ProductStockBalanceEntity productDestination = productBalancesByKey.get(productDestinationKey);
            if (productSource.getQuantityKg().compareTo(quantityKg) < 0) throw insufficientStock();
            unitCost = productSource.getAverageCostPerKg();
            String number = nextMovementNumber(date);
            long movementId = insertMovement(number, "TRANSFER", type, request.itemId(), null,
                request.sourceWarehouseId(), request.destinationWarehouseId(), quantityKg, null, null, null,
                unitCost, date, request.reason(), actorId);
            productSource.setQuantityKg(productSource.getQuantityKg().subtract(quantityKg));
            productBalances.save(productSource);
            BigDecimal movedCost = quantityKg.multiply(unitCost);
            BigDecimal destinationQuantity = productDestination.getQuantityKg().add(quantityKg);
            BigDecimal nextAverage = destinationQuantity.signum() == 0 ? ZERO
                : productDestination.getQuantityKg().multiply(productDestination.getAverageCostPerKg()).add(movedCost)
                    .divide(destinationQuantity, 4, RoundingMode.HALF_UP);
            productDestination.setQuantityKg(destinationQuantity);
            productDestination.setAverageCostPerKg(nextAverage);
            productBalances.save(productDestination);
            insertProductTransactions(movementId, request.itemId(), request.sourceWarehouseId(),
                request.destinationWarehouseId(), quantityKg, unitCost, "TRANSFER", date);
            audit(actorId, "INVENTORY_TRANSFER", movementId, type, request.itemId(), request.lotId(),
                request.sourceWarehouseId(), request.destinationWarehouseId(), quantityKg, null, request.reason());
            return result(movementId, number, type, quantityKg, null,
                destinationQuantity);
        }
        if ("PACKAGING".equals(type)) {
            if (request.lotId() != null) throw badRequest("A paddy lot is only valid for paddy transfers.");
            requireActiveMaster(request.itemId(), "PACKAGING");
            quantityPieces = positivePieces(request.quantityPieces(), request.quantityKg());
            stockLocks.lockStockMasters(millId, List.of(), List.of(request.itemId()));
            Map<PackagingBalanceKey, PackagingStockBalanceEntity> packagingBalancesByKey =
                stockLocks.lockPackagingBalances(millId, List.of(
                    new PackagingBalanceKey(millId, request.sourceWarehouseId(), request.itemId()),
                    new PackagingBalanceKey(millId, request.destinationWarehouseId(), request.itemId())), true);
            PackagingBalanceKey packagingSourceKey = new PackagingBalanceKey(millId, request.sourceWarehouseId(), request.itemId());
            PackagingBalanceKey packagingDestinationKey = new PackagingBalanceKey(millId, request.destinationWarehouseId(), request.itemId());
            PackagingStockBalanceEntity packagingSource = packagingBalancesByKey.get(packagingSourceKey);
            PackagingStockBalanceEntity packagingDestination = packagingBalancesByKey.get(packagingDestinationKey);
            long sourcePieces = packagingSource.getPieces();
            long destinationPieces = packagingDestination.getPieces();
            if (sourcePieces < quantityPieces) throw insufficientStock();
            String number = nextMovementNumber(date);
            long movementId = insertMovement(number, "TRANSFER", type, request.itemId(), null,
                request.sourceWarehouseId(), request.destinationWarehouseId(), null, quantityPieces, null, null,
                ZERO, date, request.reason(), actorId);
            packagingSource.setPieces(sourcePieces - quantityPieces);
            packagingDestination.setPieces(destinationPieces + quantityPieces);
            packagingBalances.save(packagingSource);
            packagingBalances.save(packagingDestination);
            insertPackagingTransactions(movementId, request.itemId(), request.sourceWarehouseId(),
                request.destinationWarehouseId(), quantityPieces, "TRANSFER", actorId, date);
            audit(actorId, "INVENTORY_TRANSFER", movementId, type, request.itemId(), null,
                request.sourceWarehouseId(), request.destinationWarehouseId(), null, quantityPieces, request.reason());
            return result(movementId, number, type, null, quantityPieces,
                BigDecimal.valueOf(destinationPieces + quantityPieces));
        }

        PaddyLot lot = lockPaddyLot(request.lotId(), request.itemId(), false);
        quantityKg = positiveKg(request.quantityKg(), request.quantityPieces());
        ensurePaddyBalance(lot, request.sourceWarehouseId());
        ensurePaddyBalance(lot, request.destinationWarehouseId());
        BigDecimal source = paddyBalance(lot, request.sourceWarehouseId(), true);
        BigDecimal destination = paddyBalance(lot, request.destinationWarehouseId(), true);
        if (source.compareTo(quantityKg) < 0) throw insufficientStock();
        String number = nextMovementNumber(date);
        long movementId = insertMovement(number, "TRANSFER", type, lot.varietyId(), lot.id(),
            request.sourceWarehouseId(), request.destinationWarehouseId(), quantityKg, null, null, null,
            lot.unitCostPerKg(), date, request.reason(), actorId);
        requireUpdated(repository.update(InventoryNativeSql.Q013, quantityKg, millId, request.sourceWarehouseId(), lot.id(), quantityKg));
        repository.update(InventoryNativeSql.Q014, quantityKg, millId, request.destinationWarehouseId(), lot.id());
        insertPaddyTransactions(movementId, lot, request.sourceWarehouseId(), request.destinationWarehouseId(),
            quantityKg, "INVENTORY_TRANSFER", actorId, request.reason());
        audit(actorId, "INVENTORY_TRANSFER", movementId, type, lot.varietyId(), lot.id(),
            request.sourceWarehouseId(), request.destinationWarehouseId(), quantityKg, null, request.reason());
        return result(movementId, number, type, quantityKg, null, destination.add(quantityKg));
    }

    @Transactional
    public MovementResult adjust(AdjustmentRequest request) {
        String type = normalizeType(request.inventoryType());
        LocalDate date = request.effectiveDate();
        if (date == null) throw badRequest("An effective date is required.");
        requireReason(request.reason());
        periodLocks.assertWritable(millId, date, null);
        requireWarehouse(request.warehouseId());
        long actorId = currentUserId();

        if ("PRODUCT".equals(type)) {
            if (request.lotId() != null) throw badRequest("A paddy lot is only valid for paddy adjustments.");
            requireActiveMaster(request.itemId(), "PRODUCT");
            if (request.countedQuantityKg() == null || request.countedQuantityKg().signum() < 0
                || request.countedPieces() != null) {
                throw badRequest("Enter a non-negative counted quantity in kilograms.");
            }
            if (request.unitCostPerKg() != null && request.unitCostPerKg().signum() < 0) {
                throw badRequest("Unit cost cannot be negative.");
            }
            stockLocks.lockStockMasters(millId, List.of(request.itemId()), List.of());
            ProductBalanceKey key = new ProductBalanceKey(millId, request.warehouseId(), request.itemId());
            var current = stockLocks.lockProductBalances(millId, List.of(key), true).get(key);
            BigDecimal countedQuantity = normalizeKg(request.countedQuantityKg());
            BigDecimal delta = countedQuantity.subtract(current.getQuantityKg());
            if (delta.signum() == 0) throw noVariance();
            if (delta.signum() < 0 && current.getQuantityKg().compareTo(delta.abs()) < 0) throw insufficientStock();
            BigDecimal unitCost = request.unitCostPerKg() == null
                ? current.getAverageCostPerKg() : normalizeKg(request.unitCostPerKg());
            BigDecimal nextAverage = current.getAverageCostPerKg();
            if (delta.signum() > 0 && current.getQuantityKg().add(delta).signum() > 0) {
                nextAverage = current.getQuantityKg().multiply(current.getAverageCostPerKg()).add(delta.multiply(unitCost))
                    .divide(current.getQuantityKg().add(delta), 4, RoundingMode.HALF_UP);
            }
            String number = nextMovementNumber(date);
            long movementId = insertMovement(number, "ADJUSTMENT", type, request.itemId(), null,
                request.warehouseId(), null, delta, null, countedQuantity, null, unitCost,
                date, request.reason(), actorId);
            current.setQuantityKg(countedQuantity);
            current.setAverageCostPerKg(nextAverage);
            productBalances.save(current);
            insertProductAdjustment(movementId, request.itemId(), request.warehouseId(), delta, unitCost, date);
            audit(actorId, "INVENTORY_ADJUSTMENT", movementId, type, request.itemId(), null,
                request.warehouseId(), null, delta, null, request.reason());
            return result(movementId, number, type, delta, null, countedQuantity);
        }
        if ("PACKAGING".equals(type)) {
            if (request.lotId() != null) throw badRequest("A paddy lot is only valid for paddy adjustments.");
            requireActiveMaster(request.itemId(), "PACKAGING");
            if (request.countedPieces() == null || request.countedPieces() < 0
                || request.countedQuantityKg() != null || request.unitCostPerKg() != null) {
                throw badRequest("Enter a non-negative physical count in pieces.");
            }
            stockLocks.lockStockMasters(millId, List.of(), List.of(request.itemId()));
            PackagingBalanceKey key = new PackagingBalanceKey(millId, request.warehouseId(), request.itemId());
            var current = stockLocks.lockPackagingBalances(millId, List.of(key), true).get(key);
            long currentPieces = current.getPieces();
            long delta = request.countedPieces() - currentPieces;
            if (delta == 0) throw noVariance();
            String number = nextMovementNumber(date);
            long movementId = insertMovement(number, "ADJUSTMENT", type, request.itemId(), null,
                request.warehouseId(), null, null, delta, null, request.countedPieces(), ZERO,
                date, request.reason(), actorId);
            current.setPieces(request.countedPieces());
            packagingBalances.save(current);
            insertPackagingAdjustment(movementId, request.itemId(), request.warehouseId(), delta, actorId, date);
            audit(actorId, "INVENTORY_ADJUSTMENT", movementId, type, request.itemId(), null,
                request.warehouseId(), null, null, delta, request.reason());
            return result(movementId, number, type, null, delta, BigDecimal.valueOf(request.countedPieces()));
        }

        PaddyLot lot = lockPaddyLot(request.lotId(), request.itemId(), true);
        if (request.countedQuantityKg() == null || request.countedQuantityKg().signum() < 0
            || request.countedPieces() != null || request.unitCostPerKg() != null) {
            throw badRequest("Enter a non-negative counted paddy quantity in kilograms.");
        }
        ensurePaddyBalance(lot, request.warehouseId());
        BigDecimal current = paddyBalance(lot, request.warehouseId(), true);
        BigDecimal countedQuantity = normalizeKg(request.countedQuantityKg());
        BigDecimal delta = countedQuantity.subtract(current);
        if (delta.signum() == 0) throw noVariance();
        if (delta.signum() < 0 && current.compareTo(delta.abs()) < 0) throw insufficientStock();
        String number = nextMovementNumber(date);
        long movementId = insertMovement(number, "ADJUSTMENT", type, lot.varietyId(), lot.id(),
            request.warehouseId(), null, delta, null, countedQuantity, null, lot.unitCostPerKg(),
            date, request.reason(), actorId);
        if (delta.signum() > 0) {
            repository.update(InventoryNativeSql.Q017, countedQuantity, millId, request.warehouseId(), lot.id());
        } else {
            requireUpdated(repository.update(InventoryNativeSql.Q018, countedQuantity, millId, request.warehouseId(), lot.id(), delta.abs()));
        }
        requireUpdated(repository.update(InventoryNativeSql.Q019, delta, delta, lot.id(), millId, delta));
        insertPaddyAdjustment(movementId, lot, request.warehouseId(), delta, actorId, request.reason());
        audit(actorId, "INVENTORY_ADJUSTMENT", movementId, type, lot.varietyId(), lot.id(),
            request.warehouseId(), null, delta, null, request.reason());
        return result(movementId, number, type, delta, null, countedQuantity);
    }

    private void insertProductTransactions(long movementId, long productId, long sourceWarehouseId,
                                          long destinationWarehouseId, BigDecimal quantity, BigDecimal unitCost,
                                          String transactionType, LocalDate date) {
        Timestamp occurredAt = timestamp(date);
        repository.update(InventoryNativeSql.Q020, millId, sourceWarehouseId, productId, movementId, transactionType, quantity.negate(), unitCost,
            occurredAt, millId, destinationWarehouseId, productId, movementId, transactionType, quantity,
            unitCost, occurredAt);
    }

    private void insertProductAdjustment(long movementId, long productId, long warehouseId, BigDecimal delta,
                                         BigDecimal unitCost, LocalDate date) {
        repository.update(InventoryNativeSql.Q021, millId, warehouseId, productId, movementId, delta, unitCost, timestamp(date));
    }

    private void insertPackagingTransactions(long movementId, long packagingId, long sourceWarehouseId,
                                             long destinationWarehouseId, long pieces, String type,
                                             long actorId, LocalDate date) {
        Timestamp occurredAt = timestamp(date);
        repository.update(InventoryNativeSql.Q022, millId, sourceWarehouseId, packagingId, type, -pieces, movementId, actorId, occurredAt,
            millId, destinationWarehouseId, packagingId, type, pieces, movementId, actorId, occurredAt);
    }

    private void insertPackagingAdjustment(long movementId, long packagingId, long warehouseId, long delta,
                                          long actorId, LocalDate date) {
        repository.update(InventoryNativeSql.Q023, millId, warehouseId, packagingId, delta, movementId, actorId, timestamp(date));
    }

    private void insertPaddyTransactions(long movementId, PaddyLot lot, long sourceWarehouseId,
                                        long destinationWarehouseId, BigDecimal quantity, String type,
                                        long actorId, String reason) {
        repository.update(InventoryNativeSql.Q024, millId, lot.id(), lot.varietyId(), sourceWarehouseId, type, quantity.negate(), movementId,
            actorId, reason.trim(), millId, lot.id(), lot.varietyId(), destinationWarehouseId, type, quantity,
            movementId, actorId, reason.trim());
    }

    private void insertPaddyAdjustment(long movementId, PaddyLot lot, long warehouseId, BigDecimal delta,
                                       long actorId, String reason) {
        repository.update(InventoryNativeSql.Q025, millId, lot.id(), lot.varietyId(), warehouseId, delta, movementId, actorId, reason.trim());
    }

    private long insertMovement(String number, String movementType, String inventoryType, long itemId, Long lotId,
                                long sourceWarehouseId, Long destinationWarehouseId, BigDecimal quantityKg,
                                Long quantityPieces, BigDecimal countedQuantityKg, Long countedPieces,
                                BigDecimal unitCost, LocalDate date, String reason, long actorId) {
        InventoryMovementEntity movement = repository.save(new InventoryMovementEntity(millId, number, movementType,
            inventoryType, itemId, lotId, sourceWarehouseId, destinationWarehouseId, quantityKg, quantityPieces,
            countedQuantityKg, countedPieces, unitCost, date, reason.trim(), actorId));
        Long id = movement.getId();
        if (id == null) throw new IllegalStateException("Inventory movement ID was not generated.");
        return id;
    }

    private String nextMovementNumber(LocalDate date) {
        return documentNumbers.nextNumber(millId, "IMV", date);
    }

    private BigDecimal paddyBalance(PaddyLot lot, long warehouseId, boolean forUpdate) {
        return repository.queryForObject(InventoryNativeSql.Q032 + (forUpdate ? InventoryNativeSql.FOR_UPDATE : ""), BigDecimal.class, millId, warehouseId, lot.varietyId(), lot.id());
    }

    private void ensurePaddyBalance(PaddyLot lot, long warehouseId) {
        repository.update(InventoryNativeSql.Q033, millId, warehouseId, lot.varietyId(), lot.id());
    }

    private PaddyLot lockPaddyLot(Long lotId, long varietyId, boolean allowDepleted) {
        if (lotId == null || lotId <= 0) throw badRequest("Select a paddy lot.");
        try {
            PaddyLotEntity found = paddyLots.findLockedLotCost(lotId, millId).stream().findFirst()
                .orElseThrow(() -> new EmptyResultDataAccessException(1));
            PaddyLot lot = new PaddyLot(found.getId(), found.getVarietyId(), found.getStatus(), found.getUnitCostPerKg());
            if ((!allowDepleted && !"AVAILABLE".equals(lot.status()))
                || (allowDepleted && "CANCELLED".equals(lot.status())) || lot.varietyId() != varietyId) {
                throw badRequest("Select an available paddy lot for the chosen variety.");
            }
            return lot;
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Paddy lot not found.");
        }
    }

    private void requireWarehouse(long id) {
        requireActiveMaster(id, "WAREHOUSE");
    }

    private void requireActiveMaster(long id, String type) {
        if (!masterRecords.existsByIdAndMillIdAndRecordTypeAndActiveTrueAndDeletedAtIsNull(id, millId, type)) {
            throw badRequest("Select an active " + type.toLowerCase(Locale.ROOT) + ".");
        }
    }

    private List<MasterOption> masterOptions(String type) {
        return masterRecords.findByMillIdAndRecordTypeAndActiveTrueAndDeletedAtIsNullOrderByNameAscIdAsc(millId, type)
            .stream().map(record -> new MasterOption(record.getId(), record.getCode(), record.getName())).toList();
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

    private void audit(long actorId, String action, long movementId, String type, long itemId, Long lotId,
                       long sourceWarehouseId, Long destinationWarehouseId, BigDecimal quantityKg,
                       Long quantityPieces, String reason) {
        repository.update(InventoryNativeSql.Q038, millId, actorId, action, Long.toString(movementId), action.endsWith("TRANSFER") ? "TRANSFER" : "ADJUSTMENT",
            type, itemId, lotId, sourceWarehouseId, destinationWarehouseId, quantityKg, quantityPieces, reason.trim());
    }

    private static StockRow stockRow(String type, long itemId, String code, String name, Long lotId,
                                     String lotNumber, long warehouseId, String warehouseName,
                                     BigDecimal quantity, String unit, BigDecimal unitCost) {
        BigDecimal cost = unitCost == null ? ZERO : unitCost;
        return new StockRow(type, itemId, code, name, lotId, lotNumber, warehouseId, warehouseName,
            quantity, unit, cost, quantity.multiply(cost).setScale(4, RoundingMode.HALF_UP));
    }

    private static ReconciliationRow reconciliationRow(NativeRow row, String balanceColumn, String ledgerColumn) {
        BigDecimal balance = row.getBigDecimal(balanceColumn);
        BigDecimal ledger = row.getBigDecimal(ledgerColumn);
        if (balance == null) balance = ZERO;
        if (ledger == null) ledger = ZERO;
        StockRow stock = stockRow(row.getString("inventory_type"), row.getLong("item_id"), row.getString("item_code"),
            row.getString("item_name"), nullableLong(row, "lot_id"), row.getString("lot_number"),
            row.getLong("warehouse_id"), row.getString("warehouse_name"), balance, row.getString("unit"),
            row.getBigDecimal("unit_cost"));
        return new ReconciliationRow(stock, ledger, ledger.subtract(balance).setScale(4, RoundingMode.HALF_UP));
    }

    private static Long nullableLong(NativeRow row, String column) {
        long value = row.getLong(column);
        return row.wasNull() ? null : value;
    }

    private static String normalizeType(String type) {
        String value = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
        if (!List.of("PADDY", "PRODUCT", "PACKAGING").contains(value)) {
            throw badRequest("Inventory type must be PADDY, PRODUCT, or PACKAGING.");
        }
        return value;
    }

    private static String optionalType(String type) {
        return type == null || type.isBlank() ? null : normalizeType(type);
    }

    private static BigDecimal positiveKg(BigDecimal quantity, Long pieces) {
        if (quantity == null || quantity.signum() <= 0 || pieces != null) {
            throw badRequest("Enter a positive quantity in kilograms.");
        }
        return normalizeKg(quantity);
    }

    private static BigDecimal normalizeKg(BigDecimal quantity) {
        try {
            return quantity.setScale(4, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw badRequest("Quantities and unit costs may have at most four decimal places.");
        }
    }

    private static long positivePieces(Long pieces, BigDecimal quantityKg) {
        if (pieces == null || pieces <= 0 || quantityKg != null) {
            throw badRequest("Enter a positive whole-number quantity in pieces.");
        }
        return pieces;
    }

    private static void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw badRequest("The start date must not be after the end date.");
        }
    }

    private static void requireReason(String reason) {
        if (reason == null || reason.isBlank() || reason.length() > 500) {
            throw badRequest("A reason of at most 500 characters is required.");
        }
    }

    private static void requireUpdated(int rows) {
        if (rows != 1) throw insufficientStock();
    }

    private static ResponseStatusException insufficientStock() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "The requested quantity exceeds available stock.");
    }

    private static ResponseStatusException noVariance() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "The physical count matches the current balance; no adjustment was posted.");
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private Timestamp timestamp(LocalDate date) {
        return Timestamp.from(date.atStartOfDay(businessZone).toInstant());
    }

    private static MovementResult result(long id, String number, String type, BigDecimal quantityKg,
                                        Long quantityPieces, BigDecimal balanceAfter) {
        return new MovementResult(id, number, type, quantityKg, quantityPieces, balanceAfter);
    }

}
