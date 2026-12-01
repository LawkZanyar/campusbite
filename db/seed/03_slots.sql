-- M6 Pickup Slots (owner: Hananeh) - slots every 15 minutes from 11:00 to 14:00, capacity 20,
-- for TODAY and TOMORROW. CURDATE() is the date the script runs, so the demo always has slots.
INSERT INTO pickup_slots (slot_date, start_time, end_time, capacity) VALUES
  (CURDATE(), '11:00:00', '11:15:00', 20),
  (CURDATE(), '11:15:00', '11:30:00', 20),
  (CURDATE(), '11:30:00', '11:45:00', 20),
  (CURDATE(), '11:45:00', '12:00:00', 20),
  (CURDATE(), '12:00:00', '12:15:00', 20),
  (CURDATE(), '12:15:00', '12:30:00', 20),
  (CURDATE(), '12:30:00', '12:45:00', 20),
  (CURDATE(), '12:45:00', '13:00:00', 20),
  (CURDATE(), '13:00:00', '13:15:00', 20),
  (CURDATE(), '13:15:00', '13:30:00', 20),
  (CURDATE(), '13:30:00', '13:45:00', 20),
  (CURDATE(), '13:45:00', '14:00:00', 20);

-- tomorrow: copy today's 12 rows one day later
INSERT INTO pickup_slots (slot_date, start_time, end_time, capacity)
  SELECT slot_date + INTERVAL '1' DAY, start_time, end_time, capacity
  FROM pickup_slots WHERE slot_date = CURDATE();
