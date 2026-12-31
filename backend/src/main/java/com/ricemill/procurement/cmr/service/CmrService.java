package com.ricemill.procurement.cmr.service;

import com.ricemill.procurement.cmr.dto.AgreementRequest;
import com.ricemill.procurement.cmr.dto.AgreementView;
import com.ricemill.procurement.cmr.dto.ChargeReceipt;
import com.ricemill.procurement.cmr.dto.ChargeReceiptRequest;
import com.ricemill.procurement.cmr.dto.ChargeView;
import com.ricemill.procurement.cmr.dto.DeliveryLineRequest;
import com.ricemill.procurement.cmr.dto.DeliveryRequest;
import com.ricemill.procurement.cmr.dto.DeliveryView;
import com.ricemill.procurement.cmr.dto.Entitlement;
import com.ricemill.procurement.cmr.dto.EntitlementRequest;
import com.ricemill.procurement.cmr.dto.FeatureStatus;
import com.ricemill.procurement.cmr.dto.Lookups;
import com.ricemill.procurement.cmr.dto.MasterOption;
import com.ricemill.procurement.cmr.dto.PaddyLot;
import com.ricemill.procurement.cmr.dto.PaddyReceiptRequest;
import com.ricemill.procurement.cmr.dto.ProductStock;
import com.ricemill.procurement.cmr.dto.StockMovement;
import com.ricemill.procurement.cmr.entity.AgreementRow;
import com.ricemill.procurement.cmr.entity.OutstandingCharge;
import com.ricemill.procurement.cmr.repository.CmrPaddyLotRepository;
import com.ricemill.administration.document.service.DocumentNumberService;
import com.ricemill.administration.period.service.PeriodLockService;
import com.ricemill.operations.production.dto.BatchDetail;
import com.ricemill.operations.production.service.ProductionService;
import com.ricemill.operations.inventory.service.StockBalanceLockService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CmrService {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
    private static final Set<String> OUTPUT_CATEGORIES =
        Set.of("RICE", "HUSK", "BRAN", "BROKEN_RICE", "OTHER");
    private static final Set<String> PAYMENT_MODES =
        Set.of("CASH", "BANK_TRANSFER", "UPI", "CHEQUE", "OTHER");

    private final CmrPaddyLotRepository paddyLots;
    private final ProductionService production;
    private final DocumentNumberService documentNumbers;
    private final PeriodLockService periodLocks;
    private final StockBalanceLockService stockLocks;
    private final long millId;
    private final boolean enabled;

    public CmrService(
        CmrPaddyLotRepository paddyLots,
        ProductionService production,
        DocumentNumberService documentNumbers,
        PeriodLockService periodLocks,
        StockBalanceLockService stockLocks,
        @Value("${ricemill.single-mill-id:1}") long millId,
        @Value("${ricemill.cmr.enabled:false}") boolean enabled
    ) {
        this.paddyLots = paddyLots;
        this.production = production;
        this.documentNumbers = documentNumbers;
        this.periodLocks = periodLocks;
        this.stockLocks = stockLocks;
        this.millId = millId;
        this.enabled = enabled;
    }

    @Transactional(readOnly = true)
    public FeatureStatus status() {
        return new FeatureStatus(enabled);
    }

    @Transactional(readOnly = true)
    public Lookups lookups() {
        requireEnabled();
        return new Lookups(masterOptions("VARIETY"), masterOptions("WAREHOUSE"),
            masterOptions("PRODUCT"), masterOptions("MACHINE"));
    }

    @Transactional(readOnly = true)
    public List<AgreementView> agreements() {
        requireEnabled();
        List<AgreementRow> result = paddyLots.findAgreementRows(millId);
        return result.stream().map(agreement -> new AgreementView(agreement.id(), agreement.agreementNumber(),
            agreement.ownerName(), agreement.ownerCode(), agreement.ownerContact(), agreement.targetOtrPercent(),
            agreement.millingChargePerQuintal(), agreement.active(), agreement.paddyAvailableKg(),
            agreement.productAvailableKg(), agreement.chargesOutstanding(), entitlements(agreement.id()))).toList();
    }

    @Transactional
    public AgreementView createAgreement(AgreementRequest request) {
        requireEnabled();
        validateAgreement(request);
        long actorId = currentUserId();
        long id = paddyLots.createAgreement(millId, request, actorId);
        paddyLots.createEntitlements(id, request.entitlements());
        audit(actorId, "CMR_AGREEMENT_CREATED", "cmr_agreement", id, null,
            "agreementNumber", request.agreementNumber().trim(), "ownerCode", request.ownerCode().trim());
        return agreements().stream().filter(agreement -> agreement.id() == id).findFirst().orElseThrow();
    }

    @Transactional
    public PaddyLot receivePaddy(PaddyReceiptRequest request) {
        requireEnabled();
        if (request.receivedDate() == null || request.quantityKg() == null || request.quantityKg().signum() <= 0
            || request.lotNumber() == null || request.lotNumber().isBlank() || request.lotNumber().length() > 40) {
            throw badRequest("Enter a lot number, receipt date, and positive received quantity.");
        }
        periodLocks.assertWritable(millId, request.receivedDate(), null);
        requireActiveAgreement(request.agreementId());
        requireActiveMaster(request.varietyId(), "VARIETY");
        requireActiveMaster(request.warehouseId(), "WAREHOUSE");
        long actorId = currentUserId();
        Instant receivedAt = request.receivedDate().atStartOfDay(BUSINESS_ZONE).toInstant();
        long id = paddyLots.receivePaddy(millId, request.agreementId(), request.lotNumber(),
            request.varietyId(), request.warehouseId(), request.quantityKg(), actorId,
            clean(request.remarks()), receivedAt);
        audit(actorId, "CMR_PADDY_RECEIVED", "cmr_paddy_lot", id, request.remarks(),
            "quantityKg", request.quantityKg(), "agreementId", request.agreementId());
        return paddyLot(id);
    }

    @Transactional(readOnly = true)
    public List<PaddyLot> paddyStock(Long agreementId) {
        requireEnabled();
        return paddyLots.findStock(millId, agreementId).stream()
            .map(row -> new PaddyLot(row.getId(), row.getAgreementId(), row.getAgreementNumber(),
                row.getOwnerName(), row.getLotNumber(), row.getVarietyId(), row.getVarietyName(),
                row.getWarehouseId(), row.getWarehouseName(), row.getReceivedQuantityKg(),
                row.getAvailableQuantityKg(), row.getConsumedQuantityKg(), row.getStatus()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<StockMovement> paddyLedger(Long agreementId, Long lotId) {
        requireEnabled();
        return paddyLots.findPaddyLedger(millId, agreementId, lotId);
    }

    @Transactional
    public BatchDetail createBatch(com.ricemill.operations.production.dto.CmrBatchRequest request) {
        requireEnabled();
        if (request.productionDate() == null || request.paddyInputKg() == null
            || request.paddyInputKg().signum() <= 0 || request.operatorName() == null
            || request.operatorName().isBlank()) {
            throw badRequest("Enter a production date, positive paddy input, and operator name.");
        }
        return production.createCmrBatch(request);
    }

    @Transactional(readOnly = true)
    public List<ProductStock> productStock(Long agreementId) {
        requireEnabled();
        return paddyLots.findProductStock(millId, agreementId);
    }

    @Transactional(readOnly = true)
    public List<StockMovement> productLedger(Long agreementId) {
        requireEnabled();
        return paddyLots.findProductLedger(millId, agreementId);
    }

    @Transactional
    public DeliveryView deliver(DeliveryRequest request) {
        requireEnabled();
        if (request.deliveryDate() == null || request.receiptReference() == null
            || request.receiptReference().isBlank() || request.receiptReference().length() > 120
            || request.lines() == null || request.lines().isEmpty() || request.lines().size() > 100) {
            throw badRequest("Enter a delivery date, receipt reference, and at least one product line.");
        }
        periodLocks.assertWritable(millId, request.deliveryDate(), null);
        requireActiveAgreement(request.agreementId());
        long actorId = currentUserId();
        BigDecimal total = BigDecimal.ZERO;
        Set<Long> productIds = new HashSet<>();
        for (DeliveryLineRequest line : request.lines()) {
            if (line == null || line.quantityKg() == null || line.quantityKg().signum() <= 0) {
                throw badRequest("Every delivery quantity must be greater than zero.");
            }
            requireActiveMaster(line.productId(), "PRODUCT");
            requireActiveMaster(line.warehouseId(), "WAREHOUSE");
            productIds.add(line.productId());
            total = total.add(line.quantityKg());
        }
        stockLocks.lockStockMasters(millId, productIds, List.of());
        String number = documentNumbers.nextNumber(millId, "CMRD", request.deliveryDate());
        long deliveryId = paddyLots.deliver(millId, request.agreementId(), number, request.deliveryDate(),
            request.receiptReference().trim(), clean(request.remarks()), actorId, request);
        if (deliveryId < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Insufficient client-owned product stock for one or more delivery lines.");
        }
        audit(actorId, "CMR_DELIVERY_POSTED", "cmr_delivery", deliveryId, request.remarks(),
            "deliveryNumber", number, "quantityKg", total);
        return delivery(deliveryId);
    }

    @Transactional(readOnly = true)
    public List<DeliveryView> deliveries(Long agreementId) {
        requireEnabled();
        return paddyLots.findDeliveries(millId, agreementId);
    }

    @Transactional(readOnly = true)
    public List<ChargeView> charges(Long agreementId) {
        requireEnabled();
        return paddyLots.findCharges(millId, agreementId);
    }

    @Transactional
    public ChargeReceipt recordChargeReceipt(ChargeReceiptRequest request) {
        requireEnabled();
        if (request.receiptDate() == null || request.amount() == null || request.amount().signum() <= 0
            || request.paymentMode() == null
            || !PAYMENT_MODES.contains(request.paymentMode().toUpperCase(Locale.ROOT))) {
            throw badRequest("Enter a receipt date, positive amount, and supported payment mode.");
        }
        periodLocks.assertWritable(millId, request.receiptDate(), null);
        requireActiveAgreement(request.agreementId());
        long actorId = currentUserId();
        List<OutstandingCharge> outstanding = paddyLots.lockOutstandingCharges(millId, request.agreementId());
        BigDecimal available = outstanding.stream().map(OutstandingCharge::amount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (request.amount().compareTo(available) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The receipt exceeds outstanding milling charges.");
        }
        String number = documentNumbers.nextNumber(millId, "CMRR", request.receiptDate());
        long receiptId = paddyLots.createChargeReceipt(millId, request.agreementId(), number,
            request.receiptDate(), request.amount(), request.paymentMode().toUpperCase(Locale.ROOT),
            clean(request.referenceNumber()), actorId, outstanding);
        if (receiptId < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Outstanding custom milling charges changed while the receipt was being posted.");
        }
        audit(actorId, "CMR_CHARGE_RECEIPT_RECORDED", "cmr_charge_receipt", receiptId, null,
            "receiptNumber", number, "amount", request.amount());
        return new ChargeReceipt(receiptId, number, request.agreementId(), request.receiptDate(),
            request.amount(), request.paymentMode().toUpperCase(Locale.ROOT), request.referenceNumber());
    }

    @Transactional(readOnly = true)
    public List<ChargeReceipt> chargeReceipts(Long agreementId) {
        requireEnabled();
        return paddyLots.findChargeReceipts(millId, agreementId);
    }

    private PaddyLot paddyLot(long id) {
        CmrPaddyLotRepository.PaddyStockProjection lot = paddyLots.findPaddyLot(id, millId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Custom milling paddy lot not found."));
        return new PaddyLot(lot.getId(), lot.getAgreementId(), lot.getAgreementNumber(), lot.getOwnerName(),
            lot.getLotNumber(), lot.getVarietyId(), lot.getVarietyName(), lot.getWarehouseId(),
            lot.getWarehouseName(), lot.getReceivedQuantityKg(), lot.getAvailableQuantityKg(),
            lot.getConsumedQuantityKg(), lot.getStatus());
    }

    private DeliveryView delivery(long id) {
        return deliveries(null).stream().filter(item -> item.id() == id).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Custom milling delivery not found."));
    }

    private List<Entitlement> entitlements(long agreementId) {
        return paddyLots.findEntitlements(agreementId);
    }

    private List<MasterOption> masterOptions(String type) {
        return paddyLots.findActiveMasterOptions(millId, type);
    }

    private void validateAgreement(AgreementRequest request) {
        if (request.agreementNumber() == null || request.agreementNumber().isBlank()
            || request.agreementNumber().length() > 40 || request.ownerName() == null
            || request.ownerName().isBlank() || request.ownerName().length() > 160
            || request.ownerCode() == null || request.ownerCode().isBlank() || request.ownerCode().length() > 64
            || request.ownerContact() != null && request.ownerContact().length() > 120
            || request.targetOtrPercent() == null || request.targetOtrPercent().signum() <= 0
            || request.targetOtrPercent().compareTo(HUNDRED) > 0
            || request.millingChargePerQuintal() == null || request.millingChargePerQuintal().signum() < 0
            || request.entitlements() == null || request.entitlements().size() != OUTPUT_CATEGORIES.size()) {
            throw badRequest("Enter valid agreement details, target OTR, milling charge, and one entitlement for each output category.");
        }
        Set<String> seen = new java.util.HashSet<>();
        for (EntitlementRequest entitlement : request.entitlements()) {
            if (entitlement == null || entitlement.outputCategory() == null
                || !OUTPUT_CATEGORIES.contains(entitlement.outputCategory().trim().toUpperCase(Locale.ROOT))
                || !seen.add(entitlement.outputCategory().trim().toUpperCase(Locale.ROOT))
                || entitlement.clientPercent() == null || entitlement.clientPercent().signum() < 0
                || entitlement.clientPercent().compareTo(HUNDRED) > 0) {
                throw badRequest("Each output category must have one client entitlement percentage from 0 to 100.");
            }
        }
        if (!seen.equals(OUTPUT_CATEGORIES)) {
            throw badRequest("Configure entitlements for Rice, Husk, Bran, Broken Rice, and Other.");
        }
    }

    private void requireEnabled() {
        if (!enabled) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Custom milling is disabled.");
        }
    }

    private void requireActiveAgreement(long agreementId) {
        if (!paddyLots.hasActiveAgreement(agreementId, millId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active custom milling agreement not found.");
        }
    }

    private void requireActiveMaster(long id, String type) {
        if (!paddyLots.hasActiveMaster(id, millId, type)) {
            throw badRequest("Select an active " + type.toLowerCase(Locale.ROOT) + ".");
        }
    }

    private void audit(long actorId, String action, String entityType, long entityId, String reason,
                       String key1, Object value1, String key2, Object value2) {
        paddyLots.writeAudit(millId, actorId, action, entityType, entityId, reason, key1, value1, key2, value2);
    }

    private long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("An authenticated user is required.");
        }
        Long userId = paddyLots.findUserId(authentication.getName());
        if (userId == null) throw new AccessDeniedException("The authenticated user was not found.");
        return userId;
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}
