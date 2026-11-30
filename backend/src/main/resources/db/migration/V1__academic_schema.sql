-- Flyway V1: applied identically to MySQL 8.4 and the H2 demo/test profile.
-- Foreign keys are table constraints (MySQL ignores inline REFERENCES).

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(190) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN','FACULTY','STUDENT')),
    active BOOLEAN NOT NULL,
    token_version BIGINT NOT NULL
);

CREATE TABLE departments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE students (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    user_id BIGINT NOT NULL UNIQUE,
    department_id BIGINT NOT NULL,
    roll_number VARCHAR(30) NOT NULL UNIQUE,
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE faculty (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    user_id BIGINT NOT NULL UNIQUE,
    department_id BIGINT NOT NULL,
    employee_number VARCHAR(30) NOT NULL UNIQUE,
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE courses (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    credits INT NOT NULL CHECK (credits BETWEEN 1 AND 10),
    department_id BIGINT NOT NULL,
    FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE offerings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    course_id BIGINT NOT NULL,
    faculty_id BIGINT NOT NULL,
    term VARCHAR(30) NOT NULL,
    section VARCHAR(20) NOT NULL,
    UNIQUE (course_id, term, section),
    FOREIGN KEY (course_id) REFERENCES courses(id),
    FOREIGN KEY (faculty_id) REFERENCES faculty(id)
);

CREATE TABLE enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    offering_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    UNIQUE (offering_id, student_id),
    FOREIGN KEY (offering_id) REFERENCES offerings(id),
    FOREIGN KEY (student_id) REFERENCES students(id)
);

CREATE TABLE class_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    offering_id BIGINT NOT NULL,
    session_date DATE NOT NULL,
    period INT NOT NULL CHECK (period BETWEEN 1 AND 12),
    UNIQUE (offering_id, session_date, period),
    FOREIGN KEY (offering_id) REFERENCES offerings(id)
);

CREATE TABLE attendance (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    session_id BIGINT NOT NULL,
    enrollment_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PRESENT','ABSENT','EXCUSED')),
    UNIQUE (session_id, enrollment_id),
    FOREIGN KEY (session_id) REFERENCES class_sessions(id),
    FOREIGN KEY (enrollment_id) REFERENCES enrollments(id)
);

CREATE TABLE assignments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    offering_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    description VARCHAR(5000) NOT NULL,
    due_date DATE NOT NULL,
    max_score INT NOT NULL CHECK (max_score BETWEEN 1 AND 1000),
    FOREIGN KEY (offering_id) REFERENCES offerings(id)
);

CREATE TABLE submissions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    assignment_id BIGINT NOT NULL,
    enrollment_id BIGINT NOT NULL,
    content VARCHAR(10000) NOT NULL,
    submitted_at TIMESTAMP(6) NOT NULL,
    score INT CHECK (score >= 0),
    feedback VARCHAR(2000),
    UNIQUE (assignment_id, enrollment_id),
    FOREIGN KEY (assignment_id) REFERENCES assignments(id),
    FOREIGN KEY (enrollment_id) REFERENCES enrollments(id)
);

CREATE TABLE academic_records (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    enrollment_id BIGINT NOT NULL,
    assessment VARCHAR(100) NOT NULL,
    score INT NOT NULL CHECK (score >= 0),
    max_score INT NOT NULL CHECK (max_score BETWEEN 1 AND 1000),
    CHECK (score <= max_score),
    UNIQUE (enrollment_id, assessment),
    FOREIGN KEY (enrollment_id) REFERENCES enrollments(id)
);
