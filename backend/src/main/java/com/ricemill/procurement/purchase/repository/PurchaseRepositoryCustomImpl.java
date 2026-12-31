package com.ricemill.procurement.purchase.repository;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import com.ricemill.common.persistence.entity.MillEntity;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.procurement.repository.NativeSqlAccessImpl;
import com.ricemill.procurement.purchase.dto.CreatePurchaseRequest;
import com.ricemill.procurement.purchase.dto.PurchaseSummary;
import com.ricemill.procurement.purchase.dto.PurchaseChargeValueRequest;
import com.ricemill.procurement.purchase.dto.PurchaseItemRequest;
import com.ricemill.procurement.purchase.dto.MasterLookup;
import com.ricemill.procurement.purchase.dto.QualityRule;
import com.ricemill.procurement.purchase.dto.PreviousPurchaseRate;
import com.ricemill.procurement.purchase.dto.WeighbridgeRow;
import com.ricemill.procurement.purchase.entity.ChargeRule;
import com.ricemill.procurement.purchase.entity.CommissionRule;
import com.ricemill.procurement.purchase.entity.PurchaseAuditLogEntity;
import com.ricemill.procurement.purchase.entity.PurchaseEntity;
import com.ricemill.procurement.purchase.entity.PurchaseItem;
import com.ricemill.procurement.purchase.entity.PurchaseItemEntity;
import com.ricemill.procurement.purchase.entity.QualityRuleEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;
import java.util.Map;

public class PurchaseRepositoryCustomImpl extends NativeSqlAccessImpl implements PurchaseRepositoryCustom {
    private final EntityManager entityManager;

    public PurchaseRepositoryCustomImpl(EntityManager entityManager, DataSource dataSource) {
        super(entityManager, dataSource);
        this.entityManager = entityManager;
    }

    @Override
    public long createDraft(long millId, String purchaseNumber, CreatePurchaseRequest request,
                            BigDecimal expectedQuantityKg, long actorId, List<ChargeRule> charges) {
        PurchaseEntity purchase = new PurchaseEntity(millId, purchaseNumber, request.purchaseDate(),
            request.supplierId(), request.brokerId(), normalizeVehicle(request.vehicleNumber()),
            clean(request.driverName()), clean(request.driverMobile()), expectedQuantityKg,
            clean(request.remarks()), actorId);
        entityManager.persist(purchase);
        entityManager.flush();
        persistItems(purchase.getId(), request.items());
        persistCharges(purchase.getId(), charges, request.chargeValues());
        return purchase.getId();
    }

    @Override
    public void updateDraft(long id, long millId, CreatePurchaseRequest request, BigDecimal expectedQuantityKg,
                            List<ChargeRule> charges) {
        PurchaseEntity purchase = entityManager.createQuery("""
            select p from PurchaseEntity p where p.id = :id and p.millId = :millId
            """, PurchaseEntity.class).setParameter("id", id).setParameter("millId", millId)
            .getSingleResult();
        purchase.updateDraft(request.purchaseDate(), request.supplierId(), request.brokerId(),
            normalizeVehicle(request.vehicleNumber()), clean(request.driverName()), clean(request.driverMobile()),
            expectedQuantityKg, clean(request.remarks()));
        entityManager.createQuery("delete from PurchaseItemEntity i where i.purchaseId = :purchaseId")
            .setParameter("purchaseId", id).executeUpdate();
        entityManager.createQuery("delete from PurchaseChargeEntity c where c.purchaseId = :purchaseId")
            .setParameter("purchaseId", id).executeUpdate();
        persistItems(id, request.items());
        persistCharges(id, charges, request.chargeValues());
    }

    @Override
    public void writeAudit(long millId, long actorId, String action, String entityType, String entityId,
                           Map<String, Object> previousValues, Map<String, Object> newValues, String reason) {
        entityManager.persist(new PurchaseAuditLogEntity(millId, actorId, action, entityType,
            entityId, previousValues, newValues, clean(reason)));
    }

