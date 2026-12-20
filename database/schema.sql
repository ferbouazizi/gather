-- GATHER - remote database (MariaDB / MySQL, InnoDB so that foreign keys work).
-- Conventions
--   * id      : CHAR(36) UUID created by whoever creates the row (phone or server).
--               Two offline phones can therefore never invent the same id.
--   * *_at    : UTC seconds since 1970 (same integer in MySQL, JSON, SQLite and Java).
--   * version : +1 at each edit; used to detect two people editing the same row.
SET NAMES utf8mb4;

CREATE TABLE roles (
  id VARCHAR(20) PRIMARY KEY,
  rank_order TINYINT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE permissions (
  id VARCHAR(40) PRIMARY KEY
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE role_permissions (
  role_id VARCHAR(20) NOT NULL,
  permission_id VARCHAR(40) NOT NULL,
  PRIMARY KEY (role_id, permission_id),
  FOREIGN KEY (role_id) REFERENCES roles(id),
  FOREIGN KEY (permission_id) REFERENCES permissions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE users (
  id CHAR(36) PRIMARY KEY,
  full_name VARCHAR(80) NOT NULL,
  email VARCHAR(190) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  university VARCHAR(120) NOT NULL DEFAULT '',
  bio VARCHAR(500) NOT NULL DEFAULT '',
  avatar_id CHAR(36) NULL, -- profile picture: a row of "images" (the link is added below that table)
  version INT NOT NULL DEFAULT 1,
  created_at BIGINT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE user_preferences (
  user_id CHAR(36) PRIMARY KEY,
  notify_tasks TINYINT(1) NOT NULL DEFAULT 1,
  notify_events TINYINT(1) NOT NULL DEFAULT 1,
  notify_announcements TINYINT(1) NOT NULL DEFAULT 1,
  reminder_hours SMALLINT NOT NULL DEFAULT 24,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Only a SHA-256 of the session token is stored: a stolen database gives no session.
CREATE TABLE auth_tokens (
  token_hash CHAR(64) PRIMARY KEY,
  user_id CHAR(36) NOT NULL,
  expires_at BIGINT NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE login_failures (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(190) NOT NULL,
  failed_at BIGINT NOT NULL,
  KEY (email, failed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE organizations (
  id CHAR(36) PRIMARY KEY,
  name VARCHAR(80) NOT NULL,
  tagline VARCHAR(140) NOT NULL DEFAULT '',
  description VARCHAR(2000) NOT NULL DEFAULT '',
  category VARCHAR(30) NOT NULL DEFAULT 'other',
  university VARCHAR(120) NOT NULL DEFAULT '',
  visibility ENUM('public','private','hybrid') NOT NULL DEFAULT 'public',
  invite_code CHAR(8) NOT NULL UNIQUE,
  created_by CHAR(36) NOT NULL,
  version INT NOT NULL DEFAULT 1,
  created_at BIGINT NOT NULL,
  FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- The link between a user and an organization. The ROLE lives here, not on the user:
-- that is what lets one person be president in A and simple member in B.
CREATE TABLE memberships (
  id CHAR(36) PRIMARY KEY,
  org_id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  role_id VARCHAR(20) NOT NULL DEFAULT 'member',
  status ENUM('pending','invited','active','rejected','left') NOT NULL,
  joined_at BIGINT NULL,
  created_at BIGINT NOT NULL,
  UNIQUE KEY one_membership (org_id, user_id),
  KEY (user_id, status),
  FOREIGN KEY (org_id) REFERENCES organizations(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (role_id) REFERENCES roles(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE committees (
  id CHAR(36) PRIMARY KEY,
  org_id CHAR(36) NOT NULL,
  name VARCHAR(60) NOT NULL,
  description VARCHAR(500) NOT NULL DEFAULT '',
  leader_id CHAR(36) NULL,
  version INT NOT NULL DEFAULT 1,
  created_at BIGINT NOT NULL,
  UNIQUE KEY (org_id, name),
  FOREIGN KEY (org_id) REFERENCES organizations(id) ON DELETE CASCADE,
  FOREIGN KEY (leader_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE committee_members (
  committee_id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  PRIMARY KEY (committee_id, user_id),
  FOREIGN KEY (committee_id) REFERENCES committees(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- The picture itself is a file in backend/storage/images; this table says whose it is.
-- org_id NULL = the profile picture of "uploaded_by".
CREATE TABLE images (
  id CHAR(36) PRIMARY KEY,
  org_id CHAR(36) NULL,
  uploaded_by CHAR(36) NOT NULL,
  mime VARCHAR(20) NOT NULL,
  created_at BIGINT NOT NULL,
  FOREIGN KEY (org_id) REFERENCES organizations(id) ON DELETE CASCADE,
  FOREIGN KEY (uploaded_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE users ADD CONSTRAINT users_avatar FOREIGN KEY (avatar_id) REFERENCES images(id) ON DELETE SET NULL;

-- open_to_all = 1: any student may register, not only the members of the organization.
CREATE TABLE events (
  id CHAR(36) PRIMARY KEY,
  org_id CHAR(36) NOT NULL,
  title VARCHAR(100) NOT NULL,
  description VARCHAR(2000) NOT NULL DEFAULT '',
  location VARCHAR(160) NOT NULL DEFAULT '',
  latitude DOUBLE NULL,
  longitude DOUBLE NULL,
  starts_at BIGINT NOT NULL,
  ends_at BIGINT NOT NULL,
  capacity INT NULL,
  open_to_all TINYINT(1) NOT NULL DEFAULT 0,
  status ENUM('planned','completed','cancelled') NOT NULL DEFAULT 'planned',
  image_id CHAR(36) NULL,
  created_by CHAR(36) NOT NULL,
  version INT NOT NULL DEFAULT 1,
  created_at BIGINT NOT NULL,
  KEY (org_id, starts_at),
  CHECK (ends_at >= starts_at),
  FOREIGN KEY (org_id) REFERENCES organizations(id) ON DELETE CASCADE,
  FOREIGN KEY (image_id) REFERENCES images(id) ON DELETE SET NULL,
  FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Organizing and attending are two different relationships: two tables.
-- An organizer manages this event and its preparation, whatever their role in the organization.
CREATE TABLE event_organizers (
  event_id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  added_at BIGINT NOT NULL,
  PRIMARY KEY (event_id, user_id),
  FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE event_registrations (
  event_id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  registered_at BIGINT NOT NULL,
  PRIMARY KEY (event_id, user_id),
  FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Registering is an intention, attending is a fact: two tables.
CREATE TABLE attendance (
  event_id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  marked_by CHAR(36) NOT NULL,
  marked_at BIGINT NOT NULL,
  PRIMARY KEY (event_id, user_id),
  FOREIGN KEY (event_id, user_id) REFERENCES event_registrations(event_id, user_id) ON DELETE CASCADE,
  FOREIGN KEY (marked_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- A task linked to an event is an item of that event's preparation checklist.
CREATE TABLE tasks (
  id CHAR(36) PRIMARY KEY,
  org_id CHAR(36) NOT NULL,
  committee_id CHAR(36) NULL,
  event_id CHAR(36) NULL,
  title VARCHAR(120) NOT NULL,
  description VARCHAR(2000) NOT NULL DEFAULT '',
  assignee_id CHAR(36) NULL,
  priority TINYINT NOT NULL DEFAULT 2,
  status ENUM('todo','doing','done') NOT NULL DEFAULT 'todo',
  due_at BIGINT NULL,
  completed_at BIGINT NULL,
  created_by CHAR(36) NOT NULL,
  version INT NOT NULL DEFAULT 1,
  created_at BIGINT NOT NULL,
  KEY (org_id, status), KEY (assignee_id, status),
  CHECK (priority BETWEEN 1 AND 3),
  FOREIGN KEY (org_id) REFERENCES organizations(id) ON DELETE CASCADE,
  FOREIGN KEY (committee_id) REFERENCES committees(id) ON DELETE SET NULL,
  FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE SET NULL,
  FOREIGN KEY (assignee_id) REFERENCES users(id) ON DELETE SET NULL,
  FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE announcements (
  id CHAR(36) PRIMARY KEY,
  org_id CHAR(36) NOT NULL,
  author_id CHAR(36) NOT NULL,
  title VARCHAR(120) NOT NULL,
  body VARCHAR(4000) NOT NULL,
  important TINYINT(1) NOT NULL DEFAULT 0,
  version INT NOT NULL DEFAULT 1,
  created_at BIGINT NOT NULL,
  KEY (org_id, created_at),
  FOREIGN KEY (org_id) REFERENCES organizations(id) ON DELETE CASCADE,
  FOREIGN KEY (author_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Organization Memory. auto_kind is set when GATHER wrote the entry itself
-- (founded, committee, event, leadership); the app then builds the sentence.
CREATE TABLE memory_entries (
  id CHAR(36) PRIMARY KEY,
  org_id CHAR(36) NOT NULL,
  title VARCHAR(120) NOT NULL,
  description VARCHAR(4000) NOT NULL DEFAULT '',
  category VARCHAR(20) NOT NULL,
  auto_kind VARCHAR(20) NULL,
  occurred_at BIGINT NOT NULL,
  event_id CHAR(36) NULL,
  image_id CHAR(36) NULL,
  attendance_count INT NULL,
  tasks_done INT NULL,
  author_id CHAR(36) NOT NULL,
  version INT NOT NULL DEFAULT 1,
  created_at BIGINT NOT NULL,
  KEY (org_id, occurred_at),
  FOREIGN KEY (org_id) REFERENCES organizations(id) ON DELETE CASCADE,
  FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE SET NULL,
  FOREIGN KEY (image_id) REFERENCES images(id) ON DELETE SET NULL,
  FOREIGN KEY (author_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE memory_people (
  entry_id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  PRIMARY KEY (entry_id, user_id),
  FOREIGN KEY (entry_id) REFERENCES memory_entries(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE resources (
  id CHAR(36) PRIMARY KEY,
  org_id CHAR(36) NOT NULL,
  title VARCHAR(120) NOT NULL,
  url VARCHAR(500) NOT NULL,
  description VARCHAR(500) NOT NULL DEFAULT '',
  category VARCHAR(20) NOT NULL DEFAULT 'document',
  added_by CHAR(36) NOT NULL,
  version INT NOT NULL DEFAULT 1,
  created_at BIGINT NOT NULL,
  FOREIGN KEY (org_id) REFERENCES organizations(id) ON DELETE CASCADE,
  FOREIGN KEY (added_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE notifications (
  id CHAR(36) PRIMARY KEY,
  user_id CHAR(36) NOT NULL,
  org_id CHAR(36) NULL,
  type VARCHAR(30) NOT NULL,
  actor VARCHAR(80) NOT NULL DEFAULT '',
  subject VARCHAR(140) NOT NULL DEFAULT '',
  target_id CHAR(36) NULL,
  is_read TINYINT(1) NOT NULL DEFAULT 0,
  created_at BIGINT NOT NULL,
  KEY (user_id, created_at),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (org_id) REFERENCES organizations(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Every offline action carries an id. If the phone sends it twice (lost answer),
-- the second one is recognised here and not executed again.
CREATE TABLE processed_operations (
  op_id CHAR(36) PRIMARY KEY,
  user_id CHAR(36) NOT NULL,
  processed_at BIGINT NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO roles VALUES ('admin',3),('leader',2),('member',1);
INSERT INTO permissions VALUES
 ('org.manage'),('members.manage'),('roles.assign'),('committees.manage'),
 ('events.manage'),('attendance.record'),('tasks.manage'),('tasks.committee'),
 ('announcements.publish'),('memory.write'),('resources.write'),('insights.view');
INSERT INTO role_permissions SELECT 'admin', id FROM permissions;
INSERT INTO role_permissions VALUES
 ('leader','attendance.record'),('leader','tasks.committee'),('leader','memory.write'),
 ('leader','resources.write'),('leader','insights.view');
