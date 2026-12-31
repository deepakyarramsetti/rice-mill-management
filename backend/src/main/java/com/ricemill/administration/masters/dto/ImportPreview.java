package com.ricemill.administration.masters.dto;

import java.util.List;

public record ImportPreview(long batchId, int rowCount, int validRows, int errorRows, List<ImportRow> rows,
                            boolean canCommit) {}
