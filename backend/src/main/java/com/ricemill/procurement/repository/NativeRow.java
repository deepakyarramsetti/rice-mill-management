package com.ricemill.procurement.repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class NativeRow {
    private final Map<String, Object> values;

    NativeRow(Object[] tuple, String[] aliases) {
        values = new HashMap<>(aliases.length);
        for (int index = 0; index < aliases.length; index++) {
            values.put(aliases[index].toLowerCase(Locale.ROOT), tuple[index]);
        }
    }

    public Object getObject(String alias) {
        return value(alias);
    }

    Map<String, Object> asMap() {
        return new LinkedHashMap<>(values);
    }

    public String getString(String alias) {
        Object value = value(alias);
        return value == null ? null : value.toString();
    }

    public long getLong(String alias) {
        Object value = value(alias);
        return value == null ? 0 : ((Number) value).longValue();
    }

    public int getInt(String alias) {
        Object value = value(alias);
        return value == null ? 0 : ((Number) value).intValue();
    }

    public boolean getBoolean(String alias) {
        Object value = value(alias);
        if (value == null) return false;
        if (value instanceof Boolean bool) return bool;
        return ((Number) value).intValue() != 0;
    }

    public BigDecimal getBigDecimal(String alias) {
        Object value = value(alias);
        return value == null ? null : value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
    }

    public Timestamp getTimestamp(String alias) {
        Object value = value(alias);
        if (value == null) return null;
        if (value instanceof Timestamp timestamp) return timestamp;
        if (value instanceof LocalDateTime dateTime) return Timestamp.valueOf(dateTime);
        if (value instanceof java.util.Date date) return new Timestamp(date.getTime());
        throw new IllegalArgumentException("Expected timestamp for native result alias " + alias);
    }

    public Date getDate(String alias) {
        Object value = value(alias);
        if (value == null) return null;
        if (value instanceof Date date) return date;
        if (value instanceof LocalDate localDate) return Date.valueOf(localDate);
        if (value instanceof java.util.Date date) return new Date(date.getTime());
        throw new IllegalArgumentException("Expected date for native result alias " + alias);
    }

    private Object value(String alias) {
        String normalized = alias.toLowerCase(Locale.ROOT);
        if (!values.containsKey(normalized)) {
            throw new IllegalArgumentException("Native query did not return alias " + alias);
        }
        return values.get(normalized);
    }
}
