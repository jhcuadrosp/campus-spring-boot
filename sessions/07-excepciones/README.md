# Sesión 07 — Manejo y gestión de excepciones

Estado: demo implementada. Commerce API devuelve errores consistentes mediante ProblemDetail y explica cómo corregir las peticiones.

## Problema empresarial y objetivo

El consumidor necesita distinguir entradas inválidas, recursos inexistentes, conflictos de negocio y fallos internos. La sesión conecta el problema detectado en el servicio con una respuesta HTTP documentada y comprensible.

## Prerrequisitos y continuidad

Java 21, Spring Boot 4.1.2, Maven Bundled (Maven 3), IntelliJ y MySQL real. Base commerce_s03. Se parte conceptualmente de sesión 06, con proyecto independiente, DTO, validación, OpenAPI y frontend.

Se reutiliza la base de sesión 03 porque no cambian las tablas ni sus relaciones. Las demos conectadas a commerce_s03 comparten los cambios realizados sobre los datos.

La nueva regla didáctica exige desactivar el producto mediante PUT con available=false antes de eliminarlo. No afecta las sesiones anteriores.

## Conceptos y alcance

- Excepciones propias con RuntimeException, throw, herencia y propagación.
- @RestControllerAdvice y @ExceptionHandler para el manejo global.
- ResponseEntityExceptionHandler, @Override y errores de Spring MVC.
- ProblemDetail: type, title, status, detail e instance.
- ValidationProblemDetail con mensajes por campo en errors.
- 400, 404, 409 y 500; conservación de estados MVC como 405 y 415.
- Mensaje seguro al cliente, detalle técnico en logs y referencia de ocurrencia.
- Contrato OpenAPI y consumo de errores desde el frontend.

El README de la [demo](demo/README.md) te guía paso a paso por los cambios implementados: qué aprenderás, qué archivo revisar y cómo comprobar cada resultado. Incluye los conceptos nuevos y la procedencia de las anotaciones. No se introducen seguridad, paginación ni nuevas entidades.

## Secuencia práctica

Seguir **Problema → Análisis → Diseño → Implementación → Pruebas → Depuración → Mejora**.

| Bloque | Minutos |
| --- | ---: |
| Problema, análisis y diseño | 5 |
| Excepciones y regla de negocio | 10 |
| Manejador global y ProblemDetail | 15 |
| Validación y errores de entrada | 10 |
| Pruebas en Swagger UI y frontend | 10 |
| Depuración y mejora | 5 |
| Margen para labs | 5 |
| **Total máximo** | **60** |

Preparar la base antes de clase con [schema.sql](database/schema.sql) y [data.sql](database/data.sql). La demo no exige reescribir el CRUD completo. El margen para labs puede ser cero y se continúa en casa.

## Laboratorios complementarios

Los [tres labs](labs/README.md) amplían la misma demo, sin soluciones:

1. Adaptar el CRUD propio de categorías al manejo global.
2. Validar el filtro de precio máximo negativo con una nueva excepción.
3. Verificar el contrato y que los errores no modifican datos.

El primer lab requiere el trabajo previo de categorías; los otros dos pueden realizarse independientemente.

## Criterios de aceptación

- El cuerpo y el estado HTTP de cada error son coherentes.
- Los fallos de validación muestran mensajes por campo.
- Un producto disponible no se elimina y la respuesta explica cómo corregirlo.
- Una actualización rechazada conserva los datos previos.
- La respuesta de un fallo inesperado no expone SQL, clases ni stack trace.
- Swagger UI describe el contrato implementado; la tienda muestra sus mensajes.
- El estudiante distingue Java, Spring MVC, Jakarta Validation y Swagger Core.

## Estructura

- demo/: Maven independiente, guía paso a paso para estudiantes, código, pruebas, colección Postman y frontend.
- database/: scripts manuales no destructivos para commerce_s03.
- labs/: enunciados de práctica.
- docs/: carpeta local reservada, excluida de Git.

## Referencias del curso

- [Evolución de Commerce API](../../README.md#evolución-de-commerce-api)
- [Arquitectura](../../README.md#arquitectura-progresiva-de-commerce-api)
- [Normas de laboratorios](../../README.md#normas-de-laboratorios)
