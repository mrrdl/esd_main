-- =====================================================================
-- create_schema.sql : creates database and tables
-- (keys / foreign keys / checks are added in alter_schema.sql)
-- Database: MySQL 8.x
-- =====================================================================
CREATE DATABASE IF NOT EXISTS room_swap_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE room_swap_db;

-- Users with the ADMIN role (matched by Google e-mail at login)
CREATE TABLE IF NOT EXISTS admins (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(255) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

-- Users with the STUDENT (normal user) role
CREATE TABLE IF NOT EXISTS students (
    student_id  BIGINT       NOT NULL AUTO_INCREMENT,
    roll_number VARCHAR(30)  NOT NULL,
    first_name  VARCHAR(50)  NOT NULL,
    last_name   VARCHAR(50)  NOT NULL,
    email       VARCHAR(255) NOT NULL,
    PRIMARY KEY (student_id)
) ENGINE=InnoDB;

-- One row = one room; student_id is NULL when the room is vacant
CREATE TABLE IF NOT EXISTS hostel (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    floor       INT          NOT NULL,
    room_number VARCHAR(20)  NOT NULL,
    student_id  BIGINT       NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS swap_application (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    applicant_id      BIGINT       NOT NULL,
    recipient_id      BIGINT       NOT NULL,
    applicant_room_id BIGINT       NOT NULL,
    recipient_room_id BIGINT       NOT NULL,
    applicant_message VARCHAR(500) NULL,
    recipient_message VARCHAR(500) NULL,
    status            VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB;
