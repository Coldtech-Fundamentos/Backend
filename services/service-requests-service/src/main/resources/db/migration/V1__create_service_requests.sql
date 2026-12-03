CREATE TABLE service_requests (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    requester_id INT NOT NULL,
    assigned_to INT NOT NULL,
    site_id INT NOT NULL,
    equipment_id INT NOT NULL,
    origin VARCHAR(255),
    description VARCHAR(255),
    type ENUM('CORRECTIVE', 'PREVENTIVE') NOT NULL,
    priority ENUM('HIGH', 'LOW', 'MEDIUM') NOT NULL,
    status ENUM('ACCEPTED', 'CANCELED', 'COMPLETED', 'IN_PROGRESS', 'PENDING', 'REJECTED') NOT NULL,
    technician_id INT,
    completed_at DATETIME(6),
    canceled_at DATETIME(6),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_service_requests_requester ON service_requests (requester_id, deleted);
CREATE INDEX idx_service_requests_provider ON service_requests (assigned_to, deleted, status);

CREATE TABLE interventions (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    service_request_id INT NOT NULL,
    technician_id INT NOT NULL,
    start_time DATETIME(6) NOT NULL,
    end_time DATETIME(6),
    status ENUM('COMPLETED', 'PENDING') NOT NULL,
    summary VARCHAR(255),
    CONSTRAINT fk_interventions_request FOREIGN KEY (service_request_id)
        REFERENCES service_requests (id)
);

CREATE TABLE intervention_photos (
    intervention_id INT NOT NULL,
    photo_url VARCHAR(255),
    CONSTRAINT fk_intervention_photos FOREIGN KEY (intervention_id)
        REFERENCES interventions (id)
);
