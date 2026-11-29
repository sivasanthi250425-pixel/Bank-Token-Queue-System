-- Bank Token Queue System - safe reproducible schema for FUTURE setup only.
-- This script uses CREATE TABLE IF NOT EXISTS and never drops tables or data.
-- Do not run destructive statements against an existing database.

CREATE DATABASE IF NOT EXISTS bank_token_system
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE bank_token_system;

CREATE TABLE IF NOT EXISTS customers (
    customer_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS service_counters (
    counter_id INT AUTO_INCREMENT PRIMARY KEY,
    counter_name VARCHAR(50) NOT NULL,
    status ENUM('FREE','BUSY') DEFAULT 'FREE'
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS tokens (
    token_id INT AUTO_INCREMENT PRIMARY KEY,
    token_number VARCHAR(20) NOT NULL UNIQUE,
    customer_id INT NOT NULL,
    counter_id INT NULL,
    service_type VARCHAR(50) NOT NULL,
    status ENUM('WAITING','SERVING','COMPLETED') DEFAULT 'WAITING',
    issued_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    CONSTRAINT fk_tokens_customer FOREIGN KEY (customer_id) REFERENCES customers(customer_id),
    CONSTRAINT fk_tokens_counter FOREIGN KEY (counter_id) REFERENCES service_counters(counter_id)
) ENGINE=InnoDB;

-- Add the queue index only when it is not already present.
SET @idx_exists = (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = 'bank_token_system'
      AND table_name = 'tokens'
      AND index_name = 'idx_token_queue'
);
SET @create_idx = IF(@idx_exists = 0,
    'CREATE INDEX idx_token_queue ON tokens (status, issued_at, token_id)',
    'SELECT 1');
PREPARE idx_statement FROM @create_idx;
EXECUTE idx_statement;
DEALLOCATE PREPARE idx_statement;

-- Insert the three counters only when they do not already exist.
INSERT INTO service_counters (counter_name, status)
SELECT 'Counter 1', 'FREE'
WHERE NOT EXISTS (SELECT 1 FROM service_counters WHERE counter_name = 'Counter 1');

INSERT INTO service_counters (counter_name, status)
SELECT 'Counter 2', 'FREE'
WHERE NOT EXISTS (SELECT 1 FROM service_counters WHERE counter_name = 'Counter 2');

INSERT INTO service_counters (counter_name, status)
SELECT 'Counter 3', 'FREE'
WHERE NOT EXISTS (SELECT 1 FROM service_counters WHERE counter_name = 'Counter 3');
