package com.ricemill.operations.inventory.service;

import com.ricemill.administration.masters.repository.MasterRecordJpaRepository;
import com.ricemill.operations.inventory.entity.PackagingBalanceKey;
import com.ricemill.operations.inventory.entity.PackagingStockBalanceEntity;
import com.ricemill.operations.inventory.entity.ProductBalanceKey;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.repository.PackagingStockBalanceRepository;
import com.ricemill.operations.inventory.repository.ProductStockBalanceRepository;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StockBalanceLockService {
    private static final BigDecimal ZERO = new BigDecimal("0.0000");

    private final MasterRecordJpaRepository masters;
    private final ProductStockBalanceRepository productBalances;
    private final PackagingStockBalanceRepository packagingBalances;

    public StockBalanceLockService(MasterRecordJpaRepository masters,
                                   ProductStockBalanceRepository productBalances,
                                   PackagingStockBalanceRepository packagingBalances) {
        this.masters = masters;
        this.productBalances = productBalances;
        this.packagingBalances = packagingBalances;
    }

    public void lockStockMasters(long millId, Collection<Long> productIds, Collection<Long> packagingIds) {
        Map<Long, String> requiredTypes = new TreeMap<>();
        addRequiredTypes(requiredTypes, productIds, "PRODUCT");
        addRequiredTypes(requiredTypes, packagingIds, "PACKAGING");
        for (Map.Entry<Long, String> entry : requiredTypes.entrySet()) {
            if (entry.getKey() == null || entry.getKey() <= 0
                || masters.findActiveForStockUpdate(entry.getKey(), millId, entry.getValue()).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A stock item is no longer active for this mill.");
            }
        }
    }

    public Map<ProductBalanceKey, ProductStockBalanceEntity> lockProductBalances(
        long millId, Collection<ProductBalanceKey> requestedKeys, boolean createMissing
    ) {
        List<ProductBalanceKey> keys = requestedKeys.stream().distinct()
            .sorted(Comparator.comparingLong(ProductBalanceKey::getWarehouseId)
                .thenComparingLong(ProductBalanceKey::getProductId))
            .toList();
        Map<ProductBalanceKey, ProductStockBalanceEntity> locked = new LinkedHashMap<>();
        for (ProductBalanceKey key : keys) {
            requireMill(millId, key.getMillId());
            ProductStockBalanceEntity balance = productBalances.findForUpdate(
                millId, key.getWarehouseId(), key.getProductId()).orElse(null);
            if (balance == null && createMissing) {
                balance = new ProductStockBalanceEntity(millId, key.getWarehouseId(), key.getProductId(),
                    ZERO, ZERO);
                balance = productBalances.save(balance);
            }
            if (balance != null) locked.put(key, balance);
        }
        return locked;
    }

    public Map<PackagingBalanceKey, PackagingStockBalanceEntity> lockPackagingBalances(
        long millId, Collection<PackagingBalanceKey> requestedKeys, boolean createMissing
    ) {
        List<PackagingBalanceKey> keys = requestedKeys.stream().distinct()
            .sorted(Comparator.comparingLong(PackagingBalanceKey::getWarehouseId)
                .thenComparingLong(PackagingBalanceKey::getPackagingId))
            .toList();
        Map<PackagingBalanceKey, PackagingStockBalanceEntity> locked = new LinkedHashMap<>();
        for (PackagingBalanceKey key : keys) {
            requireMill(millId, key.getMillId());
            PackagingStockBalanceEntity balance = packagingBalances.findForUpdate(
                millId, key.getWarehouseId(), key.getPackagingId()).orElse(null);
            if (balance == null && createMissing) {
                balance = new PackagingStockBalanceEntity(millId, key.getWarehouseId(), key.getPackagingId(), 0);
                balance = packagingBalances.save(balance);
            }
            if (balance != null) locked.put(key, balance);
        }
        return locked;
    }

    private static void addRequiredTypes(Map<Long, String> requiredTypes, Collection<Long> ids, String type) {
        for (Long id : ids) {
            if (id == null) continue;
            String previous = requiredTypes.putIfAbsent(id, type);
            if (previous != null && !previous.equals(type)) {
                throw new IllegalArgumentException("A stock master cannot have multiple item types.");
            }
        }
    }

    private static void requireMill(long expectedMillId, long keyMillId) {
        if (expectedMillId != keyMillId) {
            throw new IllegalArgumentException("A stock balance key must belong to the requested mill.");
        }
    }
}
