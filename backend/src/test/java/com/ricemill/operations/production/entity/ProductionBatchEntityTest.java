package com.ricemill.operations.production.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.persistence.Column;
import jakarta.persistence.Table;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class ProductionBatchEntityTest {
    @Test
    void mapsBothPaddySourcesAndMillScopeToProductionSchema() throws Exception {
        assertEquals("production_batches", ProductionBatchEntity.class.getAnnotation(Table.class).name());
        assertColumn("millId", "mill_id", false);
        assertColumn("batchNumber", "batch_number", false);
        assertColumn("productionDate", "production_date", false);
        assertColumn("paddyLotId", "paddy_lot_id", true);
        assertColumn("cmrPaddyLotId", "cmr_paddy_lot_id", true);
        assertColumn("cmrAgreementId", "cmr_agreement_id", true);
        assertColumn("inputWarehouseId", "input_warehouse_id", false);
        assertColumn("outputWarehouseId", "output_warehouse_id", false);
        assertColumn("paddyInputKg", "paddy_input_kg", false);
        assertColumn("createdBy", "created_by", false);
    }

    private static void assertColumn(String fieldName, String columnName, boolean nullable) throws Exception {
        Field field = ProductionBatchEntity.class.getDeclaredField(fieldName);
        Column column = field.getAnnotation(Column.class);
        assertEquals(columnName, column.name());
        assertEquals(nullable, column.nullable());
    }
}
