package com.ricemill.administration.masters.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ricemill.administration.masters.dto.MasterPage;
import com.ricemill.administration.masters.dto.MasterRecord;
import com.ricemill.administration.masters.dto.MasterRecordRequest;
import com.ricemill.administration.masters.entity.MasterRecordEntity;
import com.ricemill.administration.masters.repository.MasterAuditLogJpaRepository;
import com.ricemill.administration.masters.repository.MasterRecordJpaRepository;
import com.ricemill.administration.masters.MasterDataValidationException;
import com.ricemill.common.persistence.repository.MillJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import java.math.BigDecimal;
import java.time.format.DateTimeParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MasterDataService {
    private static final long MILL_ID = 1L;
    private static final Pattern VEHICLE_NUMBER = Pattern.compile("^[A-Z]{2}\\d{1,2}[A-Z]{1,3}\\d{1,4}$");
    private static final Pattern IFSC = Pattern.compile("^[A-Z]{4}0[A-Z0-9]{6}$");
    private static final Pattern GSTIN = Pattern.compile("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][A-Z0-9]Z[A-Z0-9]$");
    private static final Map<String, String> FILTER_FIELDS = Map.of(
        "SUPPLIER", "supplierType",
        "BROKER", "commissionBasis",
        "CUSTOMER", "customerType",
        "PRODUCT", "category",
        "PACKAGING", "materialType",
        "WAREHOUSE", "warehouseType",
        "VEHICLE", "ownershipType",
        "MILLING_CONFIGURATION", "configurationType"
    );
    private static final Map<String, Set<String>> DETAIL_FIELDS = Map.ofEntries(
        Map.entry("SUPPLIER", Set.of("supplierType", "mobile", "address", "village", "mandal", "district", "state",
            "gstNumber", "bankName", "bankAccountNumber", "ifsc", "remarks")),
        Map.entry("BROKER", Set.of("mobile", "address", "commissionBasis", "commissionRate", "defaultCommissionRate", "remarks")),
        Map.entry("CUSTOMER", Set.of("customerType", "mobile", "address", "state", "gstNumber", "creditLimit",
            "paymentTermsDays", "remarks")),
        Map.entry("PRODUCT", Set.of("category", "unit", "hsnCode", "taxRate", "minimumStockKg",
            "defaultWarehouseCode", "bagWeightsKg", "varietyCode", "gradeCode", "remarks")),
        Map.entry("PACKAGING", Set.of("materialType", "bagWeightKg", "remarks")),
        Map.entry("WAREHOUSE", Set.of("warehouseType", "capacityKg", "location", "remarks")),
        Map.entry("VEHICLE", Set.of("ownershipType", "vehicleNumber", "ownerName", "mobile", "remarks")),
        Map.entry("MACHINE", Set.of("productionLine", "capacityKgPerHour", "remarks")),
        Map.entry("VARIETY", Set.of("origin", "season", "remarks")),
        Map.entry("GRADE", Set.of("productCode", "qualityDescription", "remarks")),
        Map.entry("CHARGE_TYPE", Set.of("rateBasis", "rate", "borneBy", "remarks")),
        Map.entry("DEDUCTION_RULE", Set.of("deductionType", "calculationBasis", "value", "unit", "remarks")),
        Map.entry("EXPENSE_CATEGORY", Set.of("remarks")),
        Map.entry("PAYMENT_MODE", Set.of("remarks")),
        Map.entry("UNIT_CONVERSION", Set.of("fromUnit", "toUnit", "conversionFactor", "remarks")),
        Map.entry("MILLING_CONFIGURATION", Set.of("configurationType", "processStage", "sequenceOrder",
            "tolerancePercent", "toleranceKg", "remarks")),
        Map.entry("TAX_RULE", Set.of("productCode", "taxRate", "effectiveFrom", "effectiveTo", "remarks"))
    );
    private static final Map<String, Set<String>> ENUM_VALUES = Map.ofEntries(
        Map.entry("supplierType", Set.of("FARMER", "BROKER", "PADDY_SUPPLIER", "OTHER")),
        Map.entry("customerType", Set.of("RETAILER", "WHOLESALER", "DISTRIBUTOR", "OTHER")),
        Map.entry("category", Set.of("PADDY", "RICE", "BYPRODUCT")),
        Map.entry("unit", Set.of("KG", "QUINTAL", "TON", "BAG")),
        Map.entry("materialType", Set.of("GUNNY_BAG", "PP_BAG", "OTHER")),
        Map.entry("warehouseType", Set.of("PADDY_GODOWN", "PADDY_YARD", "RICE_GODOWN", "RICE_BAG_STORAGE",
            "HUSK_STORAGE", "BRAN_STORAGE", "DISPATCH_AREA", "PACKAGING_STORE")),
        Map.entry("ownershipType", Set.of("OWN", "THIRD_PARTY")),
        Map.entry("commissionBasis", Set.of("PER_QUINTAL", "PER_KG", "PERCENTAGE")),
        Map.entry("rateBasis", Set.of("FIXED", "PER_KG", "PER_QUINTAL", "PERCENTAGE")),
        Map.entry("borneBy", Set.of("MILL", "SUPPLIER", "CUSTOMER")),
        Map.entry("deductionType", Set.of("BAG", "GUNNY", "QUALITY", "OTHER")),
        Map.entry("calculationBasis", Set.of("FIXED", "PER_BAG", "PER_KG", "PERCENTAGE")),
        Map.entry("fromUnit", Set.of("KG", "QUINTAL", "TON", "BAG", "PIECE")),
        Map.entry("toUnit", Set.of("KG", "QUINTAL", "TON", "BAG", "PIECE")),
        Map.entry("configurationType", Set.of("PRODUCTION_TOLERANCE", "PROCESS_STAGE"))
    );

    private final MasterRecordJpaRepository masterRecords;
    private final MasterAuditLogJpaRepository auditLogs;
    private final MillJpaRepository mills;
    private final UserJpaRepository users;
    private final ObjectMapper objectMapper;

    public MasterDataService(MasterRecordJpaRepository masterRecords, MasterAuditLogJpaRepository auditLogs,
                             MillJpaRepository mills, UserJpaRepository users, ObjectMapper objectMapper) {
        this.masterRecords = masterRecords;
        this.auditLogs = auditLogs;
        this.mills = mills;
        this.users = users;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public MasterPage list(String type, int page, int size, String search, Boolean active, String filterValue) {
        String normalizedType = normalizeType(type);
        String term = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String pattern = "%" + term + "%";
        String filterField = FILTER_FIELDS.get(normalizedType);
        String normalizedFilter = filterValue == null || filterValue.isBlank()
            ? null : filterValue.trim().toUpperCase(Locale.ROOT);
        if (normalizedFilter != null && filterField == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtering by type is not supported for this master.");
        }
        String filterPath = filterField == null ? null : "$." + filterField;
        long count = masterRecords.countPage(MILL_ID, normalizedType, pattern, active, filterPath, normalizedFilter);
        List<MasterRecord> records = masterRecords.findPage(MILL_ID, normalizedType, pattern, active, filterPath,
            normalizedFilter, size, (long) page * size).stream().map(this::toRecord).toList();
        return new MasterPage(records, page, size, count, count == 0 ? 0 : (int) Math.ceil((double) count / size));
    }

    @Transactional(readOnly = true)
    public MasterRecord get(String type, long id) {
        return findRecord(normalizeType(type), id);
    }

    @Transactional
    public MasterRecord create(String type, MasterRecordRequest request) {
        String normalizedType = normalizeType(type);
        validate(normalizedType, null, request.details(), request.active());
        long actorId = currentUserId();
        MasterRecordEntity entity;
        try {
            entity = masterRecords.saveAndFlush(new MasterRecordEntity(MILL_ID, normalizedType,
                request.code().trim().toUpperCase(Locale.ROOT), request.name().trim(), request.details(),
                request.active(), actorId));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A master with this code already exists.");
        }
        audit("MASTER_CREATED", normalizedType, entity.getId(), null, request.code(), request.name(),
            request.details(), request.active(), actorId);
        return findRecord(normalizedType, entity.getId());
    }

    @Transactional
    public MasterRecord update(String type, long id, MasterRecordRequest request) {
        String normalizedType = normalizeType(type);
        validate(normalizedType, id, request.details(), request.active());
        MasterRecord previous = findRecord(normalizedType, id);
        if (previous.version() != request.version()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This master was changed by another user. Reload before saving.");
        }
        long actorId = currentUserId();
        try {
            int changed = masterRecords.updateVersioned(id, MILL_ID, normalizedType, request.version(),
                request.code().trim().toUpperCase(Locale.ROOT), request.name().trim(), toJson(request.details()),
                request.active(), actorId);
            if (changed != 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This master was changed by another user. Reload before saving.");
            }
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A master with this code already exists.");
        }
        audit("MASTER_UPDATED", normalizedType, id, previous, request.code(), request.name(), request.details(),
            request.active(), actorId);
        return findRecord(normalizedType, id);
    }

    @Transactional
    public void softDelete(String type, long id) {
        String normalizedType = normalizeType(type);
        MasterRecord previous = findRecord(normalizedType, id);
        long actorId = currentUserId();
        int changed = masterRecords.softDeleteVersioned(id, MILL_ID, normalizedType, previous.version(), actorId);
        if (changed != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This master was changed by another user. Reload before deleting.");
        }
        audit("MASTER_SOFT_DELETED", normalizedType, id, previous, previous.code(), previous.name(),
            previous.details(), false, actorId);
    }

    public static boolean supportedType(String type) {
        return type != null && DETAIL_FIELDS.containsKey(type.toUpperCase(Locale.ROOT));
    }

    public static Set<String> supportedTypes() {
        return DETAIL_FIELDS.keySet();
    }

    private void validate(String type, Long recordId, Map<String, Object> details, boolean active) {
        Map<String, String> errors = new HashMap<>();
        Set<String> allowed = DETAIL_FIELDS.get(type);
        for (String field : details.keySet()) {
            if (!allowed.contains(field)) errors.put("details." + field, "This field is not supported for " + type + ".");
        }
        for (String field : requiredFields(type)) {
            if (blank(details.get(field))) errors.put("details." + field, "This field is required.");
        }
        if ("BROKER".equals(type) && blank(details.get("commissionRate"))
            && blank(details.get("defaultCommissionRate"))) {
            errors.put("details.commissionRate", "Set an agreed commission rate or a default rate.");
        }
        for (Map.Entry<String, Set<String>> entry : ENUM_VALUES.entrySet()) {
            Object value = details.get(entry.getKey());
            if (value != null && !blank(value) && !entry.getValue().contains(value.toString().toUpperCase(Locale.ROOT))) {
                errors.put("details." + entry.getKey(), "Choose one of the supported values.");
            }
        }
        validateNumbers(type, details, errors);
        validateCommonDetails(details, errors);
        if (type.equals("MILLING_CONFIGURATION")) validateMillingConfiguration(details, errors);
        if (type.equals("TAX_RULE")) validateTaxRule(recordId, details, active, errors);
        if (type.equals("VEHICLE")) {
            String registration = stringValue(details.get("vehicleNumber"));
            if (registration != null && !VEHICLE_NUMBER.matcher(registration.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT)).matches()) {
                errors.put("details.vehicleNumber", "Enter a valid Indian vehicle registration number.");
            }
        }
        String gst = stringValue(details.get("gstNumber"));
        if (gst != null && !GSTIN.matcher(gst.toUpperCase(Locale.ROOT)).matches()) {
            errors.put("details.gstNumber", "Enter a valid 15-character GSTIN.");
        }
        String ifsc = stringValue(details.get("ifsc"));
        if (ifsc != null && !IFSC.matcher(ifsc.toUpperCase(Locale.ROOT)).matches()) {
            errors.put("details.ifsc", "Enter a valid IFSC code.");
        }
        if (type.equals("PRODUCT")) {
            String category = stringValue(details.get("category"));
            String unit = stringValue(details.get("unit"));
            if ("PACKAGING".equals(category)) errors.put("details.category", "Use the Packaging Materials master for piece-counted items.");
            if ("PIECE".equals(unit)) errors.put("details.unit", "Products use weight or bag units; packaging is counted in pieces.");
            validateBagWeights(details.get("bagWeightsKg"), errors);
            validateReference("WAREHOUSE", details.get("defaultWarehouseCode"), "details.defaultWarehouseCode", errors);
            validateReference("VARIETY", details.get("varietyCode"), "details.varietyCode", errors);
            validateReference("GRADE", details.get("gradeCode"), "details.gradeCode", errors);
        }
        if (type.equals("GRADE")) validateReference("PRODUCT", details.get("productCode"), "details.productCode", errors);
        if (!errors.isEmpty()) throw new MasterDataValidationException(errors);
    }

    private void validateNumbers(String type, Map<String, Object> details, Map<String, String> errors) {
        Set<String> numeric = switch (type) {
            case "BROKER" -> Set.of("commissionRate", "defaultCommissionRate");
            case "CUSTOMER" -> Set.of("creditLimit", "paymentTermsDays");
            case "PRODUCT" -> Set.of("taxRate", "minimumStockKg");
            case "PACKAGING" -> Set.of("bagWeightKg");
            case "WAREHOUSE" -> Set.of("capacityKg");
            case "MACHINE" -> Set.of("capacityKgPerHour");
            case "CHARGE_TYPE" -> Set.of("rate");
            case "DEDUCTION_RULE" -> Set.of("value");
            case "UNIT_CONVERSION" -> Set.of("conversionFactor");
            case "MILLING_CONFIGURATION" -> Set.of("sequenceOrder", "tolerancePercent", "toleranceKg");
            case "TAX_RULE" -> Set.of("taxRate");
            default -> Set.of();
        };
        for (String field : numeric) {
            Object value = details.get(field);
            if (blank(value)) continue;
            BigDecimal number;
            try {
                number = new BigDecimal(value.toString());
            } catch (NumberFormatException exception) {
                errors.put("details." + field, "Enter a valid number.");
                continue;
            }
            if (number.signum() < 0 || (field.equals("conversionFactor") || field.startsWith("capacity")
                || field.equals("bagWeightKg") || field.equals("sequenceOrder")) && number.signum() == 0) {
                errors.put("details." + field, "Enter a positive value.");
            }
            boolean percentage = field.equals("taxRate") || field.equals("tolerancePercent")
                || (field.endsWith("CommissionRate")
                    && "PERCENTAGE".equalsIgnoreCase(stringValue(details.get("commissionBasis"))))
                || (field.equals("rate") && "PERCENTAGE".equalsIgnoreCase(stringValue(details.get("rateBasis"))))
                || (field.equals("value")
                    && "PERCENTAGE".equalsIgnoreCase(stringValue(details.get("calculationBasis"))));
            if (number.compareTo(BigDecimal.valueOf(100)) > 0 && percentage) {
                errors.put("details." + field, "Percentage values cannot exceed 100.");
            }
        }
        if (details.containsKey("paymentTermsDays")) validateInteger(details.get("paymentTermsDays"), "paymentTermsDays", errors);
        if (details.containsKey("sequenceOrder")) validateInteger(details.get("sequenceOrder"), "sequenceOrder", errors);
    }

    private void validateCommonDetails(Map<String, Object> details, Map<String, String> errors) {
        for (String field : List.of("mobile")) {
            String value = stringValue(details.get(field));
            if (value != null && !value.matches("\\+?[0-9]{10,15}")) {
                errors.put("details." + field, "Enter a valid phone number.");
            }
        }
        for (String field : List.of("hsnCode")) {
            String value = stringValue(details.get(field));
            if (value != null && !value.matches("[0-9]{4,8}")) {
                errors.put("details." + field, "HSN code must contain 4 to 8 digits.");
            }
        }
    }

    private void validateBagWeights(Object value, Map<String, String> errors) {
        if (value == null) return;
        if (!(value instanceof List<?> weights) || weights.isEmpty()) {
            errors.put("details.bagWeightsKg", "Enter one or more configurable bag weights.");
            return;
        }
        for (Object weight : weights) {
            try {
                if (new BigDecimal(weight.toString()).signum() <= 0) {
                    errors.put("details.bagWeightsKg", "Bag weights must be positive.");
                    return;
                }
            } catch (NumberFormatException exception) {
                errors.put("details.bagWeightsKg", "Enter valid numeric bag weights.");
                return;
            }
        }
    }

    private void validateInteger(Object value, String field, Map<String, String> errors) {
        try {
            if (new BigDecimal(value.toString()).stripTrailingZeros().scale() > 0) {
                errors.put("details." + field, "Enter a whole number.");
            }
        } catch (NumberFormatException exception) {
            errors.put("details." + field, "Enter a valid whole number.");
        }
    }

    private List<String> requiredFields(String type) {
        return switch (type) {
            case "SUPPLIER" -> List.of("supplierType");
            case "BROKER" -> List.of("commissionBasis");
            case "CUSTOMER" -> List.of("customerType");
            case "PRODUCT" -> List.of("category", "unit", "hsnCode");
            case "PACKAGING" -> List.of("materialType");
            case "WAREHOUSE" -> List.of("warehouseType", "capacityKg");
            case "VEHICLE" -> List.of("ownershipType", "vehicleNumber");
            case "MACHINE" -> List.of("productionLine");
            case "CHARGE_TYPE" -> List.of("rateBasis", "rate", "borneBy");
            case "DEDUCTION_RULE" -> List.of("deductionType", "calculationBasis", "value");
            case "GRADE" -> List.of("productCode");
            case "UNIT_CONVERSION" -> List.of("fromUnit", "toUnit", "conversionFactor");
            case "MILLING_CONFIGURATION" -> List.of("configurationType");
            case "TAX_RULE" -> List.of("productCode", "taxRate", "effectiveFrom");
            default -> List.of();
        };
    }

    private void validateMillingConfiguration(Map<String, Object> details, Map<String, String> errors) {
        String configurationType = stringValue(details.get("configurationType"));
        if ("PRODUCTION_TOLERANCE".equalsIgnoreCase(configurationType)
            && blank(details.get("tolerancePercent")) && blank(details.get("toleranceKg"))) {
            errors.put("details.tolerancePercent", "Enter a configured percentage or kilogram tolerance.");
        }
        if ("PROCESS_STAGE".equalsIgnoreCase(configurationType)) {
            if (blank(details.get("processStage"))) errors.put("details.processStage", "A process-stage name is required.");
            if (blank(details.get("sequenceOrder"))) errors.put("details.sequenceOrder", "Process-stage order is required.");
        }
    }

    private void validateTaxRule(Long recordId, Map<String, Object> details, boolean active, Map<String, String> errors) {
        validateReference("PRODUCT", details.get("productCode"), "details.productCode", errors);
        LocalDate startsOn = parseDate(details.get("effectiveFrom"), "effectiveFrom", true, errors);
        LocalDate endsOn = parseDate(details.get("effectiveTo"), "effectiveTo", false, errors);
        if (startsOn != null && endsOn != null && endsOn.isBefore(startsOn)) {
            errors.put("details.effectiveTo", "The end date must be on or after the effective date.");
        }
        if (!active || startsOn == null || errors.containsKey("details.effectiveFrom")
            || errors.containsKey("details.productCode") || blank(details.get("productCode"))) return;

        String endBoundary = endsOn == null ? "9999-12-31" : endsOn.toString();
        mills.findForUpdate(MILL_ID);
        long overlappingRules = masterRecords.countOverlappingTaxRules(MILL_ID,
            details.get("productCode").toString().trim().toUpperCase(Locale.ROOT),
            startsOn.toString(), endBoundary, recordId);
        if (overlappingRules > 0) {
            errors.put("details.effectiveFrom", "Tax-rule effective dates cannot overlap for the same product.");
        }
    }

    private LocalDate parseDate(Object value, String field, boolean required, Map<String, String> errors) {
        if (blank(value)) {
            if (required) errors.put("details." + field, "This field is required.");
            return null;
        }
        try {
            return LocalDate.parse(value.toString());
        } catch (DateTimeParseException exception) {
            errors.put("details." + field, "Enter a valid date in YYYY-MM-DD format.");
            return null;
        }
    }

    private void validateReference(String type, Object code, String field, Map<String, String> errors) {
        if (blank(code)) return;
        if (masterRecords.findActiveIdByCode(MILL_ID, type, code.toString().trim().toUpperCase(Locale.ROOT)).isEmpty()) {
            errors.put(field, "Select an active " + type.toLowerCase(Locale.ROOT) + ".");
        }
    }

    private MasterRecord findRecord(String type, long id) {
        return masterRecords.findVisibleById(id, MILL_ID, type).map(this::toRecord)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Master not found."));
    }

    private MasterRecord toRecord(MasterRecordEntity entity) {
        return new MasterRecord(entity.getId(), entity.getRecordType(), entity.getCode(), entity.getName(),
            entity.getDetails(), entity.isActive(), entity.getVersion(), entity.getCreatedAt(), entity.getUpdatedAt());
    }

    private void audit(String action, String type, long id, MasterRecord previous, String code, String name,
                       Map<String, Object> details, boolean active, long actorId) {
        String previousJson = previous == null ? null : toJson(Map.of("code", previous.code(), "name", previous.name(),
            "details", previous.details(), "active", previous.active()));
        String newJson = toJson(Map.of("code", code.trim().toUpperCase(Locale.ROOT), "name", name.trim(),
            "details", details, "active", active));
        auditLogs.insertMasterAudit(MILL_ID, actorId, action, type, Long.toString(id), previousJson, newJson);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("The master data could not be encoded.", exception);
        }
    }

    private long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("An authenticated user is required.");
        }
        return users.findIdByUsername(authentication.getName())
            .orElseThrow(() -> new AccessDeniedException("An active user is required."));
    }

    private String normalizeType(String type) {
        if (!supportedType(type)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown master type.");
        return type.toUpperCase(Locale.ROOT);
    }

    private String stringValue(Object value) {
        if (value == null) return null;
        String result = value.toString().trim();
        return result.isEmpty() ? null : result;
    }

    private boolean blank(Object value) {
        return stringValue(value) == null;
    }

}
