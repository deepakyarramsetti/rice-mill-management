package com.ricemill.common.persistence.service;

import com.ricemill.common.persistence.dto.MillSettingsDtos.MillSettingsRequest;
import com.ricemill.common.persistence.dto.MillSettingsDtos.MillPrintDetails;
import com.ricemill.common.persistence.dto.MillSettingsDtos.MillSettingsResponse;
import com.ricemill.common.persistence.entity.MillSettingsEntity;
import com.ricemill.common.persistence.repository.MillSettingsJpaRepository;
import com.ricemill.security.entity.SecurityAuditLogEntity;
import com.ricemill.security.repository.SecurityAuditLogJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import java.util.Base64;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MillSettingsService {
    private static final Pattern GSTIN = Pattern.compile("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][A-Z0-9]Z[A-Z0-9]$");
    private static final Pattern IFSC = Pattern.compile("^[A-Z]{4}0[A-Z0-9]{6}$");
    private static final long MAX_LOGO_SIZE = 2 * 1024 * 1024;

    private final MillSettingsJpaRepository mills;
    private final UserJpaRepository users;
    private final SecurityAuditLogJpaRepository auditLogs;
    private final long millId;

    public MillSettingsService(MillSettingsJpaRepository mills, UserJpaRepository users,
                               SecurityAuditLogJpaRepository auditLogs,
                               @Value("${ricemill.single-mill-id:1}") long millId) {
        this.mills = mills;
        this.users = users;
        this.auditLogs = auditLogs;
        this.millId = millId;
    }

    @Transactional(readOnly = true)
    public MillSettingsResponse get() {
        return toResponse(mills.findById(millId).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mill not found.")));
    }

    @Transactional(readOnly = true)
    public MillPrintDetails printDetails() {
        MillSettingsEntity mill = mills.findById(millId).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mill not found."));
        String logoDataUrl = null;
        if (mill.getLogoData() != null && mill.getLogoData().length > 0
            && mill.getLogoContentType() != null) {
            logoDataUrl = "data:" + mill.getLogoContentType() + ";base64,"
                + Base64.getEncoder().encodeToString(mill.getLogoData());
        }
        return new MillPrintDetails(mill.getName(), mill.getAddress(), mill.getGstin(),
            mill.getStateCode(), mill.getPhone(), mill.getBankName(),
            mill.getBankAccountNumber(), mill.getBankIfsc(), logoDataUrl);
    }

    @Transactional
    public MillSettingsResponse update(MillSettingsRequest request, MultipartFile logo) {
        MillSettingsEntity mill = mills.findForUpdate(millId).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mill not found."));

        String gstin = clean(request.gstin());
        if (gstin != null) {
            gstin = gstin.toUpperCase(Locale.ROOT);
            if (!GSTIN.matcher(gstin).matches()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid 15-character GSTIN.");
            }
            if (request.stateCode() == null || !gstin.substring(0, 2).equals(request.stateCode())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "GSTIN state code must match the mill GST state.");
            }
        }
        String ifsc = clean(request.bankIfsc());
        if (ifsc != null) {
            ifsc = ifsc.toUpperCase(Locale.ROOT);
            if (!IFSC.matcher(ifsc).matches()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid 11-character IFSC.");
            }
        }
        if (logo != null && !logo.isEmpty()) {
            validateLogo(logo);
        }

        mill.setName(request.name().trim());
        mill.setAddress(clean(request.address()));
        mill.setGstin(gstin);
        mill.setStateCode(request.stateCode());
        mill.setPhone(clean(request.phone()));
        mill.setBankName(clean(request.bankName()));
        mill.setBankAccountNumber(clean(request.bankAccountNumber()));
        mill.setBankIfsc(ifsc);
        if (logo != null && !logo.isEmpty()) {
            try {
                mill.setLogoFilename(logo.getOriginalFilename());
                mill.setLogoContentType(logo.getContentType());
                mill.setLogoData(logo.getBytes());
            } catch (java.io.IOException exception) {
                throw new IllegalStateException("Could not read the uploaded logo.", exception);
            }
        }

        String actorName = SecurityContextHolder.getContext().getAuthentication().getName();
        Long actorId = users.findIdByUsername(actorName).orElse(null);
        auditLogs.save(new SecurityAuditLogEntity(millId, actorId, "MILL_SETTINGS_UPDATED", "mill",
            Long.toString(millId), null,
            "{\"name\":\"" + escape(mill.getName()) + "\",\"stateCode\":\"" + escape(mill.getStateCode()) + "\"}",
            null));
        return toResponse(mills.save(mill));
    }

    public void validateLogo(MultipartFile logo) {
        if (logo.getSize() <= 0 || logo.getSize() > MAX_LOGO_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Logo must be between 1 byte and 2 MB.");
        }
        String type = logo.getContentType();
        if (!("image/png".equals(type) || "image/jpeg".equals(type) || "image/webp".equals(type))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Logo must be a PNG, JPEG, or WebP image.");
        }
    }

    private MillSettingsResponse toResponse(MillSettingsEntity mill) {
        String logoDataUrl = null;
        if (mill.getLogoData() != null && mill.getLogoData().length > 0
            && mill.getLogoContentType() != null) {
            logoDataUrl = "data:" + mill.getLogoContentType() + ";base64,"
                + Base64.getEncoder().encodeToString(mill.getLogoData());
        }
        return new MillSettingsResponse(mill.getId(), mill.getName(), mill.getAddress(), mill.getGstin(),
            mill.getStateCode(), mill.getPhone(), mill.getBankName(), mill.getBankAccountNumber(),
            mill.getBankIfsc(), logoDataUrl);
    }

    private static String clean(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
