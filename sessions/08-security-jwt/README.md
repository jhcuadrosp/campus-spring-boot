# Sesión 08 — Introducción a Spring Security y JWT

Commerce API incorpora inicio de sesión y administración autenticada de productos y categorías. Java 21, Spring Boot 4.1.2, Spring Security 7.1.2 administrado por Boot, Maven Bundled (Maven 3) y MySQL real.

## Problema y objetivo

Un visitante consulta el catálogo. Una persona autenticada crea, modifica y elimina productos y categorías desde el panel. Aprenderás a verificar credenciales, emitir un JWT, enviarlo como Bearer y comprobar por qué una petición recibe 401 antes de entrar al controller.

## Continuidad

La demo es un proyecto Maven independiente basado en sesión 07. Reutiliza **commerce_s03**, sin nuevas tablas ni reinicialización. Las modificaciones del catálogo se comparten con las demos conectadas a esa base. La cuenta de práctica se configura mediante variables de entorno y no requiere una entidad User ni una base en memoria.

Se mantienen DTO, validación, ProblemDetail, filtros, Swagger UI y la marca @JavierCuadrosTech. La categoría ahora tiene CRUD completo; no se alteran los labs de las sesiones anteriores. No se puede borrar una categoría con productos ni un producto disponible.

## Conceptos y límites

- Autenticación frente a autorización; contraseña con BCrypt.
- SecurityFilterChain, AuthenticationManager, UserDetailsService y PasswordEncoder.
- JWT firmado con HS256, claims, JwtEncoder y JwtDecoder.
- Bearer, validación de firma, emisor y expiración; sesión HTTP STATELESS.
- Errores en filtros frente a errores dentro de Spring MVC.
- Tienda pública, login y panel; token en memoria de la pestaña.
- Roles, CORS, refresh tokens, registro de usuarios y revocación quedan fuera de esta sesión.

Todos los usuarios autenticados administran el catálogo; llamar «administración» al panel no crea un rol ADMIN. El control por roles se desarrolla en sesión 09.

## Práctica de 60 minutos

| Actividad | Minutos |
| --- | ---: |
| Problema y diseño | 5 |
| Dependencias, cuenta y configuración | 10 |
| Login y generación de JWT | 15 |
| Peticiones protegidas y errores | 10 |
| Swagger, Postman y frontend | 10 |
| Depuración | 5 |
| Margen para labs | 5 |
| **Total** | **60** |

La demo preparada permite recorrer los fragmentos nuevos sin reescribir todo el CRUD. El margen puede ser cero; los labs continúan en casa.

## Material y resultados

- [Demo: ruta paso a paso](demo/README.md): configuración, clases, anotaciones y comprobaciones.
- [Colección Postman](demo/commerce-s08.postman_collection.json): login, CRUD y fallos.
- [Tres laboratorios](labs/README.md): identidad, expiración y experiencia de sesión.
- Tienda en `/`, login y panel en `/admin.html`, Swagger en `/swagger-ui.html`.

Criterios: catálogo público sin token; escrituras y `/api/auth/me` con token válido; errores 401 seguros; restricciones 400/404/409 conservadas; categoría con productos no se elimina; ninguna contraseña ni token completo en logs.

La carpeta docs/ queda reservada y excluida de Git. No se añaden soluciones.

Referencias: [mapa del curso](../../README.md#evolución-de-commerce-api) y [normas de laboratorios](../../README.md#normas-de-laboratorios).
