# Sesión 09 — Políticas de acceso y CORS

Commerce API abre la tienda a visitantes, identifica a sus clientes y reserva las escrituras del catálogo al administrador. Trabajarás con dos aplicaciones locales: el backend Spring Boot en `localhost:8080` y el frontend con Live Server en `127.0.0.1:5500`.

| Material | Para qué usarlo |
| --- | --- |
| [Demo y matriz de acceso](demo/README.md) | Sigue el rol desde el login hasta el controller y prueba CORS en el navegador. |
| [Frontend](frontend/index.html) | Abre **la carpeta frontend** en VS Code y ejecuta Live Server. |
| [Colección Postman](demo/commerce-s09.postman_collection.json) | Compara la misma escritura como visitante, cliente y administrador. |
| [Laboratorios](labs/README.md) | Practica permisos sobre categorías, orígenes permitidos y mensajes de error. |

**Prerrequisitos.** Login JWT de sesión 08, Java 21, Maven 3, MySQL y Live Server. El backend es un proyecto independiente y reutiliza `commerce_s03`. Las escrituras son visibles en las otras demos conectadas a esa base.

En el bloque práctico de **60 minutos**, dedica 5 a predecir la matriz y arrancar, 10 a seguir el rol, 15 al POST y sus tres resultados, 15 a CORS, 10 a depurar el panel y hasta 5 a iniciar un laboratorio. Continúa en casa si necesitas más tiempo.