    @Override
    public List<PurchaseItem> findPurchaseItems(long purchaseId) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.purchase.entity.PurchaseItem(
                i.id, i.lineNumber, i.varietyId, i.expectedQuantityKg, i.rate, i.rateUnit,
                i.bagWeightKg, i.bagCount, i.finalWeightKg, i.payableWeightKg, i.rateDeduction,
                i.baseAmount, i.deductionAmount)
            from PurchaseItemEntity i where i.purchaseId = :purchaseId order by i.lineNumber
            """, PurchaseItem.class).setParameter("purchaseId", purchaseId).getResultList();
    }

    @Override
    public long countPurchases(long millId, String term, String status, Long supplierId, LocalDate fromDate,
                               LocalDate toDate) {
        return entityManager.createQuery("""
            select count(p) from PurchaseEntity p, MasterRecordEntity s
            where s.id = p.supplierId and p.millId = :millId
              and (lower(p.purchaseNumber) like :pattern or lower(p.vehicleNumber) like :pattern
                   or lower(s.name) like :pattern or lower(s.code) like :pattern)
              and (:status is null or p.status = :status)
              and (:supplierId is null or p.supplierId = :supplierId)
              and (:fromDate is null or p.purchaseDate >= :fromDate)
              and (:toDate is null or p.purchaseDate <= :toDate)
            """, Long.class).setParameter("millId", millId).setParameter("pattern", term)
            .setParameter("status", status).setParameter("supplierId", supplierId)
            .setParameter("fromDate", fromDate).setParameter("toDate", toDate).getSingleResult();
    }

    @Override
    public List<PurchaseSummary> findPurchaseSummaries(long millId, String term, String status, Long supplierId,
                                                        LocalDate fromDate, LocalDate toDate, int offset,
                                                        int limit) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.purchase.dto.PurchaseSummary(
                p.id, p.purchaseNumber, p.purchaseDate, s.code, s.name, p.vehicleNumber,
                p.expectedQuantityKg, p.netWeightKg, p.payableAmount, p.status)
            from PurchaseEntity p, MasterRecordEntity s
            where s.id = p.supplierId and p.millId = :millId
              and (lower(p.purchaseNumber) like :pattern or lower(p.vehicleNumber) like :pattern
                   or lower(s.name) like :pattern or lower(s.code) like :pattern)
              and (:status is null or p.status = :status)
              and (:supplierId is null or p.supplierId = :supplierId)
              and (:fromDate is null or p.purchaseDate >= :fromDate)
              and (:toDate is null or p.purchaseDate <= :toDate)
            order by p.purchaseDate desc, p.id desc
            """, PurchaseSummary.class).setParameter("millId", millId).setParameter("pattern", term)
            .setParameter("status", status).setParameter("supplierId", supplierId)
            .setParameter("fromDate", fromDate).setParameter("toDate", toDate)
            .setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    @Override
    public List<WeighbridgeRow> findWeighbridgeRows(long millId, String term, String status, Long supplierId,
                                                     LocalDate fromDate, LocalDate toDate, int limit) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.purchase.dto.WeighbridgeRow(
                p.id, p.purchaseNumber, p.purchaseDate, p.status, p.vehicleNumber, s.code, s.name,
                w1.weighmentNumber, w1.weightType, w1.weightKg, w1.weighedAt, u1.displayName, w1.remarks,
                w2.weighmentNumber, w2.weightType, w2.weightKg, w2.weighedAt, u2.displayName, w2.remarks,
                p.grossWeightKg, p.tareWeightKg, p.netWeightKg)
            from PurchaseEntity p
            join MasterRecordEntity s on s.id = p.supplierId
            left join PurchaseWeighmentEntity w1 on w1.purchaseId = p.id and w1.sequenceNumber = 1
            left join UserEntity u1 on u1.id = w1.operatorUserId
            left join PurchaseWeighmentEntity w2 on w2.purchaseId = p.id and w2.sequenceNumber = 2
            left join UserEntity u2 on u2.id = w2.operatorUserId
            where p.millId = :millId
              and (lower(p.purchaseNumber) like :pattern or lower(p.vehicleNumber) like :pattern
                   or lower(s.name) like :pattern or lower(s.code) like :pattern)
              and (:status is null or p.status = :status)
              and (:supplierId is null or p.supplierId = :supplierId)
              and (:fromDate is null or p.purchaseDate >= :fromDate)
              and (:toDate is null or p.purchaseDate <= :toDate)
            order by p.purchaseDate desc, p.id desc
            """, WeighbridgeRow.class).setParameter("millId", millId).setParameter("pattern", term)
            .setParameter("status", status).setParameter("supplierId", supplierId)
            .setParameter("fromDate", fromDate).setParameter("toDate", toDate)
            .setMaxResults(limit).getResultList();
    }

    @Override
    public List<MasterLookup> findMasterLookups(long millId, String type, String subtype) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.purchase.dto.MasterLookup(m.id, m.code, m.name)
            from MasterRecordEntity m
            where m.millId = :millId and m.recordType = :type and m.active = true and m.deletedAt is null
            order by m.name, m.id
            """, MasterLookup.class)
            .setParameter("millId", millId)
            .setParameter("type", type)
            .getResultList();
    }

    @Override
    public boolean hasActiveMaster(long id, long millId, String type) {
        Long count = entityManager.createQuery("""
            select count(m)
            from MasterRecordEntity m
            where m.id = :id and m.millId = :millId and m.recordType = :type
              and m.active = true and m.deletedAt is null
            """, Long.class)
            .setParameter("id", id)
            .setParameter("millId", millId)
            .setParameter("type", type)
            .getSingleResult();
        return count != null && count > 0;
    }

    @Override
    public ChargeRule findChargeRule(long millId, String code) {
        MasterRecordEntity master = entityManager.createQuery("""
            select m from MasterRecordEntity m
            where m.millId = :millId and m.recordType = 'CHARGE' and m.code = :code
              and m.active = true and m.deletedAt is null
            """, MasterRecordEntity.class)
            .setParameter("millId", millId)
            .setParameter("code", code)
            .getResultStream()
            .findFirst()
            .orElse(null);
        if (master == null) return null;
        Map<String, Object> details = master.getDetails();
        return new ChargeRule(master.getId(), master.getCode(), master.getName(),
            asString(details, "rateBasis"), asBigDecimal(details, "rate"), asString(details, "borneBy"));
    }

    @Override
    public PreviousPurchaseRate findPreviousRate(long millId, long supplierId, long varietyId,
                                                  LocalDate beforeDate) {
        String sql = """
            SELECT p.purchase_date, p.purchase_number, i.rate, i.rate_unit, i.bag_weight_kg
            FROM purchases p
            JOIN purchase_items i ON i.purchase_id = p.id
            WHERE p.mill_id = ? AND p.supplier_id = ? AND i.variety_id = ?
              AND p.status = 'COMPLETED' AND p.purchase_date <= ?
            ORDER BY p.purchase_date DESC, p.id DESC, i.line_number ASC
            LIMIT 1
            """;
        return query(sql, (rs, row) -> new PreviousPurchaseRate(
                rs.getDate("purchase_date").toLocalDate(),
                rs.getString("purchase_number"),
                rs.getBigDecimal("rate"),
                rs.getString("rate_unit"),
                rs.getBigDecimal("bag_weight_kg")),
            millId, supplierId, varietyId, beforeDate)
            .stream()
            .findFirst()
            .orElse(null);
    }

    @Override
    public CommissionRule findBrokerCommissionRule(long brokerId, long millId) {
        MasterRecordEntity master = entityManager.createQuery("""
            select m from MasterRecordEntity m
            where m.id = :brokerId and m.millId = :millId and m.recordType = 'BROKER'
              and m.active = true and m.deletedAt is null
            """, MasterRecordEntity.class)
            .setParameter("brokerId", brokerId)
            .setParameter("millId", millId)
            .getResultStream()
            .findFirst()
            .orElse(null);
        if (master == null) return null;
        Map<String, Object> details = master.getDetails();
        String basis = asString(details, "commissionBasis");
        BigDecimal rate = asBigDecimal(details, "commissionRate");
        if (rate == null) rate = asBigDecimal(details, "defaultCommissionRate");
        return new CommissionRule(basis == null ? "PERCENTAGE" : basis, rate == null ? BigDecimal.ZERO : rate);
    }

    @Override
    public List<QualityRule> findQualityRules(long millId, boolean includeInactive) {
        var queryText = """
            select new com.ricemill.procurement.purchase.dto.QualityRule(
                q.id, q.code, q.name, q.metric,
                q.minimumValue, q.maximumValue, q.effectType, q.effectValue, q.active)
            from QualityRuleEntity q
            where q.millId = :millId
              and (:includeInactive = true or q.active = true)
            order by q.id
            """;
        return entityManager.createQuery(queryText, QualityRule.class)
            .setParameter("millId", millId)
            .setParameter("includeInactive", includeInactive)
            .getResultList();
    }

    @Override
    public List<QualityRule> findMatchingQualityRule(long millId, String metric, BigDecimal value) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.purchase.dto.QualityRule(
                q.id, q.code, q.name, q.metric,
                q.minimumValue, q.maximumValue, q.effectType, q.effectValue, q.active)
            from QualityRuleEntity q
            where q.millId = :millId and q.metric = :metric and q.active = true
              and q.minimumValue <= :value and q.maximumValue >= :value
            order by q.minimumValue, q.id
            """, QualityRule.class)
            .setParameter("millId", millId)
            .setParameter("metric", metric)
            .setParameter("value", value)
            .getResultList();
    }

    @Override
    public long createQualityRule(long millId, String code, String name, String metric, BigDecimal minimum,
                                 BigDecimal maximum, String effectType, BigDecimal effectValue, long actorId) {
        QualityRuleEntity entity = new QualityRuleEntity(millId, code, name, metric, minimum, maximum,
            effectType, effectValue, actorId);
        entityManager.persist(entity);
        entityManager.flush();
        return entity.getId();
    }

    @Override
    public long countOverlappingQualityRules(long millId, String metric, BigDecimal minimum, BigDecimal maximum) {
        Long count = entityManager.createQuery("""
            select count(q)
            from QualityRuleEntity q
            where q.millId = :millId and q.metric = :metric and q.active = true
              and q.minimumValue <= :maximum and q.maximumValue >= :minimum
            """, Long.class)
            .setParameter("millId", millId)
            .setParameter("metric", metric)
            .setParameter("minimum", minimum)
            .setParameter("maximum", maximum)
            .getSingleResult();
        return count == null ? 0L : count;
    }

    @Override
    public QualityRule findQualityRuleForUpdate(long id, long millId) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.purchase.dto.QualityRule(
                q.id, q.code, q.name, q.metric,
                q.minimumValue, q.maximumValue, q.effectType, q.effectValue, q.active)
            from QualityRuleEntity q
            where q.id = :id and q.millId = :millId
            """, QualityRule.class)
            .setParameter("id", id)
            .setParameter("millId", millId)
            .getResultStream()
            .findFirst()
            .orElse(null);
    }

    @Override
    public void deactivateQualityRule(long id, long millId) {
        QualityRuleEntity rule = entityManager.createQuery("""
            select q from QualityRuleEntity q where q.id = :id and q.millId = :millId
            """, QualityRuleEntity.class)
            .setParameter("id", id)
            .setParameter("millId", millId)
            .getResultStream()
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Quality rule not found."));
        rule.deactivate();
    }

    private void persistItems(long purchaseId, List<PurchaseItemRequest> items) {
        int lineNumber = 1;
        for (PurchaseItemRequest item : items) {
            PurchaseItemEntity entity = new PurchaseItemEntity(purchaseId, lineNumber++, item.varietyId(),
                item.expectedQuantityKg(), item.rate(), normalizeRateUnit(item.rateUnit()),
                item.bagWeightKg(), item.bagCount());
            entity.setRateConfirmed(item.rateConfirmed());
            entityManager.persist(entity);
        }
    }

    private void persistCharges(long purchaseId, List<ChargeRule> charges,
                                List<PurchaseChargeValueRequest> values) {
        java.util.Map<String, PurchaseChargeValueRequest> valueByCode = values == null
            ? java.util.Map.of()
            : values.stream().collect(java.util.stream.Collectors.toMap(
                value -> value.code().trim().toUpperCase(java.util.Locale.ROOT),
                java.util.function.Function.identity()));
        for (ChargeRule charge : charges) {
            PurchaseChargeValueRequest value = valueByCode.get(charge.code());
            BigDecimal chargedRate = value == null ? charge.rate() : value.rate();
            com.ricemill.procurement.purchase.entity.PurchaseChargeEntity entity =
                new com.ricemill.procurement.purchase.entity.PurchaseChargeEntity(
                    purchaseId, charge.id(), charge.rateBasis(), charge.borneBy(), chargedRate);
            entity.setValueConfirmed(value != null && value.confirmed());
            entity.setConfirmationReason(value == null ? null : clean(value.confirmationReason()));
            entityManager.persist(entity);
        }
    }

    private static String normalizeVehicle(String vehicleNumber) {
        return vehicleNumber.trim().toUpperCase(java.util.Locale.ROOT).replaceAll("\\s+", "");
    }

    private static String normalizeRateUnit(String value) {
        return value.trim().toUpperCase(java.util.Locale.ROOT);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String asString(Map<String, Object> details, String key) {
        Object value = details == null ? null : details.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private static BigDecimal asBigDecimal(Map<String, Object> details, String key) {
        Object value = details == null ? null : details.get(key);
        if (value == null) return null;
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue());
        return new BigDecimal(String.valueOf(value));
    }
}
