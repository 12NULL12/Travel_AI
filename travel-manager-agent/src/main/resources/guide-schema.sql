CREATE TABLE IF NOT EXISTS travel_guide (
    id BIGINT NOT NULL AUTO_INCREMENT,
    author_id BIGINT NOT NULL,
    title VARCHAR(100) NOT NULL,
    summary VARCHAR(300) NOT NULL,
    content MEDIUMTEXT NOT NULL,
    destination VARCHAR(80) NOT NULL,
    days INT NOT NULL,
    tags VARCHAR(500) NOT NULL,
    cover_url VARCHAR(1000) NULL,
    status VARCHAR(16) NOT NULL,
    view_count BIGINT NOT NULL DEFAULT 0,
    favorite_count BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    published_at DATETIME NULL,
    PRIMARY KEY (id),
    KEY idx_travel_guide_status_published (status, published_at),
    KEY idx_travel_guide_destination_days (destination, days),
    KEY idx_travel_guide_author_updated (author_id, updated_at),
    CONSTRAINT fk_travel_guide_author FOREIGN KEY (author_id) REFERENCES travel_user (id),
    CONSTRAINT chk_travel_guide_days CHECK (days BETWEEN 1 AND 365),
    CONSTRAINT chk_travel_guide_counts CHECK (view_count >= 0 AND favorite_count >= 0),
    CONSTRAINT chk_travel_guide_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'OFFLINE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS travel_guide_favorite (
    user_id BIGINT NOT NULL,
    guide_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (user_id, guide_id),
    KEY idx_travel_guide_favorite_guide (guide_id, created_at),
    CONSTRAINT fk_travel_guide_favorite_user FOREIGN KEY (user_id) REFERENCES travel_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_travel_guide_favorite_guide FOREIGN KEY (guide_id) REFERENCES travel_guide (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
