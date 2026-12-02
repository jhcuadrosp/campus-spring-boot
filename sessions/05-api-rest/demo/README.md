# Demo — Contrato REST, DTO y validación

**Commerce API · Sesión 05.** Java 21, Spring Boot 4.1.2, Maven 3, MySQL real y paquete edu.jhcp.springboot.commerce. Demo independiente basada en sesión 04; no modifica sus archivos ni depende de su build.

## Preparación antes de la práctica

1. Ejecutar [schema.sql](../database/schema.sql) y después [data.sql](../database/data.sql) en Workbench. Crean commerce_s05 con tres categorías y seis productos ficticios; no borran filas ni sobrescriben IDs existentes.
2. Abrir este pom.xml como proyecto independiente en IntelliJ. Seleccionar JDK 21 para proyecto, importador y runner, y **Bundled (Maven 3)**.
3. Recargar Maven. Se añade spring-boot-starter-validation; Boot administra su versión y la implementación de Jakarta Validation.
4. Configurar DemoApplication con DB_URL=jdbc:mysql://localhost:3306/commerce_s05, DB_USERNAME y DB_PASSWORD locales. No guardar secretos en archivos versionados. Un .env no se carga automáticamente.
5. Detener otras demos en 8080 y ejecutar DemoApplication.
6. Abrir **http://localhost:8080/**. El frontend conserva diseño, filtros, CRUD y marca **@JavierCuadrosTech**. Spring Boot lo sirve desde static/ sin otro servidor ni CORS.

Se conservan ddl-auto=validate, spring.sql.init.mode=never y open-in-view=false. Los scripts se ejecutan manualmente; si una tabla existente es incompatible, IF NOT EXISTS no la migra.

