package com.ricemill.operations.inventory.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class InventoryMovementEntityTest {
    @Test
    void mapsMovementColumnsAndGeneratedIdentityToInventorySchema() throws Exception {
        assertEquals("inventory_movements", InventoryMovementEntity.class.getAnnotation(Table.class).name());

        Field id = InventoryMovementEntity.class.getDeclaredField("id");
        assertNotNull(id.getAnnotation(Id.class));
        assertEquals(GenerationType.IDENTITY, id.getAnnotation(GeneratedValue.class).strategy());

        assertColumn("millId", "mill_id");
        assertColumn("movementNumber", "movement_number");
        assertColumn("inventoryType", "inventory_type");
        assertColumn("lotId", "lot_id");
        assertColumn("sourceWarehouseId", "source_warehouse_id");
        assertColumn("destinationWarehouseId", "destination_warehouse_id");
        assertColumn("quantityKg", "quantity_kg");
        assertColumn("quantityPieces", "quantity_pieces");
        assertColumn("countedQuantityKg", "counted_quantity_kg");
        assertColumn("countedPieces", "counted_pieces");
        assertColumn("unitCostPerKg", "unit_cost_per_kg");
        assertColumn("effectiveDate", "effective_date");
        assertColumn("actorUserId", "actor_user_id");
    }

    private static void assertColumn(String fieldName, String columnName) throws Exception {
        Field field = InventoryMovementEntity.class.getDeclaredField(fieldName);
        assertEquals(columnName, field.getAnnotation(Column.class).name());
    }
}
