# Laboratorios — Sesión 04

Tres retos **secuenciales** sobre la misma demo de sesión 04. En clase se implementó el CRUD de productos y solo el listado de categorías. Ahora completarás el **CRUD de categorías** y ampliarás Category con una descripción. Estos son enunciados, no soluciones implementadas.

Usar el tiempo restante del bloque práctico de 60 minutos y continuar en casa. Las estimaciones son esfuerzo de práctica; no implican terminar los tres labs en clase. El docente indicará el plazo.

## Repaso y preparación

ProductRequest separa datos HTTP de la entidad; los servicios comprueban los datos y usan @Transactional para escribir. La relación sigue siendo Product → Category. Revisar la [demo y guía Postman](../demo/README.md).

| Lab | Cambio respecto a la demo |
| --- | --- |
| 1 | Agregar description a Category y a su tabla sin perder datos |
| 2 | Crear, consultar por ID y actualizar categorías con CategoryRequest |
| 3 | Eliminar categorías vacías y proteger las utilizadas por productos |

Trabajar en **commerce_s04** y en el mismo proyecto. Mantener las rutas de productos, las categorías y productos semilla. Crear datos propios para las pruebas y conservar sus IDs. No agregar entidades nuevas, dependencias, DTO de salida, PATCH, cascadas de borrado ni manejo global de errores.

Seguir **Problema → Análisis → Diseño → Implementación → Pruebas → Depuración → Mejora**. No se necesita otro controller para cada ejercicio: ampliar las clases de categorías existentes.

## Lab 1 — Descripción de la categoría (básico, 20–30 minutos)

**Problema:** el nombre de una categoría no explica qué productos agrupa. Se necesita una descripción breve.

**Diseño:** la propiedad Java y la columna SQL se llamarán **description**. Será String / VARCHAR(255). Para conservar las filas existentes, la columna permitirá NULL; más adelante el DTO exigirá descripción al crear o actualizar categorías por HTTP.

**Tareas:**

1. Revisar **Category** y la tabla **categories**. Registrar cuántas categorías y productos hay antes del cambio.
2. En Workbench escribir y ejecutar una instrucción **ALTER TABLE** que añada description como VARCHAR(255) nullable en commerce_s04.categories. Comprobar antes que la columna no exista; no ejecutar el cambio dos veces.
3. Actualizar **database/schema.sql** para que una instalación nueva incluya la columna. Entender que cambiar CREATE TABLE IF NOT EXISTS no modifica una tabla ya existente.
4. Documentar el ALTER utilizado en tu entrega. Mantener **ddl-auto=validate**; no sustituirlo por update ni borrar/recrear la base.
5. En **Category**, añadir el atributo privado **description**, mapearlo con **@Column(length = 255)** y crear **getDescription()** y **setDescription(...)**.
6. Conservar el constructor sin argumentos requerido por JPA y el constructor existente que recibe name, para no romper usos previos. La descripción de una categoría antigua puede ser null.
7. Reiniciar y comprobar **GET /api/categories**. Revisar también un producto: su objeto category debe incluir description.
8. Comprobar que los conteos y las relaciones existentes no cambiaron.

| Caso | Resultado esperado |
| --- | --- |
| Esquema y entidad actualizados | La aplicación arranca |
| GET /api/categories | 200; categorías con description, inicialmente null si no se asignó |
| GET /api/products/1 | 200; conserva category.id y muestra su descripción |
| Entidad modificada sin columna SQL | Arranque rechazado por validación del esquema |

**Depuración:** si falta la columna, verificar la base y aplicar el cambio SQL; no desactivar validate. **Mejora:** explicar por qué admitir NULL durante la ampliación evita inventar descripciones para los datos antiguos.

## Lab 2 — Crear, consultar y editar categorías (intermedio, 35–45 minutos)

**Problema:** el encargado necesita mantener categorías desde Postman, sin insertar sus datos manualmente en MySQL.

**Diseño:** reutilizar **CategoryRepository, CategoryService y CategoryController**. Solo se necesita una clase nueva: **CategoryRequest**, siguiendo ProductRequest. No modificar el DTO de productos.

**Tareas:**

1. Crear **CategoryRequest** en dto con name y description, ambos String; constructor sin argumentos, getters y setters. No incluir id, @Entity ni @Service.
2. En **CategoryService**, crear **findById**, **create** y **update**. Mantener la inyección por constructor del repositorio.
3. Comprobar en el servicio que name no sea nulo ni esté en blanco y tenga máximo 80 caracteres; description debe cumplir lo mismo con máximo 255. Definir estas longitudes sobre el texto sin espacios iniciales/finales.
4. Rechazar entradas inválidas con **400** usando el mecanismo simple visto en clase. La columna admite NULL por compatibilidad, pero las nuevas escrituras HTTP exigen descripción.
5. En create, construir una Category, asignar ambos valores y guardarla mediante el repositorio; MySQL genera el ID. Utilizar el constructor existente y el setter de descripción.
6. En update, buscar primero el ID; si no existe, devolver **404**. Cambiar name y description conservando el ID; añadir setName en Category si hace falta.
7. Anotar create y update con **@Transactional**; mantener las lecturas con readOnly=true.
8. En **CategoryController**, conservar GET /api/categories y agregar las tres rutas de la tabla. Recibir el DTO con **@RequestBody** y el ID con **@PathVariable**.
9. Probar con una categoría propia, por ejemplo name = Accesorios de oficina y description = Artículos para organizar el escritorio. Cambiar ambos textos mediante PUT y verificar en MySQL.

