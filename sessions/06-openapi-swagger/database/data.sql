-- Datos ficticios. Ejecutar después de schema.sql.
-- Repetir secuencialmente no sobrescribe filas ni duplica los IDs semilla.
USE commerce_s06;
SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO categories (id, name)
SELECT 1, 'Periféricos' WHERE NOT EXISTS (SELECT 1 FROM categories WHERE id = 1);
INSERT INTO categories (id, name)
SELECT 2, 'Audio' WHERE NOT EXISTS (SELECT 1 FROM categories WHERE id = 2);
INSERT INTO categories (id, name)
SELECT 3, 'Almacenamiento' WHERE NOT EXISTS (SELECT 1 FROM categories WHERE id = 3);

INSERT INTO products (id, name, price, available, category_id)
SELECT 1, 'Teclado', 89.90, TRUE, 1 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 1);
INSERT INTO products (id, name, price, available, category_id)
SELECT 2, 'Mouse', 45.50, FALSE, 1 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 2);
INSERT INTO products (id, name, price, available, category_id)
SELECT 3, 'Audífonos', 120.00, TRUE, 2 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 3);
INSERT INTO products (id, name, price, available, category_id)
SELECT 4, 'Parlante', 150.00, TRUE, 2 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 4);
INSERT INTO products (id, name, price, available, category_id)
SELECT 5, 'Memoria USB', 35.00, TRUE, 3 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 5);
INSERT INTO products (id, name, price, available, category_id)
SELECT 6, 'Disco externo', 280.00, FALSE, 3 WHERE NOT EXISTS (SELECT 1 FROM products WHERE id = 6);

COMMIT;
