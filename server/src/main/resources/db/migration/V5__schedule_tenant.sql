-- Per-account todos + JW course schedule cache (tenant isolation)
CREATE TABLE IF NOT EXISTS schedule_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title VARCHAR(256) NOT NULL,
  note VARCHAR(2000) NOT NULL DEFAULT '',
  due_at BIGINT NOT NULL,
  done TINYINT(1) NOT NULL DEFAULT 0,
  archived TINYINT(1) NOT NULL DEFAULT 0,
  created_at BIGINT NOT NULL,
  updated_at BIGINT NOT NULL,
  INDEX idx_schedule_user (user_id),
  INDEX idx_schedule_user_due (user_id, due_at)
);

CREATE TABLE IF NOT EXISTS course_schedule (
  user_id BIGINT PRIMARY KEY,
  payload_json LONGTEXT NOT NULL,
  updated_at TIMESTAMP NOT NULL
);
