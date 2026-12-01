-- M5 Cart & Checkout (owner: Hananeh)
-- Orders and their lines. Run after 03_slots.sql (needs users, pickup_slots, menu_items).
CREATE TABLE orders (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT NOT NULL,
  slot_id     BIGINT NOT NULL,
  status      ENUM('PLACED','PREPARING','READY','COLLECTED','CANCELLED','NO_SHOW')
              NOT NULL DEFAULT 'PLACED',
  total_iqd   INT NOT NULL,
  pickup_code CHAR(6) NOT NULL,
  note        VARCHAR(255),
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (slot_id) REFERENCES pickup_slots(id),
  INDEX (slot_id, status)
);

-- unit_price_iqd = the price at order time (prices can change later)
CREATE TABLE order_items (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id       BIGINT NOT NULL,
  menu_item_id   BIGINT NOT NULL,
  quantity       INT NOT NULL CHECK (quantity BETWEEN 1 AND 10),
  unit_price_iqd INT NOT NULL,
  FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
  FOREIGN KEY (menu_item_id) REFERENCES menu_items(id)
);
