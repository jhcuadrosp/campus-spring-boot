# Sesión 05 — Diseño de API REST en Spring Boot

Commerce API ya tiene CRUD. Ahora definimos **qué recibe y qué entrega**, separando el contrato HTTP del modelo JPA y validando las entradas.

Demo independiente con Java 21, Spring Boot **4.1.2**, Maven e IntelliJ Bundled (Maven 3). Base MySQL **commerce_s05**, sin H2.

## Problema y objetivos

Una tienda web necesita respuestas estables aunque cambien las entidades. Al terminar podrás:

- Explicar recursos, métodos HTTP, estados y encabezados.
- Diferenciar ProductRequest, ProductResponse y Product.
- Convertir entidades a DTO de salida sin exponerlas desde los controllers.
- Aplicar Bean Validation con @Valid y reconocer sus límites.
- Distinguir formato inválido (400) de una categoría inexistente (404).
- Comprobar que el frontend y Postman consuman el mismo contrato.

## Prerrequisitos y alcance

Completar la demo de sesión 04. La demo 05 no requiere haber resuelto sus labs ni ejecutar otra sesión. Conserva el CRUD de productos, GET de categorías, filtros y frontend con la marca @JavierCuadrosTech. No contiene soluciones del CRUD de categorías ni del atributo description.

Se añade spring-boot-starter-validation, con versión administrada por Boot. No agregar PATCH, paginación, OpenAPI, seguridad ni manejo global de errores. Los errores conservan el tratamiento básico de Spring; su formato se trabajará en sesión 07.

## Secuencia de clase

Seguir **Problema → Análisis → Diseño → Implementación → Pruebas → Depuración → Mejora**.

| Actividad | Minutos |
| --- | ---: |
| Revisar el contrato del CRUD existente | 10 |
| Incorporar DTO de salida y conversión manual | 20 |
| Aplicar Bean Validation | 15 |
| Probar con Postman y frontend; depurar | 15 |
| **Total práctico** | **60** |

Herramientas preparadas antes de clase. Los labs usan solo el margen sobrante y se continúan en casa.

## Material y evidencias

- [Demo guiada y contrato HTTP](demo/README.md).
- [schema.sql](database/schema.sql) y [data.sql](database/data.sql), ejecución manual en ese orden.
- [Colección Postman](demo/commerce-s05.postman_collection.json).
- [Tres labs complementarios](labs/README.md), sin soluciones.

La evidencia es un ciclo CRUD con JSON de respuesta estable, entradas inválidas rechazadas y ninguna entidad como retorno HTTP. Los documentos locales en docs/ y la presentación existente se conservan.

Consultar el [mapa del curso](../../README.md#evolución-de-commerce-api) y las [normas de laboratorios](../../README.md#normas-de-laboratorios).
