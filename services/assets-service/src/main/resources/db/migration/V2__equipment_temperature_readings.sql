CREATE TABLE equipment_readings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    equipment_id BIGINT NOT NULL,
    recorded_at DATETIME(6) NOT NULL,
    temperature DOUBLE NOT NULL,
    CONSTRAINT fk_reading_equipment FOREIGN KEY (equipment_id) REFERENCES equipment(id) ON DELETE CASCADE
);
CREATE INDEX idx_reading_equipment_time ON equipment_readings (equipment_id, recorded_at);
