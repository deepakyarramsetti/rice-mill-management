package com.ricemill.commercial.persistence;

import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

public final class CommercialRow {
    private final Map<String, Object> values;
    private boolean wasNull;

    CommercialRow(Map<String, Object> values) {
        this.values = values;
    }

    public String getString(String column) {
        Object value = value(column);
        return value == null ? null : value.toString();
    }

    public long getLong(String column) {
        Object value = value(column);
        return value == null ? 0 : ((Number) value).longValue();
    }

    public int getInt(String column) {
        Object value = value(column);
        return value == null ? 0 : ((Number) value).intValue();
    }

    public boolean getBoolean(String column) {
        Object value = value(column);
        if (value instanceof Boolean result) return result;
        return value != null && ((Number) value).intValue() != 0;
    }

    public byte[] getBytes(String column) {
        Object value = value(column);
        if (value == null) return null;
        if (value instanceof byte[] bytes) return bytes;
        if (value instanceof Blob blob) {
            try {
                return blob.getBytes(1, Math.toIntExact(blob.length()));
            } catch (SQLException exception) {
                throw new IllegalStateException("Could not read binary column " + column + ".", exception);
            }
        }
        throw new IllegalStateException("Column " + column + " is not binary data.");
    }

    public BigDecimal getBigDecimal(String column) {
        Object value = value(column);
        if (value == null)
            return null;
        return value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
    }

    public Date getDate(String column) {
        Object value = value(column);
        if (value == null)
            return null;
        if (value instanceof Date date)
            return date;
        return Date.valueOf(value instanceof LocalDate date ? date : LocalDate.parse(value.toString()));
    }

    public boolean wasNull() {
        return wasNull;
    }

    private Object value(String column) {
        Object value = values.get(column.toLowerCase(Locale.ROOT));
        wasNull = value == null;
        return value;
    }
}
