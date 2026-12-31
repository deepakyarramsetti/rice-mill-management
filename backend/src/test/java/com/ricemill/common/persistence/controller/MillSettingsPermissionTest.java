package com.ricemill.common.persistence.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ricemill.common.persistence.dto.MillSettingsDtos.MillPrintDetails;
import com.ricemill.common.persistence.service.MillSettingsService;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

class MillSettingsPermissionTest {
    @Test
    void adminMillSettingsEditingRequiresUserManage() throws Exception {
        PreAuthorize annotation = MillSettingsController.class.getAnnotation(PreAuthorize.class);

        assertEquals("hasAuthority('USER_MANAGE')", annotation.value());
    }

    @Test
    void printDetailsAllowsPurchaseViewAndSalesView() throws Exception {
        Method method = MillPrintDetailsController.class.getMethod("printDetails");
        PreAuthorize annotation = method.getAnnotation(PreAuthorize.class);
        String expression = annotation.value();

        assertTrue(expression.contains("PURCHASE_VIEW"));
        assertTrue(expression.contains("SALES_VIEW"));
        assertTrue(expression.contains("hasAnyAuthority"));
    }
}
