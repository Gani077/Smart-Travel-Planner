CREATE TABLE IF NOT EXISTS users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(80) NOT NULL,
  email VARCHAR(254) NOT NULL UNIQUE,
  demo_until DATETIME(6),
  password_hash VARCHAR(100) NOT NULL
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS trips (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  owner_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  origin VARCHAR(100) NOT NULL,
  destination VARCHAR(100) NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  budget DECIMAL(12,2) NOT NULL,
  notes VARCHAR(500),
  FOREIGN KEY (owner_id) REFERENCES users(id),
  CHECK (budget > 0 AND start_date <= end_date)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS trip_members (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  trip_id BIGINT NOT NULL,
  name VARCHAR(80) NOT NULL,
  organiser BOOLEAN NOT NULL,
  UNIQUE (trip_id, name),
  FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS itineraries (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  trip_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  activity_date DATE NOT NULL,
  activity_time TIME NOT NULL,
  place VARCHAR(120) NOT NULL,
  estimate DECIMAL(12,2),
  done BOOLEAN NOT NULL,
  FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE,
  CHECK (estimate >= 0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS budget_categories (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  trip_id BIGINT NOT NULL,
  category VARCHAR(20) NOT NULL,
  planned DECIMAL(12,2) NOT NULL,
  UNIQUE (trip_id, category),
  FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE,
  CHECK (planned >= 0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS expenses (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  trip_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  category VARCHAR(20) NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  submission_id VARCHAR(36),
  UNIQUE (trip_id, submission_id),
  expense_date DATE NOT NULL,
  payer_id BIGINT NOT NULL,
  note VARCHAR(500),
  FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE,
  FOREIGN KEY (payer_id) REFERENCES trip_members(id),
  CHECK (amount > 0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS expense_shares (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  expense_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  UNIQUE (expense_id, member_id),
  FOREIGN KEY (expense_id) REFERENCES expenses(id) ON DELETE CASCADE,
  FOREIGN KEY (member_id) REFERENCES trip_members(id),
  CHECK (amount >= 0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS settlements (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  trip_id BIGINT NOT NULL,
  sender_id BIGINT NOT NULL,
  receiver_id BIGINT NOT NULL,
  amount DECIMAL(15,2) NOT NULL,
  confirmed_at DATETIME(6) NOT NULL,
  confirmation_id VARCHAR(36) NOT NULL,
  UNIQUE (trip_id, confirmation_id),
  FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE,
  FOREIGN KEY (sender_id) REFERENCES trip_members(id),
  FOREIGN KEY (receiver_id) REFERENCES trip_members(id),
  CHECK (amount > 0 AND sender_id <> receiver_id)
) ENGINE=InnoDB;
