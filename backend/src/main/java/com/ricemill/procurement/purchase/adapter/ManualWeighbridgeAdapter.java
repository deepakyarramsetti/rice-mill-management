package com.ricemill.procurement.purchase.adapter;

import com.ricemill.procurement.purchase.rules.PurchaseRules;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ManualWeighbridgeAdapter implements WeighbridgeAdapter {
    @Override
    public WeighmentReading capture(BigDecimal weightKg, String weightType) {
        if (weightType == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A positive weight and LOADED/EMPTY weight type are required.");
        }
        BigDecimal normalizedWeight = PurchaseRules.normalizeWeight(weightKg);
        String normalizedType = weightType.trim().toUpperCase(Locale.ROOT);
        if (!"LOADED".equals(normalizedType) && !"EMPTY".equals(normalizedType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Weight type must be LOADED or EMPTY.");
        }
        return new WeighmentReading(normalizedWeight, normalizedType);
    }
}
