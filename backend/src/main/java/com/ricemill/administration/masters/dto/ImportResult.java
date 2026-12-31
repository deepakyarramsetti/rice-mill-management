package com.ricemill.administration.masters.dto;

public record ImportResult(long batchId, int importedRows, String status) {}
