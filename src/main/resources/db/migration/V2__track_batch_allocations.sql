ALTER TABLE item ADD COLUMN batch_allocation_quantity DECIMAL(12,3) NOT NULL DEFAULT 0;

UPDATE item i
SET i.batch_allocation_quantity = GREATEST(i.initial_quantity, 0)
WHERE i.batch_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1
    FROM event_item ei
    JOIN event e ON e.id = ei.event_id
    WHERE ei.item_id = i.id
      AND e.role = 'CREACION_ITEM'
      AND ei.quantity_before = 0
      AND ei.quantity = i.initial_quantity
      AND ei.quantity_after = i.initial_quantity
      AND e.event_date = i.created_date
      AND NOT EXISTS (
        SELECT 1
        FROM event_item direct_ei
        JOIN event direct_event ON direct_event.id = direct_ei.event_id
        WHERE direct_ei.item_id = i.id
          AND direct_event.role = 'CREACION'
          AND direct_ei.quantity_before = 0
      )
  );
