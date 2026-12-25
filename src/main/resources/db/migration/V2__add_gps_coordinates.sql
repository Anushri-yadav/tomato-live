ALTER TABLE orders
    ADD COLUMN assigned_rider_id UUID;

ALTER TABLE orders
    ADD CONSTRAINT fk_orders_assigned_rider
        FOREIGN KEY (assigned_rider_id)
            REFERENCES riders(id);

CREATE INDEX idx_orders_assigned_rider
    ON orders(assigned_rider_id);