-- This script runs automatically when MySQL container starts for the first time

CREATE DATABASE IF NOT EXISTS hospital_db;
USE hospital_db;

-- Grant privileges
GRANT ALL PRIVILEGES ON hospital_db.* TO 'hospital_user'@'%';
FLUSH PRIVILEGES;

-- Note: Actual schema will be created by Hibernate/JPA
-- This is just initial database and user setup
