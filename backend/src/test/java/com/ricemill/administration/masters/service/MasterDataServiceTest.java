package com.ricemill.administration.masters.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ricemill.administration.masters.MasterDataValidationException;
import com.ricemill.administration.masters.repository.MasterAuditLogJpaRepository;
import com.ricemill.administration.masters.repository.MasterRecordJpaRepository;
import com.ricemill.common.persistence.repository.MillJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MasterDataServiceTest {
    private final MasterDataService service = new MasterDataService(
        mock(MasterRecordJpaRepository.class),
        mock(MasterAuditLogJpaRepository.class),
        mock(MillJpaRepository.class),
        mock(UserJpaRepository.class),
        new ObjectMapper()
    );

    @Test
    void rejectsVehicleNumbersThatDoNotMatchIndianRegistrationFormat() {
        MasterDataValidationException exception = assertThrows(MasterDataValidationException.class,
            () -> service.create("VEHICLE", request("AP-INVALID", Map.of(
                "ownershipType", "OWN", "vehicleNumber", "NOT-A-REGISTRATION"
            ))));

        assertEquals("Enter a valid Indian vehicle registration number.",
            exception.fieldErrors().get("details.vehicleNumber"));
    }

    @Test
    void rejectsUnsupportedSupplierTypes() {
        MasterDataValidationException exception = assertThrows(MasterDataValidationException.class,
            () -> service.create("SUPPLIER", request("SUP-1", Map.of("supplierType", "UNKNOWN"))));

        assertEquals("Choose one of the supported values.", exception.fieldErrors().get("details.supplierType"));
    }

    @Test
    void requiresAnExplicitToleranceForToleranceConfiguration() {
        MasterDataValidationException exception = assertThrows(MasterDataValidationException.class,
            () -> service.create("MILLING_CONFIGURATION", request("CFG-1", Map.of(
                "configurationType", "PRODUCTION_TOLERANCE"
            ))));

        assertEquals("Enter a configured percentage or kilogram tolerance.",
            exception.fieldErrors().get("details.tolerancePercent"));
    }

    @Test
    void requiresEffectiveDatesForTaxRules() {
        MasterDataValidationException exception = assertThrows(MasterDataValidationException.class,
            () -> service.create("TAX_RULE", request("TAX-1", Map.of("taxRate", 5))));

        assertEquals("This field is required.", exception.fieldErrors().get("details.productCode"));
        assertEquals("This field is required.", exception.fieldErrors().get("details.effectiveFrom"));
    }

    @Test
    void exposesAllSupportedPhaseTwoMasterTypes() {
        assertEquals(17, MasterDataService.supportedTypes().size());
    }

    private com.ricemill.administration.masters.dto.MasterRecordRequest request(String code, Map<String, Object> details) {
        return new com.ricemill.administration.masters.dto.MasterRecordRequest(code, "Test master", details, true, 0);
    }
}
