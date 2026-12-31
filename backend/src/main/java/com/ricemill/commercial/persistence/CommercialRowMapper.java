package com.ricemill.commercial.persistence;

@FunctionalInterface
public interface CommercialRowMapper<T> {
    T map(CommercialRow row, int rowNumber);
}
