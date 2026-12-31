package com.ricemill.procurement.cmr.repository;

import com.ricemill.procurement.cmr.dto.AgreementRequest;
import com.ricemill.procurement.cmr.dto.ChargeReceipt;
import com.ricemill.procurement.cmr.dto.ChargeView;
import com.ricemill.procurement.cmr.dto.DeliveryRequest;
import com.ricemill.procurement.cmr.dto.DeliveryView;
import com.ricemill.procurement.cmr.dto.Entitlement;
import com.ricemill.procurement.cmr.dto.EntitlementRequest;
import com.ricemill.procurement.cmr.dto.MasterOption;
import com.ricemill.procurement.cmr.dto.ProductStock;
import com.ricemill.procurement.cmr.dto.StockMovement;
import com.ricemill.procurement.cmr.entity.AgreementRow;
import com.ricemill.procurement.cmr.entity.OutstandingCharge;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface CmrPaddyLotRepositoryCustom {
    List<AgreementRow> findAgreementRows(long millId);
    long createAgreement(long millId, AgreementRequest request, long actorId);
    void createEntitlements(long agreementId, List<EntitlementRequest> entitlements);
    long receivePaddy(long millId, long agreementId, String lotNumber, long varietyId, long warehouseId,
                      java.math.BigDecimal quantityKg, long actorId, String reason, Instant occurredAt);
    List<StockMovement> findPaddyLedger(long millId, Long agreementId, Long lotId);
    List<ProductStock> findProductStock(long millId, Long agreementId);
    List<StockMovement> findProductLedger(long millId, Long agreementId);
    long deliver(long millId, long agreementId, String number, LocalDate date, String receiptReference,
                 String remarks, long actorId, DeliveryRequest request);
    List<DeliveryView> findDeliveries(long millId, Long agreementId);
    List<ChargeView> findCharges(long millId, Long agreementId);
    List<OutstandingCharge> lockOutstandingCharges(long millId, long agreementId);
    long createChargeReceipt(long millId, long agreementId, String number, LocalDate date,
                             java.math.BigDecimal amount, String paymentMode, String referenceNumber,
                             long actorId, List<OutstandingCharge> charges);
    List<ChargeReceipt> findChargeReceipts(long millId, Long agreementId);
    List<Entitlement> findEntitlements(long agreementId);
    List<MasterOption> findActiveMasterOptions(long millId, String type);
    boolean hasActiveAgreement(long agreementId, long millId);
    boolean hasActiveMaster(long id, long millId, String type);
    Long findUserId(String username);
    void writeAudit(long millId, long actorId, String action, String entityType, long entityId,
                    String reason, String key1, Object value1, String key2, Object value2);
}
