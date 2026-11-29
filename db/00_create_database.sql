-- SHARED FILE (owner: Lawk). Run this FIRST.
-- WARNING: it deletes the whole campusbite database and creates an empty one,
-- so running it again later is also the way to reset everything.
DROP DATABASE IF EXISTS campusbite;
CREATE DATABASE campusbite CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE campusbite;
