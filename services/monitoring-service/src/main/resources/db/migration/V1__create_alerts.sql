CREATE TABLE alerts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    equipment_id BIGINT NOT NULL,
    site_id BIGINT NOT NULL,
    type VARCHAR(255) NOT NULL,
    severity ENUM('Warning', 'Critical') NOT NULL,
    description VARCHAR(1000) NOT NULL,
    status ENUM('ACTIVE', 'ACKNOWLEDGED', 'RESOLVED', 'CLOSED') NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_alerts_tenant_equipment (tenant_id, equipment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
