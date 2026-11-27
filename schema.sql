CREATE DATABASE IF NOT EXISTS mascot_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE mascot_db;

CREATE TABLE IF NOT EXISTS Users (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    username          VARCHAR(50)  NOT NULL UNIQUE,
    password          VARCHAR(200) NOT NULL,
    full_name         VARCHAR(100),
    role              ENUM('MANAGER','CUSTOMER') NOT NULL DEFAULT 'CUSTOMER',
    security_question VARCHAR(200) NULL,
    security_answer   VARCHAR(255) NULL
);

CREATE TABLE IF NOT EXISTS Mascots (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    type       VARCHAR(50)  NOT NULL,
    rent_price DOUBLE NOT NULL DEFAULT 0,
    sell_price DOUBLE NOT NULL DEFAULT 0,
    quantity   INT    NOT NULL DEFAULT 0,
    image_path VARCHAR(255) NULL
);

CREATE TABLE IF NOT EXISTS Orders (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT NOT NULL,
    address     VARCHAR(255) NULL,
    phone       VARCHAR(20)  NULL,
    order_date  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_price DOUBLE NOT NULL DEFAULT 0,
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES Users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS OrderItems (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    order_id    INT NOT NULL,
    mascot_id   INT NULL,
    mascot_name VARCHAR(100) NOT NULL,
    item_type   ENUM('RENT','BUY') NOT NULL,
    quantity    INT NOT NULL,
    rent_days   INT NOT NULL DEFAULT 0,
    unit_price  DOUBLE NOT NULL,
    line_total  DOUBLE NOT NULL,
    due_date    DATE NULL,
    status      ENUM('ACTIVE','RETURNED','COMPLETED') NOT NULL,
    CONSTRAINT fk_items_order  FOREIGN KEY (order_id)  REFERENCES Orders(id)  ON DELETE CASCADE,
    CONSTRAINT fk_items_mascot FOREIGN KEY (mascot_id) REFERENCES Mascots(id) ON DELETE SET NULL
);
