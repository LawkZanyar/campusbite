-- M7 Kitchen Order Board (owner: Fatemeh)
-- Every status change of every order: who changed it, from what, to what, when.
-- Run after 04_orders.sql. from_status is NULL for the first row (order placed).
CREATE TABLE order_status_history (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id    BIGINT NOT NULL,
  from_status VARCHAR(12),
  to_status   VARCHAR(12) NOT NULL,
  changed_by  BIGINT NOT NULL,
  changed_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
  FOREIGN KEY (changed_by) REFERENCES users(id)
);
