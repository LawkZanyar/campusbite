-- SHARED FILE (owner: Lawk)
-- Builds the whole CampusBite database from scratch: tables + demo data.
-- WARNING: 00_create_database.sql first DELETES the old campusbite database.
--
-- Run it from the PROJECT FOLDER (the paths below are relative to it):
--   Git Bash / Mac / Linux:  mysql -u root -p < db/load-all.sql
--   Windows cmd:             "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < db\load-all.sql
SOURCE db/00_create_database.sql;
SOURCE db/01_users.sql;
SOURCE db/02_menu.sql;
SOURCE db/03_slots.sql;
SOURCE db/04_orders.sql;
SOURCE db/05_status_history.sql;
SOURCE db/06_reviews.sql;
SOURCE db/seed/01_users.sql;
SOURCE db/seed/02_menu.sql;
SOURCE db/seed/03_slots.sql;
