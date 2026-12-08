-- Ejecutar una vez en bases que ya tienen la tabla pedido.
USE amaral;
ALTER TABLE pedido
    ADD COLUMN paypal_order_id VARCHAR(64) NULL UNIQUE,
    ADD COLUMN paypal_capture_id VARCHAR(64) NULL,
    ADD COLUMN paypal_total_usd DECIMAL(12,2) NULL;
