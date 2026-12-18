CREATE EXTENSION IF NOT EXISTS pg_stat_statements;

CREATE TABLE customers (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email       text        NOT NULL UNIQUE,
    full_name   text        NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE products (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku          text           NOT NULL UNIQUE,
    name         text           NOT NULL,
    price_cents  integer        NOT NULL CHECK (price_cents >= 0)
);

CREATE TABLE orders (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id  bigint      NOT NULL REFERENCES customers (id),
    status       text        NOT NULL DEFAULT 'PENDING',
    created_at   timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX orders_customer_idx ON orders (customer_id);

CREATE TABLE order_items (
    order_id    bigint  NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id  bigint  NOT NULL REFERENCES products (id),
    quantity    integer NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, product_id)
);

CREATE VIEW order_totals AS
SELECT o.id AS order_id, sum(oi.quantity * p.price_cents) AS total_cents
FROM orders o JOIN order_items oi ON oi.order_id = o.id JOIN products p ON p.id = oi.product_id
GROUP BY o.id;

INSERT INTO customers (email, full_name)
SELECT 'user' || g || '@example.com', 'User ' || g FROM generate_series(1, 200) g;
INSERT INTO products (sku, name, price_cents)
SELECT 'SKU-' || g, 'Product ' || g, (random() * 10000)::int FROM generate_series(1, 50) g;
INSERT INTO orders (customer_id, status)
SELECT 1 + (random() * 199)::int, (ARRAY['PENDING','PAID','SHIPPED'])[1 + (random() * 2)::int]
FROM generate_series(1, 1000);
INSERT INTO order_items (order_id, product_id, quantity)
SELECT o.id, 1 + (o.id % 50), 1 + (o.id % 3) FROM orders o;

-- The account DBMind should be given: read-only plus monitoring.
CREATE ROLE dbmind_reader LOGIN PASSWORD 'reader';
GRANT pg_monitor TO dbmind_reader;
GRANT USAGE ON SCHEMA public TO dbmind_reader;
GRANT SELECT ON ALL TABLES IN SCHEMA public TO dbmind_reader;

-- Row estimates come from the planner statistics that autovacuum keeps in a real database.
ANALYZE;
