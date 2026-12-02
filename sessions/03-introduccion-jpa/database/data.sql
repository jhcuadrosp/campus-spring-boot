-- Datos sint√©ticos para commerce_s03. Ejecutar despu√©s de schema.sql.
-- Repetir secuencialmente no duplica IDs ni sobrescribe cambios existentes.
-- IDs 1..3 y 1..6 est√°n reservados para esta demo.
-- Si ya existen con otros datos, revisar los registros: este script NO los reemplaza.
USE commerce_s03;
SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO categories (id, name)
SELECT 1, 'PerifÈricos' WHERE NOT EXISTS (SELECT 1 FROM categories WHERE id = 1);
INSERT INTO categories (id, name)
SELECT 2, 'Audio' WHERE NOT EXISTS (SELECT 1 FROM categories WHERE id = 2);
INSERT INTO categories (id, name)
SELECT 3, 'Almacenamiento' WHERE NOT EXISTS (SELECT 1 FROM categories WHERE id = 3);

INSERT INTO products (id, name, price, available, category_id)
SELECT 1, 'Teclado', 89.90, TRUE, 1 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 1);
INSERT INTO products (id, name, price, available, category_id)
SELECT 2, 'Mouse', 45.50, FALSE, 1 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 2);
INSERT INTO products (id, name, price, available, category_id)
SELECT 3, 'AudÌfonos', 120.00, TRUE, 2 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 3);
INSERT INTO products (id, name, price, available, category_id)
SELECT 4, 'Parlante', 150.00, TRUE, 2 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 4);
INSERT INTO products (id, name, price, available, category_id)
SELECT 5, 'Memoria USB', 35.00, TRUE, 3 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 5);
INSERT INTO products (id, name, price, available, category_id)
SELECT 6, 'Disco externo', 280.00, FALSE, 3 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 6);

COMMIT;
