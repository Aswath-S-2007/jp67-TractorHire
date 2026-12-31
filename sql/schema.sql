CREATE DATABASE tractorhire_db;
USE tractorhire_db;

CREATE TABLE hires (
    hire_id INT AUTO_INCREMENT PRIMARY KEY,
    farmer_name VARCHAR(60) NOT NULL,
    phone VARCHAR(10) NOT NULL,
    implement VARCHAR(10) NOT NULL,
    start_at DATETIME NOT NULL,
    est_hours INT NOT NULL,
    meter_start DECIMAL(7,1),
    meter_end DECIMAL(7,1),
    bill DECIMAL(8,2),
    status VARCHAR(9) NOT NULL DEFAULT 'BOOKED'
);
