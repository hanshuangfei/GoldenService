-- Run manually in Navicat against test_jiangshi only if player does not exist.
-- If player already exists, inspect its columns instead of replacing it.
CREATE TABLE player (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nickname VARCHAR(32) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