Para Postman recomendamos la [aplicación de escritorio](https://www.postman.com/downloads/). Si usas Postman web, instalar y ejecutar [Desktop Agent](https://www.postman.com/downloads/postman-agent/) y seleccionarlo. Cloud Agent no puede acceder al localhost de tu equipo. No se requiere autenticación.

## 1. Problema → Análisis → Diseño del contrato (10 minutos)

La tienda necesita saber qué enviar y qué esperar. Un contrato incluye método, ruta, parámetros, cuerpo, estados y encabezados; no basta con que el código compile.

| Petición | Entrada | Respuesta correcta |
| --- | --- | --- |
| GET /api/products | categoryId opcional en query | 200; lista de ProductResponse |
| GET /api/products/{id} | ID en ruta | 200; ProductResponse |
| GET /api/products/available | Sin body | 200; lista de disponibles |
| GET /api/products/by-price?maxPrice=100 | Precio máximo obligatorio | 200; lista |
| GET /api/categories | Sin body | 200; lista de CategoryResponse |
| POST /api/products | ProductRequest completo | 201; ProductResponse y Location |
| PUT /api/products/{id} | ID y ProductRequest completo | 200; mismo ID, valores sustituidos |
| DELETE /api/products/{id} | ID en ruta, sin body | 204; sin cuerpo |

Todas las rutas usan recursos en plural. Las rutas de filtros se conservan por compatibilidad con la sesión anterior. No combinan disponibilidad, categoría y precio entre sí.

**Ruta:** identifica el recurso, por ejemplo /products/7. **Query:** modifica una búsqueda, por ejemplo ?categoryId=2. **Body:** transporta los datos de una creación o actualización. Content-Type: application/json describe el cuerpo enviado; Location indica dónde consultar el recurso creado.

GET no cambia datos. POST puede crear una fila nueva cada vez: no es idempotente. PUT repetido con los mismos datos deja el mismo estado final. DELETE repetido mantiene el recurso ausente, aunque la primera respuesta sea 204 y la siguiente 404. Idempotencia no exige respuestas idénticas.

## 2. DTO de salida y conversión manual (20 minutos)

Antes, el controller devolvía Product. Ahora entrega ProductResponse y la categoría es CategoryResponse. El JSON mantiene su forma, pero ya no depende directamente de los getters de una entidad JPA.

| Clase | Propiedades y responsabilidad |
| --- | --- |
| ProductRequest | name, price, available, categoryId; entrada HTTP |
| ProductResponse | id, name, price, available, category; salida pública |
| CategoryResponse | id y name; categoría pública |
| Product / Category | Identidad, columnas y relación persistente |

Recorrido:

```text
JSON → @Valid ProductRequest → servicio → entidad → repositorio → MySQL
                                  ↓
                   ProductResponse + CategoryResponse → JSON
```

Pasos de lectura e implementación:

1. Abrir dto/CategoryResponse y dto/ProductResponse. Observar constructor, campos final y getters; no llevan @Entity, @Service ni setters.
2. Abrir ProductService.toResponse. Copiar explícitamente los valores que queremos publicar y construir el DTO anidado de categoría.
3. Revisar toResponses: recorre una lista de entidades y construye una lista de DTO mediante un bucle.
4. Observar que la conversión se hace dentro del servicio transaccional; las entidades no salen al controller.
5. Revisar CategoryService y los dos controllers: sus retornos HTTP solo usan DTO o una respuesta vacía.
6. Comparar GET /api/products/1 con la sesión 04. El frontend debe seguir encontrando category.id y category.name.

Los DTO de salida no tienen por qué repetir todas las columnas. En esta demo conservan los campos públicos previos deliberadamente. No se agrega una biblioteca de mapeo ni una interfaz innecesaria.

## 3. Validar las entradas (15 minutos)

Abrir ProductRequest y explicar las anotaciones:

| Anotación | Campo | Qué comprueba |
| --- | --- | --- |
| @NotBlank | name | No nulo, vacío ni solo espacios |
| @Size(max=120) | name | Hasta 120 caracteres en el valor recibido |
| @NotNull | price | El precio debe estar presente |
| @DecimalMin("0.00") | price | Cero o mayor |
| @Digits(integer=8, fraction=2) | price | Hasta ocho dígitos enteros y dos decimales |
| @NotNull | available | Debe enviarse; false es válido |
| @NotNull y @Positive | categoryId | Debe enviarse y ser mayor que cero |

@Size, @Digits y @Positive por sí solas no expresan obligatoriedad; por eso se combinan con las restricciones de ausencia correspondientes. Boolean permite distinguir false de null.

En los métodos POST y PUT del controller, **@Valid @RequestBody ProductRequest** hace que Spring valide el DTO antes de ejecutar el método. Si falla, responde 400. [Documentación de Spring MVC](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/requestbody.html).

Las comprobaciones manuales de formato de sesión 04 se sustituyen por estas anotaciones. La existencia del producto o categoría sigue en el servicio: **un ID positivo no garantiza que exista**.

Precisiones del contrato: @Size mide el texto recibido antes del trim que hace el servicio; @Digits limita también la escala decimal recibida. Enviar precios con hasta dos decimales. Estos detalles hacen más explícitas las reglas de entrada respecto a sesión 04.

@Valid no se ejecuta mágicamente al hacer new ProductRequest ni al llamar directamente al servicio desde Java. Los llamadores internos deben proporcionar datos válidos; las pruebas aisladas usan un validador real para comprobar la frontera HTTP. No se implementa validación de métodos de servicio en esta sesión.

## 4. Pruebas → Depuración → Mejora (15 minutos)

### Crear y revisar el contrato

En Postman usar POST http://localhost:8080/api/products, Body → raw → JSON:

```json
{
  "name": "Cámara web",
  "price": 99.90,
  "available": true,
  "categoryId": 1
}
```

Esperar 201, Content-Type JSON y Location /api/products/ID_GENERADO. Copiar el ID real; no asumir un número fijo. La respuesta tiene:

```json
{
  "id": 7,
  "name": "Cámara web",
  "price": 99.90,
  "available": true,
  "category": { "id": 1, "name": "Periféricos" }
}
```

El ID 7 es ilustrativo. categoryId solo pertenece a la entrada; category pertenece a la salida. El orden de propiedades y la representación 99.9/99.90 no cambian el valor.

Hacer GET al ID creado, PUT con los cuatro campos (por ejemplo cambiar price a 119.90 y categoryId a 2), repetir PUT y comprobar que no aparece otra fila. Borrar con DELETE sin body: 204 vacío; repetir GET o DELETE: 404. No borrar productos semilla.

### Matriz de fallos

| Caso | Estado esperado |
| --- | --- |
| Nombre vacío, solo espacios o mayor de 120 caracteres | 400 |
| Precio omitido, negativo, 1.001 o 100000000 | 400 |
| available omitido | 400 |
| categoryId omitido, cero o negativo | 400 |
| categoryId positivo inexistente | 404 |
| PUT incompleto | 400; sin cambios en el producto |
| JSON mal formado / ID no numérico | 400 |
| Body con Content-Type text/plain | 415 |
| GET de colección sin coincidencias | 200 y [] |
| GET de producto inexistente | 404 |

No afirmar que un error siempre tenga cierta lista de campos o mensaje: todavía no hay contrato personalizado de errores. Los mensajes de las anotaciones no implican que Spring publique todos esos detalles en la respuesta.

**Depuración:** colocar un breakpoint al inicio de create del controller y enviar name vacío. El método no debe ejecutarse; Spring rechazó el DTO antes. Corregir el nombre y usar categoría inexistente: ahora sí llega al servicio y devuelve 404. Esto diferencia validación de entrada de comprobación de negocio.

### Comprobar con el frontend

Crear un producto propio, editarlo y borrarlo desde la tienda. En DevTools → Network revisar JSON y estados. La página mantiene su validación básica, pero no sustituye al servidor: Postman permite enviar entradas que el formulario impediría.

**Mejora:** identificar un dato interno futuro que no debería añadirse a ProductResponse. El DTO permite mantenerlo privado aunque aparezca en la entidad.

## Colección y reproducción

Importar [commerce-s05.postman_collection.json](commerce-s05.postman_collection.json). baseUrl = http://localhost:8080. Ejecutar en orden: consulta, creación, detalle, actualización, verificación, borrado y casos de error. POST guarda productId; si falla, corregir antes de seguir. Terminar el ciclo antes de repetir POST para no dejar datos de práctica. Los scripts son apoyo docente, no soluciones de los labs.

Desde esta carpeta demo, con Maven 3 y JDK 21 en PATH:

PowerShell:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/commerce_s05'
$env:DB_USERNAME = 'tu_usuario'
$env:DB_PASSWORD = 'tu_clave_local'
mvn spring-boot:run
```

Bash:

```bash
export DB_URL='jdbc:mysql://localhost:3306/commerce_s05'
export DB_USERNAME='tu_usuario'
export DB_PASSWORD='tu_clave_local'
mvn spring-boot:run
```

Stop o Ctrl+C detiene la app; los datos permanecen en MySQL. Eliminar solo productos propios de práctica, nunca vaciar tablas para limpiar.

| Comando | Comprobación |
| --- | --- |
| mvn verify | Validación MVC aislada y empaquetado, sin base |
| mvn -Pmysql-it verify | Añade CRUD real, rollback, forma del JSON y recursos del frontend |

El perfil mysql-it requiere scripts y variables; crea y limpia sus propios IDs. No editar el catálogo en paralelo durante esas pruebas. La verificación de recursos HTTP no equivale a una prueba visual del navegador.

Verificación realizada: mvn -B -ntp verify y mvn -o -B -ntp -Pmysql-it verify terminaron con BUILD SUCCESS usando JDK 21, Maven Bundled 3.9.11 y MySQL 8.4.11. Pasaron seis pruebas de validación MVC y ocho de integración. Se verificaron CRUD, rollback, JSON compatible y acceso HTTP al frontend; no se ejecutó una nueva revisión visual del navegador.

Continúa con los [laboratorios](../labs/README.md).
