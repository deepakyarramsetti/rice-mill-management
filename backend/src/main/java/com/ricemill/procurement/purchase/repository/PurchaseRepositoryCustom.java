package com.ricemill.procurement.purchase.repository;

import com.ricemill.procurement.purchase.dto.CreatePurchaseRequest;
import com.ricemill.procurement.purchase.dto.PurchaseSummary;
import com.ricemill.procurement.purchase.dto.MasterLookup;
import com.ricemill.procurement.purchase.dto.QualityRule;
import com.ricemill.procurement.purchase.dto.PreviousPurchaseRate;
import com.ricemill.procurement.purchase.dto.WeighbridgeRow;
import com.ricemill.procurement.purchase.entity.ChargeRule;
import com.ricemill.procurement.purchase.entity.CommissionRule;
import com.ricemill.procurement.purchase.entity.PurchaseItem;
import com.ricemill.procurement.repository.NativeSqlAccess;
import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;

public interface PurchaseRepositoryCustom extends NativeSqlAccess {
    long createDraft(long millId, String purchaseNumber, CreatePurchaseRequest request,
                     BigDecimal expectedQuantityKg, long actorId, List<ChargeRule> charges);

    void updateDraft(long id, long millId, CreatePurchaseRequest request, BigDecimal expectedQuantityKg,
                     List<ChargeRule> charges);

    List<PurchaseItem> findPurchaseItems(long purchaseId);

    long countPurchases(long millId, String term, String status, Long supplierId, LocalDate fromDate,
                        LocalDate toDate);

    List<PurchaseSummary> findPurchaseSummaries(long millId, String term, String status, Long supplierId,
                                                LocalDate fromDate, LocalDate toDate, int offset, int limit);

    List<WeighbridgeRow> findWeighbridgeRows(long millId, String term, String status, Long supplierId,
                                              LocalDate fromDate, LocalDate toDate, int limit);

    List<MasterLookup> findMasterLookups(long millId, String type, String subtype);

    boolean hasActiveMaster(long id, long millId, String type);

    ChargeRule findChargeRule(long millId, String code);

    PreviousPurchaseRate findPreviousRate(long millId, long supplierId, long varietyId,
                                          LocalDate beforeDate);

    CommissionRule findBrokerCommissionRule(long brokerId, long millId);

    List<QualityRule> findQualityRules(long millId, boolean includeInactive);

    List<QualityRule> findMatchingQualityRule(long millId, String metric, BigDecimal value);

    long createQualityRule(long millId, String code, String name, String metric, BigDecimal minimum,
                           BigDecimal maximum, String effectType, BigDecimal effectValue, long actorId);

    long countOverlappingQualityRules(long millId, String metric, BigDecimal minimum, BigDecimal maximum);

    QualityRule findQualityRuleForUpdate(long id, long millId);

    void deactivateQualityRule(long id, long millId);

    void writeAudit(long millId, long actorId, String action, String entityType, String entityId,
                    java.util.Map<String, Object> previousValues, java.util.Map<String, Object> newValues,
                    String reason);
}
