package com.ricemill.procurement.purchase.service;

import com.ricemill.administration.document.service.DocumentNumberService;
import com.ricemill.administration.period.service.PeriodLockService;
import com.ricemill.procurement.purchase.adapter.WeighbridgeAdapter;
import com.ricemill.procurement.purchase.dto.BrokerCommissionRow;
import com.ricemill.procurement.purchase.dto.CancelPurchaseRequest;
import com.ricemill.procurement.purchase.dto.CompletePurchaseRequest;
import com.ricemill.procurement.purchase.dto.CreatePurchaseRequest;
import com.ricemill.procurement.purchase.dto.MasterLookup;
import com.ricemill.procurement.purchase.dto.PaddyLotDto;
import com.ricemill.procurement.purchase.dto.PaddyStockSummary;
import com.ricemill.procurement.purchase.dto.PaddyStockTransaction;
import com.ricemill.procurement.purchase.dto.PurchaseChargeDto;
import com.ricemill.procurement.purchase.dto.PurchaseChargeValueRequest;
import com.ricemill.procurement.purchase.dto.PreviousPurchaseRate;
import com.ricemill.procurement.purchase.dto.PurchaseDetail;
import com.ricemill.procurement.purchase.dto.PurchaseItemDto;
import com.ricemill.procurement.purchase.dto.PurchaseItemRequest;
import com.ricemill.procurement.purchase.dto.PurchaseLookups;
import com.ricemill.procurement.purchase.dto.PurchasePage;
import com.ricemill.procurement.purchase.dto.PurchaseSummary;
import com.ricemill.procurement.purchase.dto.QualityInspection;
import com.ricemill.procurement.purchase.dto.QualityInspectionRequest;
import com.ricemill.procurement.purchase.dto.QualityReportRow;
import com.ricemill.procurement.purchase.dto.QualityRule;
import com.ricemill.procurement.purchase.dto.QualityRuleRequest;
import com.ricemill.procurement.purchase.dto.RejectPurchaseRequest;
import com.ricemill.procurement.purchase.dto.UnloadRequest;
import com.ricemill.procurement.purchase.dto.WeighbridgeRow;
import com.ricemill.procurement.purchase.dto.WeighmentRequest;
import com.ricemill.procurement.purchase.dto.WeighmentSummary;
import com.ricemill.procurement.purchase.dto.WeighmentUpdateRequest;
import com.ricemill.procurement.purchase.entity.BrokerCommissionData;
import com.ricemill.procurement.purchase.entity.CalculatedItem;
import com.ricemill.procurement.purchase.entity.ChargeCalculation;
import com.ricemill.procurement.purchase.entity.ChargeRule;
import com.ricemill.procurement.purchase.entity.CommissionRule;
import com.ricemill.procurement.purchase.entity.PurchaseItem;
import com.ricemill.procurement.purchase.entity.PurchaseRow;
import com.ricemill.procurement.purchase.entity.QualityAdjustment;
import com.ricemill.procurement.purchase.entity.QualityData;
import com.ricemill.procurement.purchase.rules.PurchaseRules;
import com.ricemill.procurement.purchase.repository.PurchaseRepository;
import com.ricemill.procurement.purchase.repository.PurchaseSqlStatements;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PurchaseService {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
    private static final List<String> QUALITY_METRICS = List.of("MOISTURE", "FOREIGN_MATERIAL", "DAMAGED_GRAIN");
    private final PurchaseRepository database;
    private final DocumentNumberService documentNumbers;
    private final PeriodLockService periodLocks;
    private final WeighbridgeAdapter weighbridgeAdapter;
    private final long millId;
    private final BigDecimal tareWarningThresholdKg;

    public PurchaseService(PurchaseRepository database, DocumentNumberService documentNumbers, PeriodLockService periodLocks,
                           WeighbridgeAdapter weighbridgeAdapter,
                           @Value("${ricemill.single-mill-id:1}") long millId,
                           @Value("${ricemill.weighbridge.tare-warning-kg:}") String tareWarningThresholdKg) {
        this.database = database;
        this.documentNumbers = documentNumbers;
        this.periodLocks = periodLocks;
        this.weighbridgeAdapter = weighbridgeAdapter;
        this.millId = millId;
        this.tareWarningThresholdKg = tareWarningThresholdKg == null || tareWarningThresholdKg.isBlank()
            ? null : new BigDecimal(tareWarningThresholdKg);
        if (this.tareWarningThresholdKg != null && this.tareWarningThresholdKg.signum() <= 0) {
            throw new IllegalArgumentException("The tare warning threshold must be positive when configured.");
        }
    }

    @Transactional(readOnly = true)
    public PurchasePage list(int page, int size, String search, String status, Long supplierId,
                             LocalDate fromDate, LocalDate toDate) {
        String normalizedStatus = status == null || status.isBlank() ? null : normalizeStatus(status);
        String term = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String pattern = "%" + term + "%";
        long count = database.countPurchases(millId, pattern, normalizedStatus, supplierId, fromDate, toDate);
        List<PurchaseSummary> rows = database.findPurchaseSummaries(millId, pattern, normalizedStatus,
            supplierId, fromDate, toDate, page * size, size);
        return new PurchasePage(rows, page, size, count, count == 0 ? 0 : (int) Math.ceil((double) count / size));
    }

    @Transactional(readOnly = true)
    public List<WeighbridgeRow> weighbridgeList(String search, String status, Long supplierId,
                                                 LocalDate fromDate, LocalDate toDate, int limit) {
        String normalizedStatus = status == null || status.isBlank() ? null : normalizeStatus(status);
        String pattern = "%" + (search == null ? "" : search.trim().toLowerCase(Locale.ROOT)) + "%";
        return database.findWeighbridgeRows(millId, pattern, normalizedStatus, supplierId,
            fromDate, toDate, limit);
    }

    @Transactional(readOnly = true)
    public PurchaseDetail get(long id) {
        return detail(loadPurchase(id, false).id());
    }

    @Transactional(readOnly = true)
    public PurchaseLookups lookups() {
        return new PurchaseLookups(
            masterLookups("SUPPLIER", null), masterLookups("BROKER", null),
            masterLookups("VARIETY", null), masterLookups("GRADE", null),
            masterLookups("WAREHOUSE", "PADDY"), masterLookups("CHARGE_TYPE", null));
    }

    @Transactional(readOnly = true)
    public PreviousPurchaseRate previousRate(long supplierId, long varietyId, LocalDate purchaseDate) {
        validateMaster(supplierId, "SUPPLIER", "An active supplier is required.");
        validateMaster(varietyId, "VARIETY", "An active paddy variety is required.");
        if (purchaseDate == null) throw badRequest("A purchase date is required.");
        return database.findPreviousRate(millId, supplierId, varietyId, purchaseDate);
    }

    @Transactional
    public PurchaseDetail create(CreatePurchaseRequest request) {
        validatePurchaseRequest(request);
        periodLocks.assertWritable(millId, request.purchaseDate(), null);
        long actorId = currentUserId();
        validateMaster(request.supplierId(), "SUPPLIER", "An active supplier is required.");
        if (request.brokerId() != null) {
            validateMaster(request.brokerId(), "BROKER", "The selected broker is not active.");
            loadBrokerCommissionRule(request.brokerId());
        }
        for (PurchaseItemRequest item : request.items()) {
            validateItem(item);
            validateMaster(item.varietyId(), "VARIETY", "Every purchase line needs an active paddy variety.");
        }
        validateChargeCodes(request.chargeCodes(), request.chargeValues());

        BigDecimal expected = request.items().stream().map(PurchaseItemRequest::expectedQuantityKg)
            .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(4, RoundingMode.HALF_UP);
        String purchaseNumber = documentNumbers.nextNumber(millId, "PUR", request.purchaseDate());
        List<ChargeRule> charges = resolveChargeRules(request);
        long purchaseId = database.createDraft(millId, purchaseNumber, request, expected, actorId, charges);
        audit(purchaseId, "PURCHASE_CREATED", null, "DRAFT", null);
        return detail(purchaseId);
    }

    @Transactional
    public PurchaseDetail updateDraft(long id, CreatePurchaseRequest request) {
        validatePurchaseRequest(request);
        PurchaseRow purchase = loadPurchase(id, true);
        requireStatus(purchase, "DRAFT");
        periodLocks.assertWritable(millId, request.purchaseDate(), null);
        validateMaster(request.supplierId(), "SUPPLIER", "An active supplier is required.");
        if (request.brokerId() != null) {
            validateMaster(request.brokerId(), "BROKER", "The selected broker is not active.");
            loadBrokerCommissionRule(request.brokerId());
        }
        for (PurchaseItemRequest item : request.items()) {
            validateItem(item);
            validateMaster(item.varietyId(), "VARIETY", "Every purchase line needs an active paddy variety.");
        }
        validateChargeCodes(request.chargeCodes(), request.chargeValues());
        BigDecimal expected = request.items().stream().map(PurchaseItemRequest::expectedQuantityKg)
            .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(4, RoundingMode.HALF_UP);
        List<ChargeRule> charges = resolveChargeRules(request);
        database.updateDraft(id, millId, request, expected, charges);
        audit(id, "PURCHASE_DRAFT_UPDATED", "DRAFT", "DRAFT", null);
        return detail(id);
    }

    @Transactional
    public PurchaseDetail arrive(long id) {
        PurchaseRow purchase = loadPurchase(id, true);
        transition(purchase, "DRAFT", "VEHICLE_ARRIVED", "PURCHASE_VEHICLE_ARRIVED", null);
        return detail(id);
    }

    @Transactional
    public PurchaseDetail recordWeighment(long id, WeighmentRequest request) {
        if (request == null) throw badRequest("A weighment reading is required.");
        WeighbridgeAdapter.WeighmentReading reading = weighbridgeAdapter.capture(request.weightKg(), request.weightType());
        PurchaseRow purchase = loadPurchase(id, true);
        int sequence;
        String targetStatus;
        boolean tareWarning = false;
        if ("VEHICLE_ARRIVED".equals(purchase.status())) {
            sequence = 1;
            targetStatus = "FIRST_WEIGHMENT_DONE";
        } else if ("UNLOADED".equals(purchase.status())) {
            sequence = 2;
            targetStatus = "SECOND_WEIGHMENT_DONE";
        } else {
            throw conflict("Weighments can only be recorded after arrival and after unloading.");
        }
        String type = reading.weightType();
        if (sequence == 2) {
            WeighmentSummary first = weighment(id, 1);
            if (type.equals(first.weightType())) {
                throw badRequest("The second weighment must use the opposite loaded/empty type.");
            }
            BigDecimal net = PurchaseRules.netWeight(first.weightKg(), first.weightType(), reading.weightKg(), type);
            BigDecimal tare = "EMPTY".equals(type) ? reading.weightKg() : first.weightKg();
            tareWarning = hasTareWarning(purchase, tare);
            database.update(PurchaseSqlStatements.PURCHASE_016, "LOADED".equals(type) ? reading.weightKg() : first.weightKg(), tare, net, id, millId);
        }
        periodLocks.assertWritable(millId, purchase.purchaseDate(), null);
        String weighmentNumber = documentNumbers.nextNumber(millId, "WGH", purchase.purchaseDate());
        database.update(PurchaseSqlStatements.PURCHASE_017, millId, id, weighmentNumber, sequence, type, reading.weightKg(), tareWarning, Instant.now(), currentUserId(),
            clean(request.remarks()));
        transition(purchase, purchase.status(), targetStatus, "PURCHASE_WEIGHMENT_RECORDED", null);
        return detail(id);
    }

    @Transactional
    public PurchaseDetail modifyWeighment(long purchaseId, long weighmentId, WeighmentUpdateRequest request) {
        if (request == null || blank(request.reason()) || request.reason().trim().length() > 500) {
            throw badRequest("A positive replacement weight and an audit reason are required.");
        }
        BigDecimal normalizedWeight = PurchaseRules.normalizeWeight(request.weightKg());
        PurchaseRow purchase = loadPurchase(purchaseId, true);
        requireStatus(purchase, "SECOND_WEIGHMENT_DONE");
        WeighmentSummary existing = database.query(PurchaseSqlStatements.PURCHASE_018, (rs, row) -> new WeighmentSummary(rs.getLong("id"), rs.getString("weighment_number"),
                rs.getInt("sequence_number"), rs.getString("weight_type"), rs.getBigDecimal("weight_kg"),
                rs.getTimestamp("weighed_at").toInstant(), rs.getLong("operator_user_id"),
                rs.getString("operator_name"), rs.getString("remarks"),
                rs.getBoolean("tare_warning")), weighmentId, purchaseId, millId).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Weighment not found for this purchase."));
        WeighmentSummary other = weighment(purchaseId, existing.sequenceNumber() == 1 ? 2 : 1);
        WeighmentSummary first = existing.sequenceNumber() == 1
            ? withWeight(existing, normalizedWeight) : other;
        WeighmentSummary second = existing.sequenceNumber() == 2
            ? withWeight(existing, normalizedWeight) : other;
        BigDecimal netWeight = PurchaseRules.netWeight(first.weightKg(), first.weightType(),
            second.weightKg(), second.weightType());
        BigDecimal gross = "LOADED".equals(first.weightType()) ? first.weightKg() : second.weightKg();
        BigDecimal tare = "EMPTY".equals(first.weightType()) ? first.weightKg() : second.weightKg();
        boolean tareWarning = hasTareWarning(purchase, tare);
        periodLocks.assertWritable(millId, purchase.purchaseDate(), null);
        int changed = database.update(PurchaseSqlStatements.PURCHASE_019, normalizedWeight, weighmentId, purchaseId, millId);
        if (changed != 1) throw conflict("Weighment changed concurrently; reload and try again.");
        database.update(PurchaseSqlStatements.PURCHASE_020, tareWarning, purchaseId, millId);
        database.update(PurchaseSqlStatements.PURCHASE_021, gross, tare, netWeight, purchaseId, millId);
        database.update(PurchaseSqlStatements.PURCHASE_022, millId, currentUserId(), Long.toString(weighmentId), existing.weightKg(),
            existing.weightType(), purchase.purchaseNumber(), normalizedWeight, existing.weightType(),
            purchase.purchaseNumber(), request.reason().trim());
        return detail(purchaseId);
    }

    @Transactional
    public PurchaseDetail inspectQuality(long id, QualityInspectionRequest request) {
        validateInspection(request);
        PurchaseRow purchase = loadPurchase(id, true);
        requireStatus(purchase, "FIRST_WEIGHMENT_DONE");
        periodLocks.assertWritable(millId, purchase.purchaseDate(), null);
        validateQualityGrade(request.gradeId());
        QualityAdjustment adjustment = matchQualityRules(request);
        if (request.overrideRateDeductionPerKg() != null || request.overrideWeightDeductionPercent() != null) {
            if (blank(request.overrideReason())) {
                throw badRequest("A reason is required when overriding the suggested quality deduction.");
            }
            BigDecimal overrideRate = request.overrideRateDeductionPerKg() == null
                ? adjustment.ratePerKg() : request.overrideRateDeductionPerKg();
            BigDecimal overrideWeight = request.overrideWeightDeductionPercent() == null
                ? adjustment.weightPercent() : request.overrideWeightDeductionPercent();
            if (overrideRate.signum() < 0 || overrideWeight.signum() < 0
                || overrideWeight.compareTo(BigDecimal.valueOf(100)) >= 0) {
                throw badRequest("Overridden quality deductions must be non-negative and weight cut must be below 100 percent.");
            }
            adjustment = new QualityAdjustment(overrideRate, overrideWeight, adjustment.matchedRulesJson());
        }
        boolean hasOverride = request.overrideRateDeductionPerKg() != null
            || request.overrideWeightDeductionPercent() != null;
        database.update(PurchaseSqlStatements.PURCHASE_023, millId, id, request.moisturePercent(), request.foreignMaterialPercent(), request.damagedGrainPercent(),
            request.gradeId(), "PENDING", null, adjustment.ratePerKg(),
            adjustment.weightPercent(), adjustment.matchedRulesJson(), clean(request.remarks()), currentUserId(),
            hasOverride ? request.overrideRateDeductionPerKg() : null,
            hasOverride ? request.overrideWeightDeductionPercent() : null,
            hasOverride ? clean(request.overrideReason()) : null,
            hasOverride ? currentUserId() : null);
        transition(purchase, "FIRST_WEIGHMENT_DONE", "QUALITY_INSPECTED", "PURCHASE_QUALITY_INSPECTED", null);
        return detail(id);
    }

    @Transactional
    public PurchaseDetail accept(long id) {
        PurchaseRow purchase = loadPurchase(id, true);
        requireStatus(purchase, "QUALITY_INSPECTED");
        periodLocks.assertWritable(millId, purchase.purchaseDate(), null);
        int updated = database.update(PurchaseSqlStatements.PURCHASE_024, id, millId);
        if (updated != 1) throw conflict("A pending quality inspection is required before accepting paddy.");
        transition(purchase, "QUALITY_INSPECTED", "ACCEPTED", "PURCHASE_ACCEPTED", null);
        return detail(id);
    }

    @Transactional
    public PurchaseDetail reject(long id, RejectPurchaseRequest request) {
        if (request == null || blank(request.reason())) throw badRequest("A rejection reason is required.");
        PurchaseRow purchase = loadPurchase(id, true);
        requireStatus(purchase, "QUALITY_INSPECTED");
        periodLocks.assertWritable(millId, purchase.purchaseDate(), null);
        int updated = database.update(PurchaseSqlStatements.PURCHASE_025, request.reason().trim(), id, millId);
        if (updated != 1) throw conflict("A pending quality inspection is required before rejecting paddy.");
        database.update(PurchaseSqlStatements.PURCHASE_026,
            request.reason().trim(), id, millId);
        transition(purchase, "QUALITY_INSPECTED", "REJECTED", "PURCHASE_REJECTED", request.reason().trim());
        return detail(id);
    }

    @Transactional
    public PurchaseDetail unload(long id, UnloadRequest request) {
        if (request == null || request.warehouseId() <= 0) throw badRequest("An unloading warehouse is required.");
        PurchaseRow purchase = loadPurchase(id, true);
        requireStatus(purchase, "ACCEPTED");
        validatePaddyWarehouse(request.warehouseId());
        periodLocks.assertWritable(millId, purchase.purchaseDate(), null);
        database.update(PurchaseSqlStatements.PURCHASE_027,
            request.warehouseId(), id, millId);
        audit(id, "PURCHASE_UNLOADED", purchase.status(), "UNLOADED", null);
        return detail(id);
    }

    @Transactional
    public PurchaseDetail complete(long id, CompletePurchaseRequest request) {
        PurchaseRow purchase = loadPurchase(id, true);
        requireStatus(purchase, "SECOND_WEIGHMENT_DONE");
        if (purchase.netWeightKg() == null || purchase.unloadWarehouseId() == null) {
            throw conflict("A completed purchase requires both weighments and an unloading warehouse.");
        }
        periodLocks.assertWritable(millId, purchase.purchaseDate(), null);
        validateMaster(purchase.supplierId(), "SUPPLIER", "The supplier must still be active to complete the purchase.");
        validatePaddyWarehouse(purchase.unloadWarehouseId());
        QualityData quality = qualityData(id);
        List<PurchaseItem> items = purchaseItems(id);
        for (PurchaseItem item : items) validateMaster(item.varietyId(), "VARIETY", "Every paddy variety must still be active.");
        Map<Integer, BigDecimal> weights = validateLineWeights(items, request, purchase.netWeightKg());
        BigDecimal baseAmount = ZERO;
        BigDecimal totalWeightDeduction = ZERO;
        BigDecimal totalQualityRateDeduction = ZERO;
        BigDecimal qualityRatePerKg = quality == null ? ZERO : quality.rateDeductionPerKg();
        BigDecimal qualityWeightPercent = quality == null ? ZERO : quality.weightDeductionPercent();
        List<CalculatedItem> calculations = new ArrayList<>();
        BigDecimal totalBagDeduction = ZERO;
        for (PurchaseItem item : items) {
            BigDecimal received = weights.get(item.lineNumber());
            BigDecimal configuredDeduction = configuredWeightDeduction(item);
            BigDecimal payableWeight = PurchaseRules.payableWeight(received, configuredDeduction, qualityWeightPercent);
            BigDecimal rateDeduction = qualityRatePerKg.min(
                PurchaseRules.ratePerKg(item.rate(), item.rateUnit(), item.bagWeightKg()));
            BigDecimal lineBase = PurchaseRules.itemAmount(payableWeight, item.rate(), item.rateUnit(), item.bagWeightKg());
            BigDecimal lineQualityDeduction = payableWeight.multiply(rateDeduction).setScale(4, RoundingMode.HALF_UP);
            BigDecimal weightDeduction = received.subtract(payableWeight);
            calculations.add(new CalculatedItem(item, received, payableWeight, configuredDeduction, rateDeduction,
                lineBase, lineQualityDeduction));
            baseAmount = baseAmount.add(lineBase);
            totalWeightDeduction = totalWeightDeduction.add(weightDeduction);
            totalQualityRateDeduction = totalQualityRateDeduction.add(lineQualityDeduction);
            totalBagDeduction = totalBagDeduction.add(configuredDeduction);
        }
        BigDecimal chargeTotal = calculateCharges(id, purchase.netWeightKg(), baseAmount);
        BigDecimal payable = baseAmount.add(chargeTotal).subtract(totalQualityRateDeduction)
            .max(BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP);
        BrokerCommissionData commission = purchase.brokerId() == null ? null
            : calculateBrokerCommission(purchase.brokerId(), purchase.netWeightKg(), baseAmount);

        for (CalculatedItem calculation : calculations) {
            PurchaseItem item = calculation.item();
            database.update(PurchaseSqlStatements.PURCHASE_028, calculation.receivedKg(), calculation.payableKg(), calculation.rateDeductionPerKg(),
                calculation.baseAmount(), calculation.qualityDeductionAmount(), item.id(), id);
            createPaddyLot(purchase, item, calculation);
        }
        if (commission != null) {
            database.update(PurchaseSqlStatements.PURCHASE_029, millId, id, purchase.brokerId(), commission.basis(), commission.rate(),
                commission.calculationBase(), commission.amount());
        }
        database.update(PurchaseSqlStatements.PURCHASE_030, totalWeightDeduction, totalQualityRateDeduction, baseAmount, chargeTotal,
            totalQualityRateDeduction, payable, id, millId);
        audit(id, "PURCHASE_COMPLETED", purchase.status(), "COMPLETED",
            "receivedKg=" + purchase.netWeightKg() + ", payable=" + payable);
        return detail(id);
    }

    @Transactional
    public PurchaseDetail cancel(long id, CancelPurchaseRequest request) {
        if (request == null || blank(request.reason())) throw badRequest("A cancellation reason is required.");
        PurchaseRow purchase = loadPurchase(id, true);
        if ("COMPLETED".equals(purchase.status())) {
            throw conflict("A completed purchase cannot be cancelled; use an authorized stock correction workflow.");
        }
        if ("CANCELLED".equals(purchase.status())) throw conflict("The purchase is already cancelled.");
        periodLocks.assertWritable(millId, purchase.purchaseDate(), null);
        database.update(PurchaseSqlStatements.PURCHASE_031, id, millId);
        audit(id, "PURCHASE_CANCELLED", purchase.status(), "CANCELLED", request.reason().trim());
        return detail(id);
    }

    @Transactional(readOnly = true)
    public List<PaddyStockSummary> paddyStock(Long warehouseId, Long varietyId) {
        StringBuilder where = new StringBuilder(PurchaseSqlStatements.PURCHASE_032);
        List<Object> params = new ArrayList<>(List.of(millId));
        if (warehouseId != null) { where.append(PurchaseSqlStatements.PURCHASE_093); params.add(warehouseId); }
        if (varietyId != null) { where.append(PurchaseSqlStatements.PURCHASE_094); params.add(varietyId); }
        return database.query(PurchaseSqlStatements.PURCHASE_033 + where + PurchaseSqlStatements.PURCHASE_034,
            (rs, row) -> new PaddyStockSummary(rs.getLong("warehouse_id"), rs.getString("warehouse_code"),
                rs.getString("warehouse_name"), rs.getLong("variety_id"), rs.getString("variety_code"),
                rs.getString("variety_name"), rs.getLong("lot_id"), rs.getString("lot_number"),
                rs.getBigDecimal("quantity_kg")), params.toArray());
    }

    @Transactional(readOnly = true)
    public List<PaddyStockTransaction> paddyStockTransactions(int limit) {
        return database.query(PurchaseSqlStatements.PURCHASE_035, (rs, row) -> new PaddyStockTransaction(rs.getLong("id"), rs.getString("transaction_type"),
                rs.getBigDecimal("quantity_delta_kg"), rs.getString("source_type"), rs.getLong("source_id"),
                rs.getString("reason"), rs.getTimestamp("occurred_at").toInstant(), rs.getString("lot_number"),
                rs.getString("variety_code"), rs.getString("variety_name"), rs.getString("warehouse_code"),
                rs.getString("warehouse_name")), millId, limit);
    }

    private List<MasterLookup> masterLookups(String type, String subtype) {
        String subtypeClause = "PADDY".equals(subtype)
            ? PurchaseSqlStatements.PURCHASE_036 : "";
        return database.query(PurchaseSqlStatements.PURCHASE_037 + subtypeClause + PurchaseSqlStatements.PURCHASE_038,
            (rs, row) -> new MasterLookup(rs.getLong("id"), rs.getString("code"), rs.getString("name")),
            millId, type);
    }

    @Transactional(readOnly = true)
    public List<QualityRule> qualityRules(boolean includeInactive) {
        return database.findQualityRules(millId, includeInactive);
    }

    @Transactional(readOnly = true)
    public List<QualityReportRow> qualityReport(Long supplierId, String lotNumber, LocalDate fromDate, LocalDate toDate) {
        StringBuilder where = new StringBuilder(PurchaseSqlStatements.PURCHASE_040);
        List<Object> params = new ArrayList<>(List.of(millId));
        if (supplierId != null) {
            where.append(PurchaseSqlStatements.PURCHASE_095);
            params.add(supplierId);
        }
        if (lotNumber != null && !lotNumber.isBlank()) {
            where.append(PurchaseSqlStatements.PURCHASE_096);
            params.add("%" + lotNumber.trim() + "%");
        }
        if (fromDate != null) {
            where.append(PurchaseSqlStatements.PURCHASE_097);
            params.add(fromDate);
        }
        if (toDate != null) {
            where.append(PurchaseSqlStatements.PURCHASE_098);
            params.add(toDate);
        }
        return database.query(PurchaseSqlStatements.PURCHASE_041 + where + PurchaseSqlStatements.PURCHASE_042, (rs, row) -> new QualityReportRow(rs.getLong("id"), rs.getString("purchase_number"),
                rs.getDate("purchase_date").toLocalDate(), rs.getString("supplier_code"), rs.getString("supplier_name"),
                rs.getString("vehicle_number"), rs.getString("decision"), rs.getBigDecimal("moisture_percent"),
                rs.getBigDecimal("foreign_material_percent"), rs.getBigDecimal("damaged_grain_percent"),
                rs.getString("grade_code"), rs.getString("inspector_name"), rs.getBigDecimal("rate_deduction_per_kg"),
                rs.getBigDecimal("weight_deduction_percent"), rs.getString("matched_rules"),
                rs.getString("lot_numbers"), rs.getTimestamp("inspected_at").toInstant()), params.toArray());
    }

    @Transactional(readOnly = true)
    public List<BrokerCommissionRow> brokerCommissions(Long brokerId, LocalDate fromDate, LocalDate toDate) {
        StringBuilder where = new StringBuilder(PurchaseSqlStatements.PURCHASE_043);
        List<Object> params = new ArrayList<>(List.of(millId));
        if (brokerId != null) {
            where.append(PurchaseSqlStatements.PURCHASE_099);
            params.add(brokerId);
        }
        if (fromDate != null) {
            where.append(PurchaseSqlStatements.PURCHASE_100);
            params.add(fromDate);
        }
        if (toDate != null) {
            where.append(PurchaseSqlStatements.PURCHASE_101);
            params.add(toDate);
        }
        return database.query(PurchaseSqlStatements.PURCHASE_044 + where + PurchaseSqlStatements.PURCHASE_045,
            (rs, row) -> new BrokerCommissionRow(rs.getLong("id"), rs.getLong("purchase_id"),
                rs.getString("purchase_number"), rs.getDate("purchase_date").toLocalDate(),
                rs.getString("vehicle_number"), rs.getString("broker_code"), rs.getString("broker_name"),
                rs.getString("supplier_name"), rs.getString("commission_basis"),
                rs.getBigDecimal("commission_rate"), rs.getBigDecimal("calculation_base"),
                rs.getBigDecimal("commission_amount"), rs.getString("status")), params.toArray());
    }

    private BrokerCommissionData calculateBrokerCommission(long brokerId, BigDecimal receivedKg, BigDecimal purchaseValue) {
        CommissionRule rule = loadBrokerCommissionRule(brokerId);
        BigDecimal base = "PERCENTAGE".equals(rule.basis()) ? purchaseValue : receivedKg;
        BigDecimal amount = PurchaseRules.brokerCommission(base, rule.rate(), rule.basis());
        return new BrokerCommissionData(rule.basis(), rule.rate(), base, amount, "PAYABLE");
    }

    private CommissionRule loadBrokerCommissionRule(long brokerId) {
        CommissionRule rule = database.findBrokerCommissionRule(brokerId, millId);
        if (rule == null || rule.rate() == null || rule.rate().signum() < 0
            || !List.of("PER_KG", "PER_QUINTAL", "PERCENTAGE").contains(rule.basis())) {
            throw badRequest("Configure the broker's commission basis and rate before linking them to a purchase.");
        }
        return rule;
    }

    @Transactional
    public QualityRule createQualityRule(QualityRuleRequest request) {
        validateQualityRule(request);
        ensureNoRuleOverlap(request, null);
        try {
            long id = database.createQualityRule(millId, request.code().trim().toUpperCase(Locale.ROOT),
                request.name().trim(), request.metric().toUpperCase(Locale.ROOT), request.minimumValue(),
                request.maximumValue(), request.effectType().toUpperCase(Locale.ROOT), request.effectValue(), currentUserId());
            return qualityRules(true).stream().filter(rule -> rule.id() == id).findFirst().orElseThrow();
        } catch (DataIntegrityViolationException exception) {
            throw conflict("A quality rule with this code already exists.");
        }
    }

    @Transactional
    public void deactivateQualityRule(long id) {
        QualityRule rule = database.findQualityRuleForUpdate(id, millId);
        if (rule == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Quality rule not found.");
        }
        if (!rule.active()) return;
        database.deactivateQualityRule(id, millId);
    }

    private PurchaseDetail detail(long id) {
        PurchaseRow p = loadPurchase(id, false);
        String supplierName = masterName(p.supplierId());
        String supplierCode = masterCode(p.supplierId());
        List<PurchaseItemDto> items = purchaseItems(id).stream()
            .map(item -> new PurchaseItemDto(item.lineNumber(), item.varietyId(), masterCode(item.varietyId()),
                masterName(item.varietyId()), item.expectedQuantityKg(), item.rate(), item.rateUnit(), item.bagWeightKg(),
                item.bagCount(), item.finalWeightKg(), item.payableWeightKg(), item.rateDeduction(),
                item.baseAmount(), item.deductionAmount())).toList();
        List<WeighmentSummary> weighments = database.query(PurchaseSqlStatements.PURCHASE_052, (rs, row) -> new WeighmentSummary(rs.getLong("id"), rs.getString("weighment_number"),
                rs.getInt("sequence_number"), rs.getString("weight_type"), rs.getBigDecimal("weight_kg"),
                rs.getTimestamp("weighed_at").toInstant(), rs.getLong("operator_user_id"),
                rs.getString("operator_name"), rs.getString("remarks"),
                rs.getBoolean("tare_warning")), id);
        QualityInspection inspection = database.query(PurchaseSqlStatements.PURCHASE_053, (rs, row) -> new QualityInspection(rs.getString("decision"), rs.getString("rejection_reason"),
                rs.getBigDecimal("moisture_percent"), rs.getBigDecimal("foreign_material_percent"),
                rs.getBigDecimal("damaged_grain_percent"), (Long) rs.getObject("grade_id"),
                rs.getBigDecimal("rate_deduction_per_kg"), rs.getBigDecimal("weight_deduction_percent"),
                rs.getString("matched_rules"), rs.getString("remarks"), rs.getTimestamp("inspected_at").toInstant(),
                rs.getString("inspector_name")),
            id).stream().findFirst().orElse(null);
        List<PurchaseChargeDto> charges = database.query(PurchaseSqlStatements.PURCHASE_054, (rs, row) -> new PurchaseChargeDto(rs.getString("code"), rs.getString("name"),
                rs.getString("rate_basis"), rs.getString("borne_by"), rs.getBigDecimal("rate"),
                rs.getBigDecimal("amount")), id);
        List<PaddyLotDto> lots = database.query(PurchaseSqlStatements.PURCHASE_055, (rs, row) -> new PaddyLotDto(rs.getLong("id"), rs.getString("lot_number"),
                rs.getLong("purchase_item_id"), rs.getLong("variety_id"), rs.getString("variety_code"),
                rs.getString("variety_name"), rs.getLong("warehouse_id"), rs.getString("warehouse_code"),
                rs.getString("warehouse_name"), rs.getBigDecimal("received_quantity_kg"),
                rs.getBigDecimal("available_quantity_kg"), rs.getBigDecimal("reserved_quantity_kg"),
                rs.getBigDecimal("consumed_quantity_kg"), rs.getString("status")), id);
        BrokerCommissionData commission = database.query(PurchaseSqlStatements.PURCHASE_056, (rs, row) -> new BrokerCommissionData(rs.getString("commission_basis"),
                rs.getBigDecimal("commission_rate"), rs.getBigDecimal("calculation_base"),
                rs.getBigDecimal("commission_amount"), rs.getString("status")), id, millId)
            .stream().findFirst().orElse(null);
        return new PurchaseDetail(p.id(), p.purchaseNumber(), p.purchaseDate(), p.supplierId(), supplierCode,
            supplierName, extractMasterText(p.supplierId(), "supplierType"),
            p.brokerId(), p.brokerId() == null ? null : masterCode(p.brokerId()),
            p.brokerId() == null ? null : masterName(p.brokerId()), p.vehicleNumber(), p.driverName(), p.driverMobile(),
            p.expectedQuantityKg(), p.status(), p.remarks(), p.rejectionReason(), p.unloadWarehouseId(),
            p.unloadWarehouseId() == null ? null : masterCode(p.unloadWarehouseId()),
            p.unloadWarehouseId() == null ? null : masterName(p.unloadWarehouseId()),
            p.grossWeightKg(), p.tareWeightKg(), p.netWeightKg(), p.weightDeductionKg(),
            p.qualityRateDeduction(), p.baseAmount(), p.chargeAmount(), p.deductionAmount(), p.payableAmount(),
            commission == null ? null : commission.basis(), commission == null ? null : commission.rate(),
            commission == null ? null : commission.calculationBase(), commission == null ? null : commission.amount(),
            commission == null ? null : commission.status(), items, weighments, inspection, charges, lots);
    }

    private PurchaseRow loadPurchase(long id, boolean forUpdate) {
        var purchase = (forUpdate
            ? database.findByIdAndMillIdForUpdate(id, millId)
            : database.findByIdAndMillId(id, millId))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase not found."));
        return new PurchaseRow(purchase.getId(), purchase.getPurchaseNumber(), purchase.getPurchaseDate(),
            purchase.getSupplierId(), purchase.getBrokerId(), purchase.getVehicleNumber(), purchase.getDriverName(),
            purchase.getDriverMobile(), purchase.getExpectedQuantityKg(), purchase.getStatus(), purchase.getRemarks(),
            purchase.getRejectionReason(), purchase.getUnloadWarehouseId(), purchase.getGrossWeightKg(),
            purchase.getTareWeightKg(), purchase.getNetWeightKg(), purchase.getWeightDeductionKg(),
            purchase.getQualityRateDeduction(), purchase.getBaseAmount(), purchase.getChargeAmount(),
            purchase.getDeductionAmount(), purchase.getPayableAmount());
    }

    private List<PurchaseItem> purchaseItems(long purchaseId) {
        return database.findPurchaseItems(purchaseId);
    }

    private void createPaddyLot(PurchaseRow purchase, PurchaseItem item, CalculatedItem calculation) {
        long warehouseId = purchase.unloadWarehouseId();
        BigDecimal received = calculation.receivedKg();
        validateWarehouseCapacity(warehouseId, received);
        String lotNumber = documentNumbers.nextNumber(millId, "LOT", purchase.purchaseDate());
        QualityData quality = qualityData(purchase.id());
        Long gradeId = quality == null ? null : quality.gradeId();
        database.update(PurchaseSqlStatements.PURCHASE_060, millId, lotNumber, purchase.id(), item.id(), purchase.supplierId(), item.varietyId(),
            warehouseId, received, received, gradeId, quality == null ? null : quality.moisturePercent());
        long lotId = lastInsertId();
        database.update(PurchaseSqlStatements.PURCHASE_061, millId, lotId, item.varietyId(), warehouseId, received, purchase.id(), currentUserId(),
            "Purchase " + purchase.purchaseNumber());
        database.update(PurchaseSqlStatements.PURCHASE_062, millId, warehouseId, item.varietyId(), lotId, received);
    }

    private BigDecimal configuredWeightDeduction(PurchaseItem item) {
        List<Map<String, Object>> rules = database.queryForList(PurchaseSqlStatements.PURCHASE_063, millId);
        BigDecimal deduction = ZERO;
        for (Map<String, Object> rule : rules) {
            String type = ObjectsText.value(rule.get("deduction_type"));
            String basis = ObjectsText.value(rule.get("basis"));
            BigDecimal value = (BigDecimal) rule.get("rule_value");
            String unit = ObjectsText.value(rule.get("unit"));
            if (value == null || value.signum() < 0) {
                throw badRequest("An active bag/gunny deduction rule must have a non-negative configured value.");
            }
            if ("PER_BAG".equals(basis)
                && ("KG".equalsIgnoreCase(unit) || "KG_PER_BAG".equalsIgnoreCase(unit))) {
                if (item.bagCount() == null || item.bagCount() <= 0) {
                    throw badRequest("Enter the bag count for every purchase line when a per-bag deduction rule is active.");
                }
                deduction = deduction.add(value.multiply(BigDecimal.valueOf(item.bagCount())));
            } else if ("FIXED".equals(basis) && ("KG".equalsIgnoreCase(unit) || "KG_PER_PURCHASE".equalsIgnoreCase(unit))) {
                deduction = deduction.add(value);
            } else {
                throw badRequest("Bag/gunny deduction rules must use PER_BAG with KG_PER_BAG or FIXED with KG_PER_PURCHASE.");
            }
        }
        return deduction.setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateCharges(long purchaseId, BigDecimal weightKg, BigDecimal baseAmount) {
        List<ChargeCalculation> charges = database.query(PurchaseSqlStatements.PURCHASE_064, (rs, row) -> new ChargeCalculation(rs.getLong("id"), rs.getString("rate_basis"),
                rs.getString("borne_by"), rs.getBigDecimal("rate")), purchaseId);
        BigDecimal total = ZERO;
        for (ChargeCalculation charge : charges) {
            BigDecimal amount = PurchaseRules.purchaseChargeAmount(
                weightKg, baseAmount, charge.rate(), charge.rateBasis());
            database.update(PurchaseSqlStatements.PURCHASE_065, amount, charge.id());
            if ("MILL".equals(charge.borneBy())) total = total.add(amount);
            else if ("SUPPLIER".equals(charge.borneBy())) total = total.subtract(amount);
        }
        return total.setScale(4, RoundingMode.HALF_UP);
    }

    private Map<Integer, BigDecimal> validateLineWeights(List<PurchaseItem> items, CompletePurchaseRequest request,
                                                          BigDecimal netWeight) {
        if (request == null || request.lineWeightsKg() == null || request.lineWeightsKg().size() != items.size()) {
            throw badRequest("Provide the final received weight for every purchase line.");
        }
        Map<Integer, BigDecimal> result = new HashMap<>();
        BigDecimal total = ZERO;
        for (PurchaseItem item : items) {
            BigDecimal weight = request.lineWeightsKg().get(item.lineNumber());
            if (weight == null || weight.signum() <= 0) {
                throw badRequest("Every purchase line must have a positive final received weight.");
            }
            result.put(item.lineNumber(), weight.setScale(4, RoundingMode.HALF_UP));
            total = total.add(weight);
        }
        if (total.setScale(4, RoundingMode.HALF_UP).compareTo(netWeight.setScale(4, RoundingMode.HALF_UP)) != 0) {
            throw badRequest("The sum of line weights must equal the weighbridge net weight.");
        }
        return result;
    }

    private QualityAdjustment matchQualityRules(QualityInspectionRequest request) {
        Map<String, BigDecimal> metrics = Map.of(
            "MOISTURE", request.moisturePercent(),
            "FOREIGN_MATERIAL", request.foreignMaterialPercent(),
            "DAMAGED_GRAIN", request.damagedGrainPercent()
        );
        BigDecimal rate = ZERO;
        BigDecimal weightPercent = ZERO;
        List<String> matches = new ArrayList<>();
        for (String metric : QUALITY_METRICS) {
            BigDecimal value = metrics.get(metric);
            List<QualityRule> rules = database.findMatchingQualityRule(millId, metric, value);
            if (rules.isEmpty()) continue;
            QualityRule rule = rules.get(0);
            matches.add("{\"code\":\"" + escapeJson(rule.code()) + "\",\"metric\":\"" + metric
                + "\",\"effectType\":\"" + rule.effectType() + "\",\"effectValue\":" + rule.effectValue() + "}");
            if ("RATE_PER_KG".equals(rule.effectType())) rate = rate.add(rule.effectValue());
            else if ("WEIGHT_PERCENT".equals(rule.effectType())) weightPercent = weightPercent.add(rule.effectValue());
        }
        if (weightPercent.compareTo(BigDecimal.valueOf(100)) >= 0) {
            throw badRequest("Matched quality rules deduct 100% or more of the weight; adjust the configured rules.");
        }
        return new QualityAdjustment(rate.setScale(4, RoundingMode.HALF_UP),
            weightPercent.setScale(4, RoundingMode.HALF_UP), "[" + String.join(",", matches) + "]");
    }

    private void validateWarehouseCapacity(long warehouseId, BigDecimal additionalKg) {
        String details = database.queryForObject(PurchaseSqlStatements.PURCHASE_067, String.class, warehouseId, millId);
        BigDecimal capacity = extractDecimal(details, "capacityKg");
        if (capacity == null || capacity.signum() <= 0) return;
        BigDecimal existing = database.queryForObject(PurchaseSqlStatements.PURCHASE_068, BigDecimal.class, millId, warehouseId);
        if (existing.add(additionalKg).compareTo(capacity) > 0) {
            throw conflict("Receiving this purchase would exceed the configured warehouse capacity.");
        }
    }

    private void validatePurchaseRequest(CreatePurchaseRequest request) {
        if (request == null || request.purchaseDate() == null || request.supplierId() <= 0
            || blank(request.vehicleNumber()) || request.items() == null || request.items().isEmpty()
            || request.items().size() > 50) {
            throw badRequest("Purchase date, supplier, vehicle number, and one to fifty purchase lines are required.");
        }
    }

    private void validateItem(PurchaseItemRequest item) {
        if (item == null || item.varietyId() <= 0 || item.expectedQuantityKg() == null
            || item.expectedQuantityKg().signum() <= 0 || item.rate() == null || item.rate().signum() < 0) {
            throw badRequest("Purchase line variety, expected quantity, and non-negative rate are required.");
        }
        if (!item.rateConfirmed()) {
            throw badRequest("Confirm the purchase rate on every paddy line.");
        }
        String unit = normalizeRateUnit(item.rateUnit());
        if ("PER_BAG".equals(unit) && (item.bagWeightKg() == null || item.bagWeightKg().signum() <= 0)) {
            throw badRequest("A positive configured bag weight is required for a per-bag rate.");
        }
        if (item.bagCount() != null && item.bagCount() < 0) throw badRequest("Bag count cannot be negative.");
    }

    private void validateInspection(QualityInspectionRequest request) {
        if (request == null || request.moisturePercent() == null || request.foreignMaterialPercent() == null
            || request.damagedGrainPercent() == null) {
            throw badRequest("All quality measurements are required.");
        }
        for (BigDecimal value : List.of(request.moisturePercent(), request.foreignMaterialPercent(), request.damagedGrainPercent())) {
            if (value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
                throw badRequest("Quality percentages must be between 0 and 100.");
            }
        }
    }

    private void validateQualityRule(QualityRuleRequest request) {
        if (request == null || blank(request.code()) || blank(request.name()) || blank(request.metric())
            || request.minimumValue() == null || request.maximumValue() == null || request.effectValue() == null
            || request.minimumValue().signum() < 0 || request.maximumValue().compareTo(request.minimumValue()) <= 0
            || request.maximumValue().compareTo(BigDecimal.valueOf(100)) > 0
            || request.effectValue().signum() < 0) {
            throw badRequest("A quality rule needs a code, name, metric range, effect type, and non-negative value.");
        }
        if (!request.code().trim().matches("[A-Za-z0-9][A-Za-z0-9._/-]{0,31}")
            || request.name().trim().length() > 120) {
            throw badRequest("Quality rule code or name exceeds the allowed format or length.");
        }
        if (!QUALITY_METRICS.contains(request.metric().toUpperCase(Locale.ROOT))) {
            throw badRequest("Quality metric must be MOISTURE, FOREIGN_MATERIAL, or DAMAGED_GRAIN.");
        }
        if (!List.of("RATE_PER_KG", "WEIGHT_PERCENT").contains(request.effectType().toUpperCase(Locale.ROOT))) {
            throw badRequest("Quality effect type must be RATE_PER_KG or WEIGHT_PERCENT.");
        }
        if ("WEIGHT_PERCENT".equalsIgnoreCase(request.effectType())
            && request.effectValue().compareTo(BigDecimal.valueOf(100)) >= 0) {
            throw badRequest("A weight deduction rule must be less than 100 percent.");
        }
    }

    private void ensureNoRuleOverlap(QualityRuleRequest request, Long ignoredId) {
        if (database.countOverlappingQualityRules(millId, request.metric().toUpperCase(Locale.ROOT),
            request.minimumValue(), request.maximumValue()) > 0) {
            throw conflict("Quality deduction ranges for the same metric cannot overlap.");
        }
    }

    private QualityData qualityData(long purchaseId) {
        return database.query(PurchaseSqlStatements.PURCHASE_071, (rs, row) -> new QualityData((Long) rs.getObject("grade_id"), rs.getBigDecimal("moisture_percent"),
                rs.getBigDecimal("rate_deduction_per_kg"), rs.getBigDecimal("weight_deduction_percent")), purchaseId)
            .stream().findFirst().orElse(null);
    }

    private void validateMaster(long id, String type, String message) {
        Integer found = database.queryForObject(PurchaseSqlStatements.PURCHASE_072, Integer.class, id, millId, type);
        if (found == null || found != 1) throw badRequest(message);
    }

    private void validateQualityGrade(Long id) {
        if (id != null) validateMaster(id, "GRADE", "The selected quality grade is not active.");
    }

    private void validatePaddyWarehouse(long id) {
        validateMaster(id, "WAREHOUSE", "An active paddy warehouse is required.");
        String details = database.queryForObject(PurchaseSqlStatements.PURCHASE_073, String.class, id);
        String warehouseType = extractText(details, "warehouseType");
        if (!List.of("PADDY_GODOWN", "PADDY_YARD").contains(warehouseType)) {
            throw badRequest("Paddy must be unloaded into a paddy godown or paddy yard.");
        }
    }

    private void validateChargeCodes(List<String> codes, List<PurchaseChargeValueRequest> values) {
        if (codes == null) return;
        if (codes.size() > 30) throw badRequest("Purchase charge selection is invalid.");
        if (codes.stream().anyMatch(PurchaseService::blank)
            || codes.stream().map(code -> code.trim().toUpperCase(Locale.ROOT)).distinct().count() != codes.size()) {
            throw badRequest("Purchase charge codes must be non-empty and unique.");
        }
        Map<String, PurchaseChargeValueRequest> valueByCode = values == null ? Map.of()
            : values.stream().collect(java.util.stream.Collectors.toMap(
                value -> value.code().trim().toUpperCase(Locale.ROOT),
                value -> value));
        for (String code : codes) {
            String normalized = code.trim().toUpperCase(Locale.ROOT);
            ChargeRule rule = loadChargeRule(normalized);
            PurchaseChargeValueRequest value = valueByCode.get(normalized);
            if (value == null || !value.confirmed() || value.rate() == null || value.rate().signum() < 0) {
                throw badRequest("Enter and confirm a non-negative value for every selected purchase charge.");
            }
        }
    }

    private List<ChargeRule> resolveChargeRules(CreatePurchaseRequest request) {
        Map<String, PurchaseChargeValueRequest> valueByCode = request.chargeValues() == null ? Map.of()
            : request.chargeValues().stream().collect(java.util.stream.Collectors.toMap(
                value -> value.code().trim().toUpperCase(Locale.ROOT), value -> value));
        return chargeCodes(request.chargeCodes()).stream().map(code -> {
            ChargeRule rule = loadChargeRule(code);
            PurchaseChargeValueRequest value = valueByCode.get(code.trim().toUpperCase(Locale.ROOT));
            return new ChargeRule(rule.id(), rule.code(), rule.name(), rule.rateBasis(),
                value == null ? rule.rate() : value.rate(), rule.borneBy());
        }).toList();
    }

    private List<String> chargeCodes(List<String> codes) {
        return codes == null ? List.of() : codes;
    }

    private ChargeRule loadChargeRule(String code) {
        ChargeRule rule = database.findChargeRule(millId, code.trim().toUpperCase(Locale.ROOT));
        if (rule == null) {
            throw badRequest("Selected purchase charge code is not an active charge type.");
        }
        if (rule.rate() == null || rule.rate().signum() < 0
            || !List.of("FIXED", "PER_KG", "PER_QUINTAL", "PERCENTAGE").contains(rule.rateBasis())
            || !List.of("MILL", "SUPPLIER").contains(rule.borneBy())) {
            throw badRequest("Selected purchase charge is missing a valid rate or purchase charge configuration.");
        }
        return rule;
    }

    private void transition(PurchaseRow purchase, String expected, String next, String action, String reason) {
        requireStatus(purchase, expected);
        periodLocks.assertWritable(millId, purchase.purchaseDate(), null);
        int changed = database.update(PurchaseSqlStatements.PURCHASE_075,
            next, purchase.id(), millId, expected);
        if (changed != 1) throw conflict("Purchase status changed concurrently; reload and try again.");
        audit(purchase.id(), action, expected, next, reason);
    }

    private void requireStatus(PurchaseRow purchase, String expected) {
        if (!expected.equals(purchase.status())) {
            throw conflict("This action requires purchase status " + expected + "; current status is " + purchase.status() + ".");
        }
    }

    private void audit(long purchaseId, String action, String oldStatus, String newStatus, String reason) {
        database.update(PurchaseSqlStatements.PURCHASE_076, millId, currentUserId(), action, Long.toString(purchaseId), oldStatus, newStatus, clean(reason));
    }

    private long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) throw new AccessDeniedException("An authenticated user is required.");
        try {
            return database.queryForObject(PurchaseSqlStatements.PURCHASE_077, Long.class, authentication.getName());
        } catch (EmptyResultDataAccessException exception) {
            throw new AccessDeniedException("An active user is required.");
        }
    }

    private WeighmentSummary weighment(long purchaseId, int sequence) {
        return database.query(PurchaseSqlStatements.PURCHASE_078, (rs, row) -> new WeighmentSummary(rs.getLong("id"), rs.getString("weighment_number"),
            rs.getInt("sequence_number"), rs.getString("weight_type"), rs.getBigDecimal("weight_kg"),
            rs.getTimestamp("weighed_at").toInstant(), rs.getLong("operator_user_id"),
            rs.getString("operator_name"), rs.getString("remarks"),
            rs.getBoolean("tare_warning")),
            purchaseId, sequence).stream().findFirst().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "The required weighment was not found."));
    }

    private WeighmentSummary withWeight(WeighmentSummary weighment, BigDecimal weight) {
        return new WeighmentSummary(weighment.id(), weighment.weighmentNumber(), weighment.sequenceNumber(),
            weighment.weightType(), weight, weighment.weighedAt(), weighment.operatorUserId(),
            weighment.operatorName(), weighment.remarks(), weighment.tareWarning());
    }

    private boolean hasTareWarning(PurchaseRow purchase, BigDecimal currentTareKg) {
        if (tareWarningThresholdKg == null) return false;
        List<BigDecimal> previousTares = database.query(PurchaseSqlStatements.PURCHASE_079, (rs, row) -> rs.getBigDecimal("tare_weight_kg"), millId, purchase.vehicleNumber(), purchase.id());
        return !previousTares.isEmpty()
            && currentTareKg.subtract(previousTares.get(0)).abs().compareTo(tareWarningThresholdKg) > 0;
    }

    private String masterName(long id) {
        return database.queryForObject(PurchaseSqlStatements.PURCHASE_080, String.class, id, millId);
    }

    private String extractMasterText(long id, String key) {
        return database.queryForObject(PurchaseSqlStatements.PURCHASE_081 + key + PurchaseSqlStatements.PURCHASE_082,
            String.class, id, millId);
    }

    private String masterCode(long id) {
        return database.queryForObject(PurchaseSqlStatements.PURCHASE_083, String.class, id, millId);
    }

    private long lastInsertId() {
        Long id = database.queryForObject(PurchaseSqlStatements.PURCHASE_084, Long.class);
        if (id == null) throw new IllegalStateException("The database did not return the inserted record ID.");
        return id;
    }

    private static BigDecimal extractDecimal(String json, String key) {
        String value = extractText(json, key);
        if (value == null || value.isBlank() || "null".equalsIgnoreCase(value)) return null;
        try { return new BigDecimal(value); } catch (NumberFormatException exception) { return null; }
    }

    private static String extractText(String json, String key) {
        String marker = "\"" + key + "\":";
        int start = json.indexOf(marker);
        if (start < 0) return null;
        start += marker.length();
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        if (start >= json.length()) return null;
        if (json.charAt(start) == '"') {
            int end = json.indexOf('"', start + 1);
            return end < 0 ? null : json.substring(start + 1, end);
        }
        int end = start;
        while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}') end++;
        return json.substring(start, end).trim();
    }

    private static String normalizeVehicle(String vehicleNumber) {
        String normalized = vehicleNumber.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "");
        if (!normalized.matches("[A-Z]{2}\\d{1,2}[A-Z]{1,3}\\d{1,4}")) {
            throw badRequest("Enter a valid vehicle registration number.");
        }
        return normalized;
    }

    private static String normalizeRateUnit(String value) {
        if (value == null) throw badRequest("A purchase rate unit is required.");
        String unit = value.trim().toUpperCase(Locale.ROOT);
        if (!List.of("PER_KG", "PER_QUINTAL", "PER_BAG").contains(unit)) throw badRequest("Rate unit must be PER_KG, PER_QUINTAL, or PER_BAG.");
        return unit;
    }

    private static String normalizeStatus(String value) {
        String status = value.trim().toUpperCase(Locale.ROOT);
        if (!List.of("DRAFT", "VEHICLE_ARRIVED", "FIRST_WEIGHMENT_DONE", "QUALITY_INSPECTED",
            "ACCEPTED", "REJECTED", "UNLOADED", "SECOND_WEIGHMENT_DONE", "COMPLETED", "CANCELLED").contains(status)) {
            throw badRequest("Unknown purchase status filter.");
        }
        return status;
    }

    private static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static boolean blank(String value) { return value == null || value.isBlank(); }
    private static Instant instantOrNull(java.sql.Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
    private static String escapeJson(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT, message); }



    private static final class ObjectsText {
        private static String value(Object object) { return object == null ? null : object.toString(); }
    }
}
