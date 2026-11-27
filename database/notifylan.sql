-- NotifyLAN database setup (MySQL 8)
-- Run in MySQL Workbench or:   mysql -u root -p < database\notifylan.sql

CREATE DATABASE IF NOT EXISTS notifylan;

-- Dedicated user used by NotifyLAN Server (change the password if you like,
-- then update it in the server's DATABASE SETTINGS dialog)
CREATE USER IF NOT EXISTS 'notifylan'@'localhost' IDENTIFIED BY 'notifylan123';
GRANT ALL PRIVILEGES ON notifylan.* TO 'notifylan'@'localhost';
FLUSH PRIVILEGES;

USE notifylan;

-- Notification history (the server also creates this table automatically if missing)
CREATE TABLE IF NOT EXISTS notifications (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    msg_type   VARCHAR(10)  NOT NULL,          -- BROADCAST or PRIVATE
    priority   VARCHAR(10)  NOT NULL,          -- LOW, NORMAL, HIGH, URGENT
    sender     VARCHAR(50)  NOT NULL,          -- admin name
    recipient  VARCHAR(100) NOT NULL,          -- 'ALL' or client name
    message    TEXT         NOT NULL,
    sent_at    DATETIME     NOT NULL
);

-- Check:
-- SELECT * FROM notifications ORDER BY id DESC;
