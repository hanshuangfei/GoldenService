-- Navicat手动执行；不删除已有player记录，不自动绑定旧玩家。
USE test_jiangshi;

-- 依赖已有player(id BIGINT)。重复执行会报表已存在，请先检查。
CREATE TABLE account (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    player_id BIGINT NOT NULL,
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1=正常，0=禁用',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uk_account_username (username),
    UNIQUE KEY uk_account_player (player_id),
    CONSTRAINT fk_account_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE auth_session (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    account_id BIGINT NOT NULL,
    token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    created_at DATETIME(6) NOT NULL COMMENT 'UTC',
    expires_at DATETIME(6) NOT NULL COMMENT 'UTC',
    UNIQUE KEY uk_session_token (token_hash),
    KEY idx_session_expiry (expires_at),
    KEY idx_session_account (account_id),
    CONSTRAINT fk_session_account FOREIGN KEY (account_id) REFERENCES account(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