| Petición | Resultado esperado |
| --- | --- |
| POST /api/categories con name y description válidos | 201; categoría con ID y Location /api/categories/ID |
| GET /api/categories/ID_CREADO | 200; ambos textos guardados |
| PUT /api/categories/ID_CREADO con ambos campos | 200; mismo ID y datos actualizados |
| GET o PUT con ID positivo inexistente | 404 |
| POST con descripción vacía o nombre demasiado largo | 400; no se crea una categoría |
| PUT solo con name | 400; la categoría conserva sus datos anteriores |

PUT requiere ambos campos, igual que el reemplazo de campos editables de productos. En Postman utilizar **Body → raw → JSON**; escribir tú mismo el cuerpo con los dos nombres de propiedad. No enviar id.

**Depuración:** comparar el DTO recibido con la entidad guardada; si description sigue siendo null, revisar dónde se asigna. **Mejora:** explicar por qué una columna nullable y un campo obligatorio en una operación HTTP responden a necesidades distintas.

## Lab 3 — Borrado protegido y relación con productos (intermedio, 25–35 minutos)

**Problema:** eliminar una categoría con productos dejaría referencias inválidas. El encargado debe reasignar esos productos antes de borrarla.

**Análisis y diseño:** una categoría vacía puede eliminarse; una utilizada debe devolver **409 Conflict** y conservarse. Este estado expresa que la operación entra en conflicto con el estado actual del catálogo. La clave foránea sigue siendo la protección final en MySQL.

**Tareas:**

1. En **ProductRepository**, declarar una consulta derivada **existsByCategory_Id(Long categoryId)** con retorno boolean. A diferencia de findBy, existsBy responde si hay al menos una coincidencia.
2. Inyectar ProductRepository por constructor en **CategoryService**, junto al repositorio de categorías.
3. Crear **delete(Long id)** con **@Transactional**: comprobar que la categoría exista, consultar si tiene productos y eliminarla solo cuando esté vacía.
4. Para ID inexistente, devolver **404**. Si hay productos, usar **ResponseStatusException** con **409 Conflict**, sin un manejador global.
5. En **CategoryController**, agregar **@DeleteMapping** para **/api/categories/{id}**. Delegar en el servicio y responder **204 sin cuerpo** cuando se complete.
6. Crear dos categorías propias mediante el POST del lab 2; anotar sus IDs como A y B. Crear un producto propio mediante el POST de productos, asociado a A.
7. Intentar borrar A: esperar 409. Comprobar que A y el producto siguen existiendo y relacionados.
8. Usar el **PUT de productos ya implementado**, con todos sus campos, para cambiar categoryId a B. Comprobar por GET y SQL.
9. Borrar A: ahora debe devolver 204; un GET posterior devuelve 404. El producto debe seguir asociado a B.
10. Limpiar únicamente tus datos: primero eliminar el producto, luego B. No tocar los registros semilla ni desactivar la FK.

| Caso | Resultado esperado |
| --- | --- |
| DELETE categoría inexistente | 404 |
| DELETE categoría A con un producto | 409; no desaparece ningún registro |
| PUT producto con categoryId=B | 200; mismo producto, nueva categoría |
| DELETE A después de reasignar su producto | 204; GET A devuelve 404 |
| GET del producto después del borrado de A | 200; conserva su relación con B |

No añadir CascadeType.REMOVE ni borrar productos automáticamente. La comprobación previa ofrece un error comprensible en esta práctica secuencial; no resuelve por sí sola una carrera entre peticiones concurrentes. Mantener la FK y no introducir bloqueos ni un tratamiento global de conflictos en este lab.

**Depuración:** colocar un breakpoint en existsByCategory_Id y verificar el ID consultado. **Mejora:** explicar por qué un 409 anterior al borrado no demuestra rollback de una sentencia ya ejecutada.

## Entrega y verificaciones

Entregar cambios de los tres labs, el ALTER aplicado y schema.sql actualizado, peticiones guardadas de categorías en Postman y un registro de estados y resultados SQL. No modificar la colección de la demo para ocultar errores: crear una carpeta propia de peticiones para categorías.

Ejecutar **mvn verify** y, con MySQL preparado, **mvn -Pmysql-it verify** desde demo. Las pruebas existentes verifican la demo de productos; no cubren automáticamente tu CRUD de categorías. Complementarlas con todos los casos manuales de estas tablas y una comprobación de que los endpoints de productos siguen funcionando.

Conservar datos semilla y documentar la limpieza de tus IDs. No incluir credenciales, target/ ni archivos del IDE. Aplicar la [rúbrica del curso](../../../README.md#evaluación-orientativa): funcionalidad 40 %, comprobaciones 25 %, claridad 20 % y depuración/mejora 15 %.
