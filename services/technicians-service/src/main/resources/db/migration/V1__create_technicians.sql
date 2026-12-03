CREATE TABLE technicians (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    specialty VARCHAR(255) NOT NULL,
    phone VARCHAR(255) NOT NULL,
    provider_id INT NOT NULL
);

CREATE INDEX idx_technicians_provider ON technicians (provider_id);
