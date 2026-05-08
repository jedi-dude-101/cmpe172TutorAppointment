CREATE DATABASE IF NOT EXISTS tutor_db;
USE tutor_db;

DROP TABLE IF EXISTS appointment;
DROP TABLE IF EXISTS availability;
DROP TABLE IF EXISTS providedsubjects;
DROP TABLE IF EXISTS student;
DROP TABLE IF EXISTS clients;
DROP TABLE IF EXISTS parent;
DROP TABLE IF EXISTS tutor;

-- Tutor table
CREATE TABLE Tutor (
    TutorID     INT AUTO_INCREMENT PRIMARY KEY,
    FirstN      VARCHAR(50) NOT NULL,
    MI          VARCHAR(5),
    LastN       VARCHAR(50) NOT NULL,
    City        VARCHAR(100),
    Rate        DECIMAL(10,2),
    Rating      DECIMAL(3,2),
    Username        VARCHAR(50) UNIQUE NOT NULL,
    PasswordHash    VARCHAR(255) NOT NULL
);

-- Parent (customer) table
CREATE TABLE Parent (
    ParentID    INT AUTO_INCREMENT PRIMARY KEY,
    Name        VARCHAR(100) NOT NULL,
    City        VARCHAR(100),
    Username        VARCHAR(50) UNIQUE NOT NULL,
    PasswordHash    VARCHAR(255) NOT NULL
);

-- Student as weak entity (identified by ParentID + Name)
CREATE TABLE Student (
    ParentID    INT NOT NULL,
    Name        VARCHAR(100) NOT NULL,
    Subject     VARCHAR(100),
    Age         INT,
    PRIMARY KEY (ParentID, Name),
    FOREIGN KEY (ParentID) REFERENCES Parent(ParentID)
        ON DELETE CASCADE  -- if parent is deleted, students are too
);

-- Appointment table
CREATE TABLE Appointment (
    AppointmentID   INT AUTO_INCREMENT PRIMARY KEY,
    TutorID         INT NOT NULL,
    ParentID        INT NOT NULL,
    Year            INT NOT NULL,
    Month           INT NOT NULL,
    Day             INT NOT NULL,
    Time            TIME NOT NULL,
    TimeLength      DECIMAL(4,2),
    EndTime			TIME NOT NULL,
    Price           DECIMAL(10,2),
    Accepted        BOOLEAN DEFAULT FALSE,
    weekly			BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (TutorID) REFERENCES Tutor(TutorID),
    FOREIGN KEY (ParentID) REFERENCES Parent(ParentID)
);

-- ProvidedSubjects (tutor can teach multiple subjects)
CREATE TABLE ProvidedSubjects (
    TutorID     INT NOT NULL,
    Subject     VARCHAR(100) NOT NULL,
    PRIMARY KEY (TutorID, Subject),
    FOREIGN KEY (TutorID) REFERENCES Tutor(TutorID)
);

-- Clients (tracks which parents a tutor has worked with)
CREATE TABLE Clients (
    TutorID     INT NOT NULL,
    ParentID    INT NOT NULL,
    PRIMARY KEY (TutorID, ParentID),
    FOREIGN KEY (TutorID) REFERENCES Tutor(TutorID),
    FOREIGN KEY (ParentID) REFERENCES Parent(ParentID)
);

-- Availability (tutor's available time slots)
CREATE TABLE Availability (
    TutorID     INT NOT NULL,
    Day         VARCHAR(10) NOT NULL,
    StartTime   TIME NOT NULL,
    EndTime     TIME NOT NULL,
    PRIMARY KEY (TutorID, Day, StartTime),
    FOREIGN KEY (TutorID) REFERENCES Tutor(TutorID)
);

-- -----------------------------------------------
-- Mock Data
-- -----------------------------------------------


INSERT INTO Tutor (FirstN, MI, LastN, City, Rate, Rating, Username, PasswordHash) VALUES
    ('Alice', 'M', 'Johnson',  'San Jose',   45.00, 4.8, 'alice.johnson',  '$2a$10$7EqJtq98hPqEX7fNZaFWoOe3z1234567890abcdefghijklmnopqrstu'),
    ('Bob',   'T', 'Smith',    'San Jose',   35.00, 4.5, 'bob.smith',      '$2a$10$7EqJtq98hPqEX7fNZaFWoOe3z1234567890abcdefghijklmnopqrstu'),
    ('Carol', 'L', 'Davis',    'Sunnyvale',  50.00, 4.9, 'carol.davis',    '$2a$10$7EqJtq98hPqEX7fNZaFWoOe3z1234567890abcdefghijklmnopqrstu');

INSERT INTO Parent (Name, City, Username, PasswordHash) VALUES
    ('David Lee',    'San Jose',  'david.lee',    '$2a$10$7EqJtq98hPqEX7fNZaFWoOe3z1234567890abcdefghijklmnopqrstu'),
    ('Maria Garcia', 'Sunnyvale', 'maria.garcia', '$2a$10$7EqJtq98hPqEX7fNZaFWoOe3z1234567890abcdefghijklmnopqrstu');

-- Students identified by (ParentID, Name)
INSERT INTO Student (ParentID, Name, Subject, Age) VALUES
    (1, 'Tommy Lee',   'Math',    10),
    (1, 'Sara Lee',    'English', 13),
    (2, 'Luis Garcia', 'Science', 11);

INSERT INTO ProvidedSubjects (TutorID, Subject) VALUES
    (1, 'Math'),
    (1, 'Physics'),
    (2, 'English'),
    (2, 'History'),
    (3, 'Science'),
    (3, 'Math');

INSERT INTO Availability (TutorID, Day, StartTime, EndTime) VALUES
    (1, 'Monday',    '09:00:00', '12:00:00'),
    (1, 'Wednesday', '13:00:00', '17:00:00'),
    (2, 'Tuesday',   '10:00:00', '14:00:00'),
    (3, 'Friday',    '09:00:00', '15:00:00');

INSERT INTO Appointment (TutorID, ParentID, Year, Month, Day, Time, TimeLength, Price, Accepted) VALUES
    (1, 1, 2026, 3, 10, '09:00:00', 1.5,  67.50,  TRUE),
    (2, 2, 2026, 3, 11, '10:00:00', 1.0,  35.00,  FALSE),
    (3, 1, 2026, 3, 12, '09:00:00', 2.0, 100.00,  TRUE);

INSERT INTO Clients (TutorID, ParentID) VALUES
    (1, 1),
    (2, 2),
    (3, 1);