package com.ricemill.procurement.repository;

import java.util.List;
import java.util.Map;

public interface NativeSqlAccess {
    <T> List<T> query(String sql, RowMapper<T> mapper, Object... parameters);

    <T> T queryForObject(String sql, Class<T> resultType, Object... parameters);

    <T> T queryForObject(String sql, RowMapper<T> mapper, Object... parameters);

    List<Map<String, Object>> queryForList(String sql, Object... parameters);

    int update(String sql, Object... parameters);

    @FunctionalInterface
    interface RowMapper<T> {
        T mapRow(NativeRow row, int rowNumber);
    }
}
