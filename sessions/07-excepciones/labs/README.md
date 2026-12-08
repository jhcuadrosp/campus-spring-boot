# Laboratorios — Sesión 07

Tres actividades complementarias sobre una copia de trabajo de la [demo](../demo/README.md). No incluyen soluciones ni otro proyecto inicial. Se mantienen Java 21, Boot 4.1.2, MySQL commerce_s03, DTO, validación y Swagger UI.

En clase aprendimos a lanzar excepciones propias, manejarlas centralmente con @RestControllerAdvice y @ExceptionHandler, representar errores mediante ProblemDetail y distinguir 400, 404, 409 y 500. También comprobamos cómo la interfaz presenta detail y errors.

Los labs se comienzan únicamente en el tiempo sobrante del bloque práctico de **60 minutos** y se continúan en casa. Las estimaciones siguientes son por tarea; no constituyen otro bloque de clase.

## Lab 1 — Unificar los errores de tu CRUD de categorías

**Tiempo estimado: 25–35 minutos después de integrar el trabajo previo.**

### Problema y material inicial

El administrador necesita recibir errores coherentes al gestionar categorías, igual que al gestionar productos.

Este lab requiere tu CRUD de categorías y description de sesión 04, su adaptación a DTO/validación de sesión 05 y su documentación de sesión 06. La demo base solo incluye GET de categorías; no contiene esa solución. Si te falta ese trabajo, puedes realizar primero los labs 2 y 3.

### Análisis y diseño

- Identificar dónde detectas una categoría inexistente y dónde impides eliminar una categoría con productos.
- Separar restricciones del DTO de reglas que requieren consultar la base.
- Decidir qué excepciones de sesión 07 puedes reutilizar.

### Tareas

1. Incorporar tu CRUD a la copia de trabajo de sesión 07; mantener commerce_s03 y adaptar el esquema para description sin borrar filas.
2. En CategoryService, sustituir la respuesta de categoría inexistente por ResourceNotFoundException.
3. En la comprobación previa al borrado, lanzar BusinessConflictException si hay productos asociados. No copiar la regla available del producto: el conflicto de categoría tiene otra causa.
4. Reutilizar GlobalExceptionHandler; no crear otro advice ni agregar try/catch a cada endpoint.
5. Mantener @Valid y las restricciones de CategoryRequest para que sus fallos utilicen ValidationProblemDetail.
6. Actualizar @ApiResponse y @Content en las operaciones de categoría: 404, 409 y application/problem+json donde correspondan.

### Pruebas y aceptación

| Caso | Resultado esperado |
| --- | --- |
| Categoría inexistente | 404 y ProblemDetail |
| Crear con nombre inválido | 400 y errors con el campo correspondiente |
| Borrar categoría con productos | 409; categoría y productos permanecen |
| Borrar una categoría propia sin productos | 204 sin cuerpo |

**Depuración:** si una restricción de la base termina en 500, comprobar primero que tu regla de negocio se evalúa antes de borrar. No convertir indiscriminadamente cualquier excepción de persistencia en 409.

**Mejora y entrega:** comparar el 409 de categorías con el de productos y explicar por qué comparten formato pero no regla. Ajustar las expectativas de las pruebas documentales de la demo base que cambien al añadir operaciones y description.

## Lab 2 — Rechazar un precio máximo negativo

**Tiempo estimado: 20–30 minutos. Independiente del lab 1.**

### Problema y punto de partida

Actualmente GET /api/products/by-price?maxPrice=-1 devuelve 200 y una lista vacía. El equipo decide que un precio máximo negativo es un error de entrada y debe responder 400.

### Análisis y diseño

- Distinguir un valor numérico negativo de un texto que no puede convertirse a número.
- Identificar dónde se evalúa la nueva regla y dónde se decide su traducción HTTP.
- Explicar por qué el cambio exige actualizar la documentación de sesión 06.

### Tareas

