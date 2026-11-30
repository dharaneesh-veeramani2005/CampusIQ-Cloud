-- Run as the RDS administrator. Replace the password before executing privately.
-- Do not run this file with the literal example password.
CREATE DATABASE IF NOT EXISTS campusiq CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'campusiq_migrate'@'%' IDENTIFIED BY 'REPLACE_MIGRATION_PASSWORD' REQUIRE SSL;
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES ON campusiq.* TO 'campusiq_migrate'@'%';
CREATE USER 'campusiq_app'@'%' IDENTIFIED BY 'REPLACE_APPLICATION_PASSWORD' REQUIRE SSL;
GRANT SELECT, INSERT, UPDATE, DELETE ON campusiq.* TO 'campusiq_app'@'%';
-- The application reads Flyway history and requires no DDL privileges when Flyway
-- uses the separate SPRING_FLYWAY_USER / SPRING_FLYWAY_PASSWORD environment variables.
