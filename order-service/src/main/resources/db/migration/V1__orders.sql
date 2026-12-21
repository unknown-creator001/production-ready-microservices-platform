-- The orders service owns its own persisted price snapshot.
CREATE TABLE purchase_orders (
    id uuid PRIMARY KEY,
    request_key varchar(80) UNIQUE NOT NULL,
    sku varchar(32) NOT NULL,
    product_name varchar(120) NOT NULL,
    quantity integer NOT NULL CHECK (quantity BETWEEN 1 AND 1000),
    unit_price_minor bigint NOT NULL CHECK (unit_price_minor > 0),
    total_minor bigint NOT NULL CHECK (total_minor = unit_price_minor * quantity)
);
