-- Focus sessions synced from the Android tomato timer (per account)
CREATE TABLE IF NOT EXISTS focus_session (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  label VARCHAR(128) NOT NULL,
  duration_sec INT NOT NULL,
  ended_at TIMESTAMP NOT NULL,
  created_at TIMESTAMP NOT NULL,
  INDEX idx_focus_user_ended (user_id, ended_at)
);
