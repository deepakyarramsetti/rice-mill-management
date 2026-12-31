package com.ricemill.common.persistence.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ricemill.common.persistence.dto.MillSettingsDtos.MillSettingsRequest;
import com.ricemill.common.persistence.dto.MillSettingsDtos.MillPrintDetails;
import com.ricemill.common.persistence.entity.MillSettingsEntity;
import com.ricemill.common.persistence.repository.MillSettingsJpaRepository;
import com.ricemill.security.repository.SecurityAuditLogJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

class MillSettingsServiceTest {
    private final MillSettingsJpaRepository mills = mock(MillSettingsJpaRepository.class);
    private final UserJpaRepository users = mock(UserJpaRepository.class);
    private final SecurityAuditLogJpaRepository auditLogs = mock(SecurityAuditLogJpaRepository.class);
    private final MillSettingsService service = new MillSettingsService(mills, users, auditLogs, 1);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsGstinWhoseStateCodeDoesNotMatchMillState() {
        MillSettingsEntity mill = mock(MillSettingsEntity.class);
        when(mills.findForUpdate(1)).thenReturn(Optional.of(mill));
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("admin", null, java.util.List.of()));
        MillSettingsRequest request = request("27");

        assertThrows(ResponseStatusException.class, () ->
            service.update(request, null));
    }

    @Test
    void rejectsUnsupportedLogoType() {
        MillSettingsEntity mill = mock(MillSettingsEntity.class);
        when(mills.findForUpdate(1)).thenReturn(Optional.of(mill));
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("admin", null, java.util.List.of()));
        MockMultipartFile logo = new MockMultipartFile(
            "logo", "logo.gif", "image/gif", new byte[] { 1, 2, 3 });

        assertThrows(ResponseStatusException.class, () ->
            service.update(request("27", "27ABCDE1234F1Z5"), logo));
    }

    @Test
    void rejectsLogoOverTwoMegabytes() {
        MillSettingsEntity mill = mock(MillSettingsEntity.class);
        when(mills.findForUpdate(1)).thenReturn(Optional.of(mill));
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("admin", null, java.util.List.of()));
        MockMultipartFile logo = new MockMultipartFile(
            "logo", "logo.png", "image/png", new byte[2 * 1024 * 1024 + 1]);

        assertThrows(ResponseStatusException.class, () ->
            service.update(request("27", "27ABCDE1234F1Z5"), logo));
    }

    @Test
    void printDetailsContainsDocumentFieldsWithoutAdminFields() {
        MillSettingsEntity mill = mock(MillSettingsEntity.class);
        when(mill.getName()).thenReturn("Green Rice Mill");
        when(mill.getAddress()).thenReturn("Test Road");
        when(mill.getGstin()).thenReturn("27ABCDE1234F1Z5");
        when(mill.getStateCode()).thenReturn("27");
        when(mill.getPhone()).thenReturn("9999999999");
        when(mill.getBankName()).thenReturn("Test Bank");
        when(mill.getBankAccountNumber()).thenReturn("1234567890");
        when(mill.getBankIfsc()).thenReturn("TEST0001234");
        when(mill.getLogoData()).thenReturn(new byte[] { 1, 2, 3 });
        when(mill.getLogoContentType()).thenReturn("image/png");
        when(mills.findById(1L)).thenReturn(Optional.of(mill));

        MillPrintDetails details = service.printDetails();

        org.junit.jupiter.api.Assertions.assertEquals("Green Rice Mill", details.name());
        org.junit.jupiter.api.Assertions.assertEquals("27ABCDE1234F1Z5", details.gstin());
        org.junit.jupiter.api.Assertions.assertTrue(details.logoDataUrl().startsWith("data:image/png;base64"));
    }

    private MillSettingsRequest request(String stateCode) {
        return request(stateCode, "29ABCDE1234F1Z5");
    }

    private MillSettingsRequest request(String stateCode, String gstin) {
        return new MillSettingsRequest("Test Mill", "Mill Address", gstin, stateCode,
            "9999999999", "Test Bank", "1234567890", "TEST0001234");
    }
}
