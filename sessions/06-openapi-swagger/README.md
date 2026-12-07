# Sesión 06 — Documentación de APIs mediante OpenAPI y Swagger UI

Estado: demo implementada. Commerce API publica su contrato y permite explorar sus operaciones desde el navegador.

## Problema empresarial y objetivo

Un equipo de frontend necesita conocer entradas, filtros y respuestas del catálogo. Documentaremos la API en el código y comprobaremos que el contrato coincide con su comportamiento real.

## Prerrequisitos

Sesión 05: CRUD, DTO, validación y contrato HTTP. Java 21, Spring Boot 4.1.2, Maven Bundled (Maven 3), IntelliJ y MySQL real. La base de esta sesión es commerce_s06.

## Contenidos y límites

- OpenAPI como especificación, Swagger UI como interfaz y springdoc como integración.
- Metadatos generales en OpenApiConfig.
- @Tag, @Operation, @Parameter, @ApiResponses, @ApiResponse, @Header, @Content y @Schema.
- Ejemplos en DTO, parámetros y respuestas de operaciones existentes.
- Diferencia entre documentar, validar y ejecutar el comportamiento.
- Swagger UI: Try it out, Execute y lectura de Server response.

Se conserva el CRUD de productos, GET de categorías, filtros y frontend. El CRUD de categorías pertenece al trabajo previo de los estudiantes. No se introducen autenticación, paginación ni manejo global de errores.

## Secuencia y demostración guiada

Seguir **Problema → Análisis → Diseño → Implementación → Pruebas → Depuración → Mejora**.

La [demo](demo/README.md) incluye una **ruta docente de lectura por archivo**, una explicación de cada anotación y pasos para probar el CRUD en Swagger UI. Preparar MySQL con [schema.sql](database/schema.sql) y [data.sql](database/data.sql), en ese orden.

| Actividad práctica | Minutos |
| --- | ---: |
| Problema, contrato y documentación automática | 10 |
| Operaciones y parámetros | 15 |
| DTO y ejemplos | 10 |
| Pruebas del CRUD | 15 |
| Depuración y mejora | 5 |
| Margen previsto para labs | 5 |
| **Total máximo** | **60** |

El margen puede ser cero si la demo necesita más tiempo. No se exige terminar los labs en clase.

## Laboratorios complementarios

Ver [labs](labs/README.md): documentar el CRUD propio de categorías, explicar límites de filtros y auditar discrepancias del contrato. Se trabaja sobre la misma demo, con enunciados y sin soluciones. El primer lab requiere el trabajo previo de categorías de sesiones 04 y 05; los otros pueden realizarse independientemente.

## Criterios de aceptación

- La UI abre en http://localhost:8080/swagger-ui.html y el contrato en /v3/api-docs.
- Se documentan ocho operaciones existentes, sus parámetros y DTO.
- POST muestra 201 y Location; DELETE muestra 204 sin cuerpo.
- Las pruebas reales confirman el contrato y conservan el frontend.
- El estudiante explica por qué @Schema no sustituye @Valid y por qué @ApiResponse no modifica el estado HTTP.

## Estructura de la actividad

- demo/: proyecto Maven independiente, guía docente, colección Postman y frontend.
- database/: scripts manuales para commerce_s06, sin borrados.
- labs/: tres enunciados de práctica.
- docs/: espacio local reservado; no se publica en Git.

## Referencias del curso

- [Evolución de Commerce API](../../README.md#evolución-de-commerce-api)
- [Arquitectura](../../README.md#arquitectura-progresiva-de-commerce-api)
- [Normas de laboratorios](../../README.md#normas-de-laboratorios)
