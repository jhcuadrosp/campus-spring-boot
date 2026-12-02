# Sesión 04 — CRUD, DTO de entrada y transacciones con JPA

Commerce API permite crear, consultar, actualizar y eliminar productos en **MySQL real**, asociándolos a categorías existentes. Proyecto Maven independiente con Java 21, Spring Boot 4.1.2 y paquete edu.jhcp.springboot.commerce.

## Problema → Análisis → Diseño

La tienda ya consulta su catálogo. Ahora necesita registrar productos, corregir sus datos y retirar los que ya no ofrece. Cada operación debe conservar una categoría válida y comunicar un resultado comprensible.

Al finalizar podrás:

- Diferenciar **ProductRequest**, que transporta datos de entrada, de **Product**, que representa una entidad persistente.
- Recibir JSON con @RequestBody y exponer POST, PUT y DELETE.
- Explicar el ID generado, save, actualización de una entidad existente y delete.
- Asociar una Category existente mediante categoryId, sin crear categorías accidentalmente.
- Explicar commit y rollback con @Transactional.
- Probar un ciclo CRUD en Postman y comprobar sus efectos en Workbench.

## Prerrequisitos y límites

Haber trabajado las sesiones 02 y 03; comprender DI por constructor, JPA, MySQL y consultas GET. Tener JDK 21, Maven Bundled (Maven 3), MySQL 8 y Postman de escritorio preparados antes de la práctica.

En la demo, el CRUD completo es de **productos** y las categorías precargadas se consultan mediante GET. En los labs, los estudiantes agregan description a Category y completan su CRUD, protegiendo el borrado de categorías con productos. Estas ampliaciones son tareas propuestas, no soluciones incluidas. Se conserva la relación unidireccional Product → Category y las consultas derivada, JPQL y nativa de la sesión anterior.

Se introduce un DTO de entrada sencillo, con getters y setters, sin Lombok ni mapeadores. La respuesta todavía utiliza Product como simplificación explícita. El diseño formal del contrato REST, DTO de salida y Bean Validation se profundizarán en sesión 05; el manejo global de errores, en sesión 07. No hay PATCH, autenticación, cascadas de borrado ni relaciones bidireccionales.

## Implementación → Pruebas → Depuración → Mejora

| Actividad | Minutos |
| --- | ---: |
| Preparar base propia y repasar el flujo | 5 |
| DTO, creación y prueba POST | 15 |
| PUT y cambio de categoría | 15 |
| DELETE y comprobación posterior | 10 |
| Errores, transacciones y rollback | 15 |
| **Bloque práctico total** | **60** |

La demo incluye pruebas dentro de esos 60 minutos. Si termina antes, el margen se usa para labs; no se exige terminarlos en clase.

## Material

- [Demo y guía paso a paso de Postman](demo/README.md).
- [Esquema MySQL](database/schema.sql) y [datos ficticios](database/data.sql).
- [Colección Postman importable](demo/commerce-s04.postman_collection.json).
- [Tres laboratorios sobre la misma demo](labs/README.md), sin soluciones.

La base es commerce_s04. Ejecutar los scripts manualmente en orden; no se modifica commerce_s03. La carpeta docs/ sigue reservada para material local y excluida de Git.

## Evidencia de aprendizaje

Crear un producto debe devolver 201 e ID; actualizarlo debe conservar ese ID y devolver 200; eliminarlo debe devolver 204 sin cuerpo, y un GET posterior debe devolver 404. Una petición inválida no debe alterar la fila original. La prueba docente de rollback demuestra que enviar un INSERT a MySQL no equivale a confirmar la transacción.

Entregar peticiones, resultados, explicación de DTO frente a entidad y un fallo diagnosticado. Consultar el [mapa del curso](../../README.md#evolución-de-commerce-api) y las [normas de laboratorios](../../README.md#normas-de-laboratorios).
