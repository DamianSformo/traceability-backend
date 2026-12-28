ALTER TABLE product ADD COLUMN inventory_history BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE product p
SET p.inventory_history = TRUE
WHERE EXISTS (SELECT 1 FROM batch b WHERE b.product_id = p.id)
   OR EXISTS (SELECT 1 FROM item i WHERE i.product_id = p.id);
