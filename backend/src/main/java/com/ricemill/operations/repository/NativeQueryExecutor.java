package com.ricemill.operations.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import org.hibernate.query.NativeQuery;

public abstract class NativeQueryExecutor {
    private final EntityManager entityManager;

    protected NativeQueryExecutor(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    protected <T> List<T> query(String sql, Function<NativeRow, T> mapper, Object... parameters) {
        List<NativeRow> rows = rows(sql, parameters);
        List<T> results = new ArrayList<>(rows.size());
        for (NativeRow row : rows) results.add(mapper.apply(row));
        return results;
    }

    protected void queryEach(String sql, Consumer<NativeRow> consumer, Object... parameters) {
        for (NativeRow row : rows(sql, parameters)) consumer.accept(row);
    }

    @SuppressWarnings("unchecked")
    protected <T> T queryForObject(String sql, Class<T> resultType, Object... parameters) {
        List<NativeRow> rows = rows(sql, parameters);
        if (rows.isEmpty()) throw new org.springframework.dao.EmptyResultDataAccessException(1);
        if (rows.size() > 1) {
            throw new org.springframework.dao.IncorrectResultSizeDataAccessException(1, rows.size());
        }
        Object result = rows.get(0).getFirstValue();
        if (result == null || resultType.isInstance(result)) return (T) result;
        if (resultType == Long.class) return (T) Long.valueOf(((Number) result).longValue());
        if (resultType == Integer.class) return (T) Integer.valueOf(((Number) result).intValue());
        if (resultType == java.math.BigDecimal.class) return (T) new java.math.BigDecimal(result.toString());
        return (T) result;
    }

    protected <T> T queryForObject(String sql, Function<NativeRow, T> mapper, Object... parameters) {
        List<NativeRow> rows = rows(sql, parameters);
        if (rows.isEmpty()) throw new org.springframework.dao.EmptyResultDataAccessException(1);
        if (rows.size() > 1) {
            throw new org.springframework.dao.IncorrectResultSizeDataAccessException(1, rows.size());
        }
        return mapper.apply(rows.get(0));
    }

    protected int update(String sql, Object... parameters) {
        Query query = entityManager.createNativeQuery(sql);
        bind(query, parameters);
        return query.executeUpdate();
    }

    private List<NativeRow> rows(String sql, Object... parameters) {
        Query query = entityManager.createNativeQuery(sql);
        bind(query, parameters);
        NativeQuery<?> nativeQuery = query.unwrap(NativeQuery.class);
        nativeQuery.setTupleTransformer((tuple, aliases) -> new NativeRow(tuple, aliases));
        @SuppressWarnings("unchecked")
        List<NativeRow> results = (List<NativeRow>) (List<?>) nativeQuery.getResultList();
        return results;
    }

    private static void bind(Query query, Object[] parameters) {
        for (int index = 0; index < parameters.length; index++) {
            query.setParameter(index + 1, parameters[index]);
        }
    }
}
