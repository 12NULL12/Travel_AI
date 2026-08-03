CREATE TABLE IF NOT EXISTS travel_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(32) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    display_name VARCHAR(50) NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_travel_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 兼容已有会话；本项目部署脚本按版本顺序仅执行一次，避免依赖 MySQL 8.0.29 才支持的 ADD COLUMN IF NOT EXISTS。
ALTER TABLE travel_chat_session ADD COLUMN user_id BIGINT NULL AFTER id;
ALTER TABLE travel_chat_session ADD COLUMN summary LONGTEXT NULL AFTER title;
ALTER TABLE travel_chat_session ADD COLUMN summarized_message_id BIGINT NULL AFTER summary;
ALTER TABLE travel_chat_session ADD COLUMN planning_state_json LONGTEXT NULL AFTER summarized_message_id;
ALTER TABLE travel_chat_session ADD COLUMN planning_state_version BIGINT NOT NULL DEFAULT 0 AFTER planning_state_json;
CREATE INDEX idx_travel_chat_session_user_updated ON travel_chat_session (user_id, updated_at);