1. Crear InvalidFilterException en el paquete exception, siguiendo la estructura de las excepciones propias vistas en clase.
2. En ProductService.findProductsWithMaxPrice, comprobar el valor recibido antes de llamar al repositorio. Usar BigDecimal.compareTo para comparar con cero.
3. Lanzar la nueva excepción si el precio es negativo; cero sigue siendo válido.
4. Agregar a GlobalExceptionHandler un método con @ExceptionHandler para traducirla a 400 y un ProblemDetail con un detalle que ayude a corregir la petición. Reutilizar el helper de la demo.
5. Modificar @Operation/@Parameter y la respuesta 400 del endpoint para reflejar el nuevo comportamiento.
6. Probar desde Swagger UI o Postman: el formulario web ya limita entradas negativas y no basta para verificar esta regla del backend.

### Pruebas y aceptación

| Entrada | Resultado esperado |
| --- | --- |
| maxPrice=100 | 200 y lista con precios menores o iguales al máximo |
| maxPrice=0 | 200; puede ser una lista vacía |
| maxPrice=-1 | 400, detalle de filtro inválido y sin consulta al repositorio |
| maxPrice=texto | 400 del manejo de conversión de Spring |
| Parámetro omitido | 400 del manejo de parámetro obligatorio |

**Depuración:** usar un breakpoint antes de la consulta para comprobar que un valor negativo no llega al repositorio. No modificar el DTO ProductRequest: esta entrada pertenece a la query de un GET.

**Mejora y entrega:** explicar la diferencia entre el mensaje del valor negativo y el del texto no numérico; adjuntar peticiones y resultados.

## Lab 3 — Verificar el contrato de errores y la conservación de datos

**Tiempo estimado: 25–35 minutos. Independiente de los otros labs.**

### Problema

Una respuesta puede mostrar un mensaje correcto y aun así haber cambiado datos por error. El equipo necesita evidencia de que una actualización rechazada mantiene el producto intacto.

### Análisis y diseño

Elegir un producto propio de práctica y registrar sus cuatro valores editables. Definir qué estados, campos y encabezados se revisarán antes de ejecutar las peticiones.

### Tareas

1. Crear un producto propio y guardar el ID real.
2. Intentar cambiar nombre y precio mediante PUT usando un categoryId positivo que hayas comprobado inexistente. Esperar 404 y realizar GET para verificar que los valores originales permanecen.
3. Enviar otro PUT con nombre vacío y precio negativo. Esperar 400 con errores de ambos campos y verificar nuevamente que no cambió el producto.
4. Añadir comprobaciones en tu colección Postman: estado HTTP igual a status del JSON, Content-Type de problema, detail comprensible, instance presente y ausencia de trace y exception.
5. Comparar estas respuestas con los esquemas publicados en /v3/api-docs y en Swagger UI.
6. Ejecutar la prueba GlobalExceptionHandlerTest del fallo inesperado y explicar por qué hay detalle técnico en el log pero no en la respuesta. No crear una ruta de fallo.
7. Desactivar y eliminar el producto propio al terminar.

### Pruebas y aceptación

| Caso | Evidencia |
| --- | --- |
| PUT con categoría inexistente | 404; GET confirma los datos previos |
| PUT con dos campos inválidos | 400; errors incluye ambos; GET sin cambios |
| Error esperado | application/problem+json, status coherente e instance |
| Fallo inesperado simulado | 500 seguro; referencia que permite localizar el registro del servidor |
| Limpieza | PUT available=false y DELETE 204 del ID propio |

**Depuración:** si recibes 400 en vez del 404 previsto, verificar primero que el body cumple todas las restricciones: la validación ocurre antes de comprobar la existencia de categoría.

**Mejora opcional:** automatizar uno de estos escenarios con MockMvc o ampliar una prueba de integración siguiendo las existentes.

## Entrega común

- Archivos modificados de tu copia y README con decisiones y comandos.
- Peticiones reproducibles, resultados esperados y resultados reales.
- Un registro de depuración: síntoma, hipótesis, causa, corrección y nueva comprobación.
- Evidencia de limpieza de tus propios registros, sin borrar datos semilla.

Aplicar las [normas y rúbrica del curso](../../../README.md#normas-de-laboratorios). El docente indicará el plazo. No entregar credenciales, target/, archivos del IDE ni soluciones ajenas.
