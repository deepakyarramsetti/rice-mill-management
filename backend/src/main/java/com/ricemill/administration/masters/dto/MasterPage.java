package com.ricemill.administration.masters.dto;

import java.util.List;

public record MasterPage(List<MasterRecord> items, int page, int size, long totalElements, int totalPages) {}
