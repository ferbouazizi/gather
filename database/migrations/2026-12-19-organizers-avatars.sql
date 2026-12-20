-- Updates a "gather" database created before 2026-12-19. Nothing is deleted. Safe to run again.
-- scripts/setup-database.ps1 runs it automatically.
ALTER TABLE users ADD COLUMN IF NOT EXISTS avatar_id CHAR(36) NULL AFTER bio;
ALTER TABLE organizations ADD COLUMN IF NOT EXISTS university VARCHAR(120) NOT NULL DEFAULT '' AFTER category;
ALTER TABLE images MODIFY org_id CHAR(36) NULL;
ALTER TABLE events ADD COLUMN IF NOT EXISTS open_to_all TINYINT(1) NOT NULL DEFAULT 0 AFTER capacity;
ALTER TABLE users ADD CONSTRAINT users_avatar FOREIGN KEY IF NOT EXISTS (avatar_id) REFERENCES images(id) ON DELETE SET NULL;
CREATE TABLE IF NOT EXISTS event_organizers (
  event_id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  added_at BIGINT NOT NULL,
  PRIMARY KEY (event_id, user_id),
  FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- Before this version, the person who created an event was its only organizer.
INSERT INTO event_organizers SELECT id, created_by, created_at FROM events e
  WHERE NOT EXISTS (SELECT 1 FROM event_organizers o WHERE o.event_id = e.id);
