# Laboratorios — Sesión 05

Tres retos complementarios: validación de categorías, respuesta resumida y pruebas del contrato. Trabajar en la **demo 05** sin crear otro proyecto. Solo enunciados, sin soluciones. Avanzar si queda tiempo del bloque práctico de 60 minutos y continuar en casa; entrega según indicación docente.

Seguir **Problema → Análisis → Diseño → Implementación → Pruebas → Depuración → Mejora**. Mantener Product y Category, Java 21, Boot 4.1.2 y commerce_s05. No agregar dependencias, seguridad, OpenAPI, PATCH, paginación ni manejo global de errores.

## Lab 1 — Validar categorías y separar su respuesta (intermedio, 30–40 minutos)

**Problema:** las categorías también necesitan un contrato de entrada claro y una respuesta independiente de JPA.

**Prerrequisito específico:** haber completado los labs de sesión 04: description, CategoryRequest y CRUD de categorías con borrado protegido. Esas soluciones no están incluidas en la demo 05. Si están pendientes, completar ese trabajo antes de este lab; los labs 2 y 3 pueden avanzarse de forma independiente.

**Preparación:** incorporar tus cambios de categorías a la demo 05 manualmente, conservando los DTO y controllers de productos de esta sesión. Aplicar tu ampliación SQL de description a commerce_s05 sin borrar datos y actualizar su schema.sql. No copiar pom.xml, credenciales ni todo el proyecto anterior sobre el actual.

**Tareas:**

1. En tu CategoryRequest, usar @NotBlank y @Size para name (80) y description (255).
2. En POST y PUT de CategoryController, usar @Valid con @RequestBody.
3. Sustituir las comprobaciones manuales equivalentes de formato. Conservar las verificaciones de existencia y de productos asociados en el servicio.
4. Ampliar CategoryResponse con description y adaptar su constructor y todos sus mapeos, incluido el objeto anidado en ProductResponse.
5. Retornar DTO en listado, detalle, creación y actualización; nunca Category directamente.
6. Probar con categorías y productos propios, conservando la semilla.

| Caso | Resultado esperado |
| --- | --- |
| POST válido | 201; DTO con id, name y description |
| Descripción vacía / nombre mayor de 80 | 400 |
| PUT incompleto | 400; datos anteriores intactos |
| Categoría inexistente | 404 |
| DELETE categoría con producto asociado | 409; conserva datos |

**Depuración:** comprobar que @Valid esté en ambos métodos de escritura y que el mapeo no omita description. **Mejora:** explicar qué prueba de contrato de la demo debe actualizarse al añadir intencionalmente description a la respuesta. No eliminar aserciones para ocultar errores: ampliar el contrato esperado y justificar el cambio.

## Lab 2 — Una respuesta resumida del catálogo (básico/intermedio, 20–30 minutos)

**Problema:** un selector de productos solo necesita ID, nombre y precio.

**Diseño:** crear un DTO de salida adicional sin modificar ProductResponse ni su JSON, para que la tienda existente continúe funcionando.

**Tareas:**

1. Crear **ProductSummaryResponse** en dto con id, name y price; constructor y getters, sin anotaciones JPA.
2. Añadir un método al servicio que consulte los productos y convierta cada uno a este DTO mediante un bucle.
3. Añadir **GET /api/products/summary** al controller.
4. Retornar una lista ordenada por ID; no incluir category ni available.
5. Comprobar que /api/products y /api/products/{id} conserven sus respuestas originales.

| Caso | Resultado esperado |
| --- | --- |
| GET /api/products/summary | 200; lista con exactamente id, name y price por elemento |
| GET /api/products/1 | 200; contrato completo de ProductResponse |
| Abrir la tienda | Las tarjetas siguen mostrando categoría y disponibilidad |

**Depuración:** revisar el tipo de retorno si aparece una propiedad no solicitada. **Mejora:** explicar por qué no conviene quitar campos de la respuesta original para resolver este nuevo caso.

## Lab 3 — Verificar el contrato desde Postman (intermedio, 25–35 minutos)

**Problema:** el equipo quiere detectar cambios que rompan a sus clientes antes de entregar la API.

**Tareas:**

1. Crear una carpeta propia de pruebas en Postman; reutilizar baseUrl sin copiar credenciales.
2. Diseñar una matriz de POST válido, nombre inválido, precio inválido, categoría positiva inexistente, PUT incompleto y DELETE.
3. En Scripts → Post-response, crear comprobaciones con **pm.test**. Usar **pm.response.code** o **pm.response.to.have.status** para el estado, y **pm.response.json()** únicamente cuando haya un cuerpo JSON.
4. En POST válido comprobar 201, encabezado Location, id numérico y category como objeto. Guardar el ID recibido para las peticiones posteriores.
5. En PUT incompleto comprobar 400 y luego hacer GET para confirmar que el producto no cambió.
6. En DELETE comprobar 204 y cuerpo vacío; no intentar convertir esa respuesta a JSON. Después comprobar GET/404.
7. Ejecutar la secuencia con un producto propio; borrar únicamente ese producto.

No se exige escribir Java nuevo en este lab ni validar la estructura del cuerpo de errores de Spring. Las comprobaciones del contrato se centran en estados, encabezados y propiedades de las respuestas correctas.

**Depuración:** identificar una aserción que falle, explicar si es un error del cliente, del dato o de la API y repetir tras corregir. **Mejora:** justificar qué campos pueden cambiar de valor sin romper el contrato y qué cambios sí lo romperían.

## Entrega

Código y SQL propios de los labs 1–2, colección con las comprobaciones del lab 3 y registro de resultados. Incluir un fallo explicado, evidencias de limpieza de IDs y ejecución de mvn verify; ejecutar mysql-it con base preparada si está disponible. Las pruebas existentes no cubren por sí solas los nuevos endpoints de los labs.

No entregar target/, configuración del IDE ni secretos. [Rúbrica](../../../README.md#evaluación-orientativa): funcionalidad 40 %, comprobaciones 25 %, claridad 20 % y depuración/mejora 15 %.
