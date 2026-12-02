# Sesión 03 — Introducción a JPA

Commerce API consulta su catálogo desde **MySQL real**. La demo independiente utiliza Java 21, Spring Boot 4.1.2 y el paquete edu.jhcp.springboot.commerce.

## Problema y objetivos

La tienda necesita consultar productos y conocer su categoría sin mantener los datos en el código Java. Al terminar podrás:

- Distinguir JPA (especificación), Hibernate (implementación) y Spring Data JPA (repositorios).
- Mapear las tablas products y categories a Product y Category.
- Explicar la identidad persistente y la relación categoría 1:N productos.
- Recorrer HTTP → controller → service → repository → MySQL.
- Consultar un producto por parámetro de ruta y filtrar por parámetro de consulta.
- Comparar una consulta derivada, una JPQL de productos disponibles y una SQL nativa por precio máximo.

## Prerrequisitos y alcance

Java y POO, beans e inyección por constructor de sesión 02, SQL básico y MySQL 8 instalado y activo. Configurar JDK 21 y Maven **Bundled (Maven 3)** en IntelliJ. Preparar la conexión antes de clase.

La relación Java es unidireccional: Product tiene una Category mediante @ManyToOne y @JoinColumn; Category no contiene una colección de productos. No se necesita una relación 1:1 para este caso.

Solo se implementan consultas GET, sin body. Las inserciones iniciales se realizan mediante SQL. El CRUD de escritura y la profundización en relaciones/transacciones corresponden a sesión 04; el diseño formal REST, DTO y validación a sesión 05. No se incluyen H2, seguridad, paginación ni manejo global de errores.

## Secuencia práctica

Seguir **Problema → Análisis → Diseño → Implementación → Pruebas → Depuración → Mejora**.

| Actividad | Minutos |
| --- | ---: |
| Problema, modelo y ejecución de scripts | 10 |
| Conexión y configuración en IntelliJ | 5 |
| Entidades, relación y repositorio | 15 |
| Servicio, consultas GET y comparación JPQL/SQL nativo | 20 |
| Pruebas, depuración y mejora | 10 |
| **Bloque práctico total** | **60** |

La demo ampliada se estima en 60 minutos con herramientas preparadas. Si termina antes, el margen se usa para labs; lo pendiente se continúa en casa.

## Material y criterios de aceptación

1. Seguir la [demo paso a paso](demo/README.md).
2. Ejecutar [schema.sql](database/schema.sql) y después [data.sql](database/data.sql).
3. Trabajar los [tres laboratorios](labs/README.md) sobre esta misma demo: búsqueda por nombre de producto, JPQL por nombre de categoría y SQL nativo por rango de precios. Son ampliaciones propuestas, no endpoints ya implementados.

La semilla contiene tres categorías y seis productos. Deben funcionar el listado, el detalle por ID y el filtro por categoría. Un producto inexistente devuelve 404; una búsqueda sin coincidencias, 200 con []. Reiniciar la aplicación conserva los datos porque residen en MySQL.

La carpeta docs/ contiene material local de apoyo y está excluida del repositorio público.

Consulta la [evolución de Commerce API](../../README.md#evolución-de-commerce-api) y las [normas de laboratorios](../../README.md#normas-de-laboratorios).
