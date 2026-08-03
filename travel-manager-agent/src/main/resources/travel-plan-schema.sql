CREATE TABLE IF NOT EXISTS travel_plan (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    session_id VARCHAR(100) NOT NULL,
    title VARCHAR(100) NOT NULL,
    destination VARCHAR(200) NOT NULL,
    days INT NOT NULL,
    summary VARCHAR(500) NOT NULL,
    content MEDIUMTEXT NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_travel_plan_user_updated (user_id, updated_at),
    KEY idx_travel_plan_session (user_id, session_id, updated_at),
    CONSTRAINT fk_travel_plan_user FOREIGN KEY (user_id) REFERENCES travel_user (id) ON DELETE CASCADE,
    CONSTRAINT chk_travel_plan_days CHECK (days BETWEEN 1 AND 365)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS travel_plan_hotel (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    plan_id BIGINT NULL,
    hotel_name VARCHAR(200) NOT NULL,
    location VARCHAR(300) NOT NULL,
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    rooms INT NOT NULL DEFAULT 1,
    guests INT NOT NULL DEFAULT 1,
    booking_status VARCHAR(16) NOT NULL DEFAULT 'PLANNED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_plan_hotel_user_dates (user_id, check_in_date, check_out_date),
    KEY idx_plan_hotel_plan (plan_id),
    CONSTRAINT fk_plan_hotel_user FOREIGN KEY (user_id) REFERENCES travel_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_plan_hotel_plan FOREIGN KEY (plan_id) REFERENCES travel_plan (id) ON DELETE CASCADE,
    CONSTRAINT chk_plan_hotel_dates CHECK (check_out_date > check_in_date),
    CONSTRAINT chk_plan_hotel_status CHECK (booking_status IN ('PLANNED', 'BOOKED', 'CANCELLED', 'COMPLETED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS travel_plan_flight (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    plan_id BIGINT NULL,
    flight_number VARCHAR(30) NOT NULL,
    airline_name VARCHAR(100) NULL,
    departure_airport VARCHAR(200) NOT NULL,
    arrival_airport VARCHAR(200) NOT NULL,
    departure_at DATETIME NOT NULL,
    arrival_at DATETIME NOT NULL,
    cabin_class VARCHAR(50) NULL,
    booking_status VARCHAR(16) NOT NULL DEFAULT 'PLANNED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_plan_flight_user_departure (user_id, departure_at),
    KEY idx_plan_flight_plan (plan_id),
    CONSTRAINT fk_plan_flight_user FOREIGN KEY (user_id) REFERENCES travel_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_plan_flight_plan FOREIGN KEY (plan_id) REFERENCES travel_plan (id) ON DELETE CASCADE,
    CONSTRAINT chk_plan_flight_times CHECK (arrival_at > departure_at),
    CONSTRAINT chk_plan_flight_status CHECK (booking_status IN ('PLANNED', 'BOOKED', 'CANCELLED', 'COMPLETED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE travel_plan_hotel MODIFY COLUMN plan_id BIGINT NULL;
ALTER TABLE travel_plan_flight MODIFY COLUMN plan_id BIGINT NULL;

CREATE TABLE IF NOT EXISTS travel_plan_train (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    plan_id BIGINT NULL,
    train_number VARCHAR(30) NOT NULL,
    departure_station VARCHAR(100) NOT NULL,
    arrival_station VARCHAR(100) NOT NULL,
    departure_at DATETIME NOT NULL,
    arrival_at DATETIME NOT NULL,
    seat_class VARCHAR(50) NULL,
    booking_status VARCHAR(16) NOT NULL DEFAULT 'PLANNED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_plan_train_user_departure (user_id, departure_at),
    KEY idx_plan_train_plan (plan_id),
    CONSTRAINT fk_plan_train_user FOREIGN KEY (user_id) REFERENCES travel_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_plan_train_plan FOREIGN KEY (plan_id) REFERENCES travel_plan (id) ON DELETE CASCADE,
    CONSTRAINT chk_plan_train_times CHECK (arrival_at > departure_at),
    CONSTRAINT chk_plan_train_status CHECK (booking_status IN ('PLANNED', 'BOOKED', 'CANCELLED', 'COMPLETED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE travel_plan_train MODIFY COLUMN plan_id BIGINT NULL;

