package com.ricemill.operations.production.repository;

import com.ricemill.operations.repository.NativeRow;
import java.util.List;
import java.util.function.Function;

public interface ProductionNativeRepositoryCustom {
    <T> List<T> query(String sql, Function<NativeRow, T> mapper, Object... parameters);
    <T> T queryForObject(String sql, Function<NativeRow, T> mapper, Object... parameters);
    int update(String sql, Object... parameters);
}
