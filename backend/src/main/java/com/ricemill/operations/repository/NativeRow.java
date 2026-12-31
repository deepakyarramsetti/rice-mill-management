package com.ricemill.operations.repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class NativeRow {
    private final Map<String, Object> values = new HashMap<>();
    private final Object firstValue;
    private boolean lastValueWasNull;

    public NativeRow(Object[] tuple, String[] aliases) {
        firstValue = tuple.length == 0 ? null : tuple[0];
        for (int i = 0; i < aliases.length; i++) {
            if (aliases[i] != null) values.put(aliases[i].toLowerCase(Locale.ROOT), tuple[i]);
        }
    }

    public Object getFirstValue() {
        lastValueWasNull = firstValue == null;
        return firstValue;
    }

    public Object getObject(String column) {
        Object value = values.get(column.toLowerCase(Locale.ROOT));
        lastValueWasNull = value == null;
        return value;
    }

    public String getString(String column) {
        Object value = getObject(column);
        return value == null ? null : value.toString();
    }

    public long getLong(String column) {
        Object value = getObject(column);
        return value == null ? 0L : ((Number) value).longValue();
    }

    public int getInt(String column) {
        Object value = getObject(column);
        return value == null ? 0 : ((Number) value).intValue();
    }

    public BigDecimal getBigDecimal(String column) {
        Object value = getObject(column);
        if (value == null || value instanceof BigDecimal) return (BigDecimal) value;
        return new BigDecimal(value.toString());
    }

    public Date getDate(String column) {
        Object value = getObject(column);
        if (value == null || value instanceof Date) return (Date) value;
        if (value instanceof java.time.LocalDate date) return Date.valueOf(date);
        return Date.valueOf(value.toString());
    }

    public Timestamp getTimestamp(String column) {
        Object value = getObject(column);
        if (value == null || value instanceof Timestamp) return (Timestamp) value;
        if (value instanceof java.time.LocalDateTime dateTime) return Timestamp.valueOf(dateTime);
        if (value instanceof java.time.Instant instant) return Timestamp.from(instant);
        return Timestamp.valueOf(value.toString());
    }

    public boolean wasNull() {
        return lastValueWasNull;
    }
}
