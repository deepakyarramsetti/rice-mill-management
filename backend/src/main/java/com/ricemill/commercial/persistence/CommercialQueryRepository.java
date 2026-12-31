package com.ricemill.commercial.persistence;

import java.util.List;

public interface CommercialQueryRepository {
    <T> List<T> query(String key, CommercialRowMapper<T> mapper, Object... parameters);
    <T> T queryForObject(String key, CommercialRowMapper<T> mapper, Object... parameters);
    <T> T queryForObject(String key, Class<T> resultType, Object... parameters);
    int update(String key, Object... parameters);
}
