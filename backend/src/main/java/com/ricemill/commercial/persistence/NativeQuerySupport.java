package com.ricemill.commercial.persistence;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.query.NativeQuery;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.transaction.annotation.Transactional;

public abstract class NativeQuerySupport {
    @PersistenceContext
    private EntityManager entityManager;

    protected abstract String sql(String key);

    @Transactional(readOnly = true)
    public <T> List<T> query(String key, CommercialRowMapper<T> mapper, Object... parameters) {
        NativeQuery<?> query = nativeQuery(key, parameters);
        query.setTupleTransformer((values, aliases) -> {
            Map<String, Object> row = new HashMap<>();
            for (int index = 0; index < aliases.length; index++) {
                row.put(aliases[index].toLowerCase(Locale.ROOT), values[index]);
            }
            return row;
        });
        List<?> results = query.getResultList();
        List<T> mapped = new ArrayList<>(results.size());
        int rowNumber = 0;
        for (Object result : results) {
            @SuppressWarnings("unchecked")
            Map<String, Object> row = (Map<String, Object>) result;
            mapped.add(mapper.map(new CommercialRow(row), rowNumber++));
        }
        return mapped;
    }

    @Transactional(readOnly = true)
    public <T> T queryForObject(String key, CommercialRowMapper<T> mapper, Object... parameters) {
        List<T> results = query(key, mapper, parameters);
        if (results.isEmpty()) throw new EmptyResultDataAccessException(1);
        return results.get(0);
    }

    @Transactional(readOnly = true)
    public <T> T queryForObject(String key, Class<T> resultType, Object... parameters) {
        List<?> results = nativeQuery(key, parameters).getResultList();
        if (results.isEmpty()) throw new EmptyResultDataAccessException(1);
        Object value = results.get(0);
        if (value == null) return null;
        if (resultType.isInstance(value)) return resultType.cast(value);
        if (value instanceof Number number) {
            if (resultType == Long.class) return resultType.cast(number.longValue());
            if (resultType == Integer.class) return resultType.cast(number.intValue());
            if (resultType == BigDecimal.class) return resultType.cast(new BigDecimal(value.toString()));
        }
        return resultType.cast(value);
    }

    @Transactional
    public int update(String key, Object... parameters) {
        return nativeQuery(key, parameters).executeUpdate();
    }

    private NativeQuery<?> nativeQuery(String key, Object[] parameters) {
        NativeQuery<?> query = entityManager.createNativeQuery(sql(key)).unwrap(NativeQuery.class);
        for (int index = 0; index < parameters.length; index++) {
            query.setParameter(index + 1, parameters[index]);
        }
        return query;
    }

}
