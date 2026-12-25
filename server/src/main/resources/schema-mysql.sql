-- Fallback schema for mysql profile when Flyway is unavailable; same as V1__init.sql
CREATE TABLE IF NOT EXISTS site_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(64) NOT NULL UNIQUE,
  password_hash VARCHAR(128) NOT NULL,
  account_slug VARCHAR(64) NOT NULL UNIQUE,
  display_name VARCHAR(128) NOT NULL,
  created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS knowledge_base (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  kb_slug VARCHAR(32) NOT NULL UNIQUE,
  title VARCHAR(256) NOT NULL,
  description VARCHAR(2000),
  visibility VARCHAR(16) NOT NULL DEFAULT 'public',
  sort_order INT NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS document (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  kb_id BIGINT NOT NULL,
  doc_slug VARCHAR(32) NOT NULL UNIQUE,
  title VARCHAR(512) NOT NULL,
  content_html MEDIUMTEXT,
  content_text MEDIUMTEXT,
  status VARCHAR(16) NOT NULL DEFAULT 'draft',
  parent_id BIGINT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  published_at TIMESTAMP NULL,
  updated_at TIMESTAMP NOT NULL,
  created_at TIMESTAMP NOT NULL,
  deleted_at TIMESTAMP NULL
);

CREATE TABLE IF NOT EXISTS tag (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(64) NOT NULL UNIQUE,
  created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS document_tag (
  document_id BIGINT NOT NULL,
  tag_id BIGINT NOT NULL,
  PRIMARY KEY (document_id, tag_id)
);

CREATE TABLE IF NOT EXISTS comment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  document_id BIGINT NOT NULL,
  author_name VARCHAR(64) NOT NULL,
  content VARCHAR(2000) NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'pending',
  created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS attachment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  filename VARCHAR(256) NOT NULL,
  stored_name VARCHAR(128) NOT NULL UNIQUE,
  content_type VARCHAR(128),
  size_bytes BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS kb_share_link (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  kb_id BIGINT NOT NULL,
  token VARCHAR(64) NOT NULL UNIQUE,
  expires_at TIMESTAMP NULL,
  created_at TIMESTAMP NOT NULL,
  INDEX idx_kb_share_kb (kb_id),
  INDEX idx_kb_share_token (token)
);

CREATE TABLE IF NOT EXISTS focus_session (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  label VARCHAR(128) NOT NULL,
  duration_sec INT NOT NULL,
  ended_at TIMESTAMP NOT NULL,
  started_at TIMESTAMP NULL,
  created_at TIMESTAMP NOT NULL,
  INDEX idx_focus_user_ended (user_id, ended_at)
);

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
