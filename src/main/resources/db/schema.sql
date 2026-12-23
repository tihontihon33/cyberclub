CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    password_salt VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS gaming_zones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS tariffs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    hourly_rate DECIMAL(10, 2) NOT NULL,
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS workstations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    zone_id BIGINT NOT NULL,
    seat_number VARCHAR(20) NOT NULL UNIQUE,
    specs VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT fk_workstation_zone FOREIGN KEY (zone_id) REFERENCES gaming_zones(id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS gaming_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    workstation_id BIGINT NOT NULL,
    tariff_id BIGINT NOT NULL,
    client_name VARCHAR(100) NOT NULL,
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP NOT NULL,
    total_cost DECIMAL(10, 2) NOT NULL,
    payment_status VARCHAR(20) NOT NULL,
    CONSTRAINT fk_session_workstation FOREIGN KEY (workstation_id) REFERENCES workstations(id) ON DELETE RESTRICT,
    CONSTRAINT fk_session_tariff FOREIGN KEY (tariff_id) REFERENCES tariffs(id) ON DELETE RESTRICT
);
