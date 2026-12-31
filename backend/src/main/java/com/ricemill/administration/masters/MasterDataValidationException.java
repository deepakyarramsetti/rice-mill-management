package com.ricemill.administration.masters;

import java.util.Map;

public class MasterDataValidationException extends RuntimeException {
    private final Map<String, String> fieldErrors;

    public MasterDataValidationException(Map<String, String> fieldErrors) {
        super("Master data validation failed.");
        this.fieldErrors = Map.copyOf(fieldErrors);
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
