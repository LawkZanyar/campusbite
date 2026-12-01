-- M6 Pickup Slots (owner: Hananeh)
-- 15-minute pickup slots. Run after 02_menu.sql.
-- UNIQUE (slot_date, start_time): the same time can't exist twice on one day.
CREATE TABLE pickup_slots (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  slot_date  DATE NOT NULL,
  start_time TIME NOT NULL,
  end_time   TIME NOT NULL,
  capacity   INT NOT NULL DEFAULT 20,
  UNIQUE (slot_date, start_time)
);
