package com.ricemill.operations.production.repository;

import com.ricemill.operations.repository.NativeQueryExecutor;
import com.ricemill.operations.repository.NativeRow;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.function.Function;

public class ProductionNativeRepositoryCustomImpl extends NativeQueryExecutor implements ProductionNativeRepositoryCustom {
    public ProductionNativeRepositoryCustomImpl(EntityManager entityManager) {
        super(entityManager);
    }

    @Override public <T> List<T> query(String sql, Function<NativeRow, T> mapper, Object... parameters) {
        return super.query(sql, mapper, parameters);
    }
    @Override public <T> T queryForObject(String sql, Function<NativeRow, T> mapper, Object... parameters) {
        return super.queryForObject(sql, mapper, parameters);
    }
    @Override public int update(String sql, Object... parameters) {
        return super.update(sql, parameters);
    }
}
