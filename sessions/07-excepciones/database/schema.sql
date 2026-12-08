-- MySQL 8.x. Ejecutar manualmente antes de data.sql.
-- No borra bases ni tablas. IF NOT EXISTS no migra tablas previamente creadas.
CREATE DATABASE IF NOT EXISTS commerce_s07
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE commerce_s07;

CREATE TABLE IF NOT EXISTS categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(80) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS products (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    available BOOLEAN NOT NULL,
    category_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_products_category (category_id),
    CONSTRAINT fk_products_category
        FOREIGN KEY (category_id) REFERENCES categories (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;
