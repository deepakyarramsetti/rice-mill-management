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
import com.ricemill.procurement.cmr.entity.CmrAgreementEntity;
import com.ricemill.procurement.cmr.entity.CmrAgreementEntitlementEntity;
import com.ricemill.procurement.cmr.entity.CmrAuditLogEntity;
import com.ricemill.procurement.cmr.entity.CmrChargeReceiptAllocationEntity;
import com.ricemill.procurement.cmr.entity.CmrChargeReceiptEntity;
import com.ricemill.procurement.cmr.entity.CmrDeliveryEntity;
import com.ricemill.procurement.cmr.entity.CmrDeliveryLineEntity;
import com.ricemill.procurement.cmr.entity.CmrMillingChargeEntity;
import com.ricemill.procurement.cmr.entity.CmrPaddyLotEntity;
import com.ricemill.procurement.cmr.entity.CmrPaddyTransactionEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockTransactionEntity;
import com.ricemill.procurement.cmr.entity.OutstandingCharge;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class CmrPaddyLotRepositoryCustomImpl implements CmrPaddyLotRepositoryCustom {
    private final EntityManager entityManager;
    private final CmrProductStockBalanceRepository productBalances;

    public CmrPaddyLotRepositoryCustomImpl(EntityManager entityManager,
                                           CmrProductStockBalanceRepository productBalances) {
        this.entityManager = entityManager;
        this.productBalances = productBalances;
    }

    @Override
    public List<AgreementRow> findAgreementRows(long millId) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.cmr.entity.AgreementRow(
                a.id, a.agreementNumber, a.ownerName, a.ownerCode, a.ownerContact,
                a.targetOtrPercent, a.millingChargePerQuintal, a.active,
                coalesce((select sum(l.availableQuantityKg) from CmrPaddyLotEntity l
                    where l.agreementId = a.id), 0),
                coalesce((select sum(s.quantityKg) from CmrProductStockBalanceEntity s
                    where s.agreementId = a.id), 0),
                coalesce((select sum(c.amount - c.settledAmount) from CmrMillingChargeEntity c
                    where c.agreementId = a.id), 0))
            from CmrAgreementEntity a
            where a.millId = :millId
            order by a.active desc, a.agreementNumber, a.id
            """, AgreementRow.class).setParameter("millId", millId).getResultList();
    }

    @Override
    public long createAgreement(long millId, AgreementRequest request, long actorId) {
        CmrAgreementEntity entity = new CmrAgreementEntity(millId, request.agreementNumber().trim(),
            request.ownerName().trim(), request.ownerCode().trim(), clean(request.ownerContact()),
            request.targetOtrPercent(), request.millingChargePerQuintal(), actorId);
        entityManager.persist(entity);
        entityManager.flush();
        return entity.getId();
    }

    @Override
    public void createEntitlements(long agreementId, List<EntitlementRequest> entitlements) {
        for (EntitlementRequest entitlement : entitlements) {
            entityManager.persist(new CmrAgreementEntitlementEntity(agreementId,
                entitlement.outputCategory().trim().toUpperCase(java.util.Locale.ROOT),
                entitlement.clientPercent()));
        }
    }

    @Override
    public long receivePaddy(long millId, long agreementId, String lotNumber, long varietyId, long warehouseId,
                             BigDecimal quantityKg, long actorId, String reason, Instant occurredAt) {
        CmrPaddyLotEntity lot = new CmrPaddyLotEntity(millId, agreementId, lotNumber.trim(), varietyId,
            warehouseId, quantityKg, quantityKg, Instant.now());
        entityManager.persist(lot);
        entityManager.flush();
        entityManager.persist(new CmrPaddyTransactionEntity(millId, lot.getId(), "RECEIPT", quantityKg,
            null, actorId, clean(reason), occurredAt));
        return lot.getId();
    }

    @Override
    public List<StockMovement> findPaddyLedger(long millId, Long agreementId, Long lotId) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.cmr.dto.StockMovement(
                t.id, t.occurredAt, t.transactionType, l.agreementId, a.agreementNumber,
                l.lotNumber, v.name, w.name, t.quantityDeltaKg, coalesce(b.batchNumber, ''))
            from CmrPaddyTransactionEntity t
            join CmrPaddyLotEntity l on l.id = t.lotId and l.millId = t.millId
            join CmrAgreementEntity a on a.id = l.agreementId and a.millId = t.millId
            join MasterRecordEntity v on v.id = l.varietyId
            join MasterRecordEntity w on w.id = l.warehouseId
            left join CmrProductionBatchRefEntity b on b.id = t.sourceId
            where t.millId = :millId and (:agreementId is null or l.agreementId = :agreementId)
              and (:lotId is null or l.id = :lotId)
            order by t.occurredAt desc, t.id desc
            """, StockMovement.class)
            .setParameter("millId", millId).setParameter("agreementId", agreementId)
            .setParameter("lotId", lotId).getResultList();
    }

    @Override
    public List<ProductStock> findProductStock(long millId, Long agreementId) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.cmr.dto.ProductStock(
                s.agreementId, a.agreementNumber, a.ownerName, s.warehouseId, w.name,
                s.productId, p.code, p.name, s.quantityKg)
            from CmrProductStockBalanceEntity s
            join CmrAgreementEntity a on a.id = s.agreementId
            join MasterRecordEntity w on w.id = s.warehouseId
            join MasterRecordEntity p on p.id = s.productId
            where s.millId = :millId and (:agreementId is null or s.agreementId = :agreementId)
              and s.quantityKg > 0
            order by a.agreementNumber, p.name, w.name
            """, ProductStock.class)
            .setParameter("millId", millId).setParameter("agreementId", agreementId).getResultList();
    }

    @Override
    public List<StockMovement> findProductLedger(long millId, Long agreementId) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.cmr.dto.StockMovement(
                t.id, t.occurredAt, t.transactionType, t.agreementId, a.agreementNumber,
                p.code, p.name, w.name, t.quantityDeltaKg,
                coalesce(b.batchNumber, coalesce(d.deliveryNumber, '')))
            from CmrProductStockTransactionEntity t
            join CmrAgreementEntity a on a.id = t.agreementId and a.millId = t.millId
            join MasterRecordEntity p on p.id = t.productId
            join MasterRecordEntity w on w.id = t.warehouseId
            left join CmrProductionBatchRefEntity b on b.id = t.productionBatchId
            left join CmrDeliveryEntity d on d.id = t.deliveryId
            where t.millId = :millId and (:agreementId is null or t.agreementId = :agreementId)
            order by t.occurredAt desc, t.id desc
            """, StockMovement.class)
            .setParameter("millId", millId).setParameter("agreementId", agreementId).getResultList();
    }

    @Override
    public long deliver(long millId, long agreementId, String number, LocalDate date, String receiptReference,
                        String remarks, long actorId, DeliveryRequest request) {
        List<CmrBalanceKey> keys = request.lines().stream()
            .map(line -> new CmrBalanceKey(line.warehouseId(), line.productId()))
            .distinct()
            .sorted(Comparator.comparingLong(CmrBalanceKey::warehouseId)
                .thenComparingLong(CmrBalanceKey::productId))
            .toList();
        Map<CmrBalanceKey, CmrProductStockBalanceEntity> balances = new LinkedHashMap<>();
        for (CmrBalanceKey key : keys) {
            CmrProductStockBalanceEntity balance = productBalances.findForUpdate(
                millId, agreementId, key.warehouseId(), key.productId()).orElse(null);
            if (balance == null) return -1;
            balances.put(key, balance);
        }
        Map<CmrBalanceKey, BigDecimal> requestedQuantities = new HashMap<>();
        for (var line : request.lines()) {
            CmrBalanceKey key = new CmrBalanceKey(line.warehouseId(), line.productId());
            requestedQuantities.merge(key, line.quantityKg(), BigDecimal::add);
        }
        for (Map.Entry<CmrBalanceKey, BigDecimal> entry : requestedQuantities.entrySet()) {
            if (balances.get(entry.getKey()).getQuantityKg().compareTo(entry.getValue()) < 0) return -1;
        }

        CmrDeliveryEntity delivery = new CmrDeliveryEntity(millId, agreementId, number, date,
            receiptReference, clean(remarks), actorId);
        entityManager.persist(delivery);
        entityManager.flush();
        for (var line : request.lines()) {
            CmrBalanceKey key = new CmrBalanceKey(line.warehouseId(), line.productId());
            CmrProductStockBalanceEntity balance = balances.get(key);
            balance.setQuantityKg(balance.getQuantityKg().subtract(line.quantityKg()));
            productBalances.save(balance);
            entityManager.persist(new CmrDeliveryLineEntity(delivery.getId(), line.productId(),
                line.warehouseId(), line.quantityKg()));
            entityManager.persist(new CmrProductStockTransactionEntity(millId, agreementId,
                line.warehouseId(), line.productId(), null, delivery.getId(), "DELIVERY",
                line.quantityKg().negate(), actorId));
        }
        return delivery.getId();
    }

    private record CmrBalanceKey(long warehouseId, long productId) {}

    @Override
    public List<DeliveryView> findDeliveries(long millId, Long agreementId) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.cmr.dto.DeliveryView(
                d.id, d.deliveryNumber, d.deliveryDate, d.agreementId, a.agreementNumber,
                a.ownerName, d.receiptReference, d.remarks, coalesce(sum(l.quantityKg), 0))
            from CmrDeliveryEntity d
            join CmrAgreementEntity a on a.id = d.agreementId
            left join CmrDeliveryLineEntity l on l.deliveryId = d.id
            where d.millId = :millId and (:agreementId is null or d.agreementId = :agreementId)
            group by d.id, d.deliveryNumber, d.deliveryDate, d.agreementId, a.agreementNumber,
                     a.ownerName, d.receiptReference, d.remarks
            order by d.deliveryDate desc, d.id desc
            """, DeliveryView.class)
            .setParameter("millId", millId).setParameter("agreementId", agreementId).getResultList();
    }

    @Override
    public List<ChargeView> findCharges(long millId, Long agreementId) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.cmr.dto.ChargeView(
                c.id, c.agreementId, a.agreementNumber, a.ownerName, c.productionBatchId,
                b.batchNumber, c.chargeDate, c.inputQuantityKg, c.ratePerQuintal,
                c.amount, c.settledAmount, c.amount - c.settledAmount)
            from CmrMillingChargeEntity c
            join CmrAgreementEntity a on a.id = c.agreementId
            join CmrProductionBatchRefEntity b on b.id = c.productionBatchId
            where c.millId = :millId and (:agreementId is null or c.agreementId = :agreementId)
            order by c.chargeDate desc, c.id desc
            """, ChargeView.class)
            .setParameter("millId", millId).setParameter("agreementId", agreementId).getResultList();
    }

    @Override
    public List<OutstandingCharge> lockOutstandingCharges(long millId, long agreementId) {
        List<CmrMillingChargeEntity> charges = entityManager.createQuery("""
            select c from CmrMillingChargeEntity c
            where c.millId = :millId and c.agreementId = :agreementId and c.amount > c.settledAmount
            order by c.chargeDate, c.id
            """, CmrMillingChargeEntity.class)
            .setParameter("millId", millId).setParameter("agreementId", agreementId)
            .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        return charges.stream().map(charge -> new OutstandingCharge(charge.getId(),
            charge.getAmount().subtract(charge.getSettledAmount()))).toList();
    }

    @Override
    public long createChargeReceipt(long millId, long agreementId, String number, LocalDate date, BigDecimal amount,
                                    String paymentMode, String referenceNumber, long actorId,
                                    List<OutstandingCharge> charges) {
        CmrChargeReceiptEntity receipt = new CmrChargeReceiptEntity(millId, agreementId, number, date, amount,
            paymentMode, clean(referenceNumber), actorId);
        entityManager.persist(receipt);
        entityManager.flush();
        BigDecimal remaining = amount;
        for (OutstandingCharge charge : charges) {
            if (remaining.signum() == 0) break;
            BigDecimal allocation = remaining.min(charge.amount());
            int updated = entityManager.createQuery("""
                update CmrMillingChargeEntity c
                set c.settledAmount = c.settledAmount + :allocation
                where c.id = :id and c.millId = :millId
                  and c.amount - c.settledAmount >= :allocation
                """)
                .setParameter("allocation", allocation).setParameter("id", charge.id())
                .setParameter("millId", millId).executeUpdate();
            if (updated != 1) return -1;
            entityManager.persist(new CmrChargeReceiptAllocationEntity(millId, receipt.getId(),
                charge.id(), allocation));
            remaining = remaining.subtract(allocation);
        }
        return receipt.getId();
    }

    @Override
    public List<ChargeReceipt> findChargeReceipts(long millId, Long agreementId) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.cmr.dto.ChargeReceipt(
                r.id, r.receiptNumber, r.agreementId, r.receiptDate, r.amount, r.paymentMode, r.referenceNumber)
            from CmrChargeReceiptEntity r
            where r.millId = :millId and (:agreementId is null or r.agreementId = :agreementId)
            order by r.receiptDate desc, r.id desc
            """, ChargeReceipt.class)
            .setParameter("millId", millId).setParameter("agreementId", agreementId).getResultList();
    }

    @Override
    public List<Entitlement> findEntitlements(long agreementId) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.cmr.dto.Entitlement(e.outputCategory, e.clientPercent)
            from CmrAgreementEntitlementEntity e
            where e.agreementId = :agreementId order by e.outputCategory
            """, Entitlement.class).setParameter("agreementId", agreementId).getResultList();
    }

    @Override
    public List<MasterOption> findActiveMasterOptions(long millId, String type) {
        return entityManager.createQuery("""
            select new com.ricemill.procurement.cmr.dto.MasterOption(m.id, m.code, m.name)
            from MasterRecordEntity m
            where m.millId = :millId and m.recordType = :type and m.active = true and m.deletedAt is null
            order by m.name, m.id
            """, MasterOption.class).setParameter("millId", millId).setParameter("type", type).getResultList();
    }

    @Override
    public boolean hasActiveAgreement(long agreementId, long millId) {
        return entityManager.createQuery("""
            select count(a) from CmrAgreementEntity a
            where a.id = :id and a.millId = :millId and a.active = true
            """, Long.class).setParameter("id", agreementId).setParameter("millId", millId)
            .getSingleResult() > 0;
    }

    @Override
    public boolean hasActiveMaster(long id, long millId, String type) {
        return entityManager.createQuery("""
            select count(m) from MasterRecordEntity m
            where m.id = :id and m.millId = :millId and m.recordType = :type
              and m.active = true and m.deletedAt is null
            """, Long.class).setParameter("id", id).setParameter("millId", millId)
            .setParameter("type", type).getSingleResult() > 0;
    }

    @Override
    public Long findUserId(String username) {
        return entityManager.createQuery("select u.id from UserEntity u where u.username = :username", Long.class)
            .setParameter("username", username).getResultStream().findFirst().orElse(null);
    }

    @Override
    public void writeAudit(long millId, long actorId, String action, String entityType, long entityId,
                           String reason, String key1, Object value1, String key2, Object value2) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put(key1, value1);
        values.put(key2, value2);
        entityManager.persist(new CmrAuditLogEntity(millId, actorId, action, entityType,
            Long.toString(entityId), values, clean(reason)));
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
