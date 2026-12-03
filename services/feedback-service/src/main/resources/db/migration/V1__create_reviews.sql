CREATE TABLE reviews (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    service_request_id INT NOT NULL,
    technician_id INT NOT NULL,
    requester_id INT NOT NULL,
    provider_id INT NOT NULL,
    rating INT NOT NULL,
    comment VARCHAR(255) NOT NULL,
    CONSTRAINT chk_reviews_rating CHECK (rating BETWEEN 1 AND 5)
);

CREATE INDEX idx_reviews_requester ON reviews (requester_id, service_request_id);
CREATE INDEX idx_reviews_provider ON reviews (provider_id, service_request_id);
