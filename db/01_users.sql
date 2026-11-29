-- M1 Authentication & Accounts / M2 User & Role Administration (owner: Lawk)
-- The users table. Run after 00_create_database.sql (with campusbite as the current database).
CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name     VARCHAR(100) NOT NULL,
  email         VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  role          ENUM('STUDENT','KITCHEN','ADMIN') NOT NULL DEFAULT 'STUDENT',
  active        BOOLEAN NOT NULL DEFAULT TRUE,
  created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
