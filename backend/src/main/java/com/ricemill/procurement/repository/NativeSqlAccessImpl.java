package com.ricemill.procurement.repository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import jakarta.persistence.EntityManager;
import org.hibernate.query.NativeQuery;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.support.SQLErrorCodeSQLExceptionTranslator;
import org.springframework.jdbc.support.SQLExceptionTranslator;

public class NativeSqlAccessImpl implements NativeSqlAccess {
    private final EntityManager entityManager;
    private final SQLExceptionTranslator exceptionTranslator;

    public NativeSqlAccessImpl(EntityManager entityManager, DataSource dataSource) {
        this.entityManager = entityManager;
        this.exceptionTranslator = new SQLErrorCodeSQLExceptionTranslator(dataSource);
    }

    @Override
    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... parameters) {
        List<NativeRow> rows;
        try {
            rows = nativeQuery(sql, parameters).unwrap(NativeQuery.class)
                .setTupleTransformer((tuple, aliases) -> new NativeRow(tuple, aliases))
                .getResultList();
        } catch (RuntimeException exception) {
            throw translate(exception, sql);
        }
        List<T> results = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            results.add(mapper.mapRow(rows.get(index), index));
        }
        return results;
    }
    @Override
    public <T> T queryForObject(String sql, Class<T> resultType, Object... parameters) {
        List<?> results;
        try {
            results = nativeQuery(sql, parameters).getResultList();
        } catch (RuntimeException exception) {
            throw translate(exception, sql);
        }
        if (results.isEmpty()) throw new EmptyResultDataAccessException(1);
        if (results.size() > 1) throw new org.springframework.dao.IncorrectResultSizeDataAccessException(1, results.size());
        Object value = results.get(0);
        if (value == null || resultType.isInstance(value)) return resultType.cast(value);
        if (value instanceof Number number && Number.class.isAssignableFrom(resultType)) {
            return convertNumber(number, resultType);
        }
        return resultType.cast(value);
    }

    @Override
    public <T> T queryForObject(String sql, RowMapper<T> mapper, Object... parameters) {
        List<T> results = query(sql, mapper, parameters);
        if (results.isEmpty()) throw new EmptyResultDataAccessException(1);
        if (results.size() > 1) throw new org.springframework.dao.IncorrectResultSizeDataAccessException(1, results.size());
        return results.get(0);
    }

    @Override
    public List<Map<String, Object>> queryForList(String sql, Object... parameters) {
        return query(sql, (row, rowNumber) -> row.asMap(), parameters);
    }

    @Override
    public int update(String sql, Object... parameters) {
        try {
            return nativeQuery(sql, parameters).executeUpdate();
        } catch (RuntimeException exception) {
            throw translate(exception, sql);
        }
    }

    private jakarta.persistence.Query nativeQuery(String sql, Object[] parameters) {
        jakarta.persistence.Query query = entityManager.createNativeQuery(positionParameters(sql));
        for (int index = 0; index < parameters.length; index++) {
            Object parameter = parameters[index];
            if (parameter instanceof java.time.Instant instant) {
                parameter = java.sql.Timestamp.from(instant);
            }
            query.setParameter(index + 1, parameter);
        }
        return query;
    }

    private static String positionParameters(String sql) {
        StringBuilder positioned = new StringBuilder(sql.length() + 16);
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        int parameterIndex = 0;
        for (int index = 0; index < sql.length(); index++) {
            char current = sql.charAt(index);
            if (current == '\'' && !inDoubleQuote) {
                positioned.append(current);
                if (inSingleQuote && index + 1 < sql.length() && sql.charAt(index + 1) == '\'') {
                    positioned.append(sql.charAt(++index));
                } else {
                    inSingleQuote = !inSingleQuote;
                }
            } else if (current == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
                positioned.append(current);
            } else if (current == '?' && !inSingleQuote && !inDoubleQuote) {
                positioned.append('?').append(++parameterIndex);
            } else {
                positioned.append(current);
            }
        }
        return positioned.toString();
    }

    private RuntimeException translate(RuntimeException exception, String sql) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof SQLException sqlException) {
                RuntimeException translated = exceptionTranslator.translate("Native repository query", sql, sqlException);
                return translated == null ? exception : translated;
            }
            current = current.getCause();
        }
        return exception;
    }

    @SuppressWarnings("unchecked")
    private static <T> T convertNumber(Number number, Class<T> resultType) {
        if (resultType == Long.class) return (T) Long.valueOf(number.longValue());
        if (resultType == Integer.class) return (T) Integer.valueOf(number.intValue());
        if (resultType == Short.class) return (T) Short.valueOf(number.shortValue());
        if (resultType == Double.class) return (T) Double.valueOf(number.doubleValue());
        if (resultType == Float.class) return (T) Float.valueOf(number.floatValue());
        if (resultType == java.math.BigDecimal.class) return (T) new java.math.BigDecimal(number.toString());
        throw new IllegalArgumentException("Unsupported native result type: " + resultType.getName());
    }

}
