# Demo — CRUD de productos con MySQL, DTO y transacciones

Demo independiente de **Commerce API**, sesión 04. Java 21, Spring Boot **4.1.2**, Maven Bundled (Maven 3) e IntelliJ IDEA. Tiempo máximo: **60 minutos**, con ejecución, pruebas y depuración incluidas. Preparar MySQL y Postman antes de clase.

## Página web integrada

Al ejecutar DemoApplication, abrir **http://localhost:8080/**. Spring Boot sirve automáticamente index.html desde src/main/resources/static/. No abrir el HTML con doble clic ni con otro servidor: JavaScript consume rutas relativas /api en el mismo origen.

Los archivos están separados: static/index.html contiene la estructura, static/css/styles.css el diseño y las animaciones, static/js/app.js las llamadas fetch y static/images/product-placeholder.svg la ilustración genérica. Los productos no tienen imágenes propias en el modelo. La tipografía externa es opcional; si no carga, se usa la fuente del sistema.

La página permite listar, filtrar por categoría, mostrar disponibles o buscar por precio máximo. Son modos independientes, como los endpoints de la demo. El formulario Nuevo producto envía POST; Editar consulta el detalle y envía PUT con los cuatro campos de ProductRequest; Eliminar pide confirmación y envía DELETE sin cuerpo. Se conserva el filtro después de guardar: un producto puede dejar de aparecer si ya no coincide.

Para clase: abrir las herramientas del navegador → Network, crear un producto propio y observar URL, método, cuerpo JSON y estado 201. Editarlo y verificar PUT/200; eliminarlo y verificar DELETE/204, seguido de GET/404 en Postman. El frontend comprueba campos básicos y muestra errores; el servicio sigue siendo responsable de validar. No hay autenticación: es una demo local, no una tienda lista para publicar.

Comprobar que la conexión de la aplicación apunte a **commerce_s04** antes de escribir datos. Si tu configuración local apunta a commerce_s03, las acciones de esta página modificarían esa otra base. Puedes sobrescribirla desde los argumentos de ejecución con --spring.datasource.url=jdbc:mysql://localhost:3306/commerce_s04.

El diseño se adapta a móvil, admite navegación por teclado y reduce las animaciones cuando el sistema solicita movimiento reducido. Los nombres recibidos de la API se insertan con textContent, sin interpretarlos como HTML.

## Problema → Análisis → Diseño

El encargado de la tienda necesita crear y mantener productos. Ya conocemos Product, Category y las consultas de sesión 03. Ahora agregamos escritura, conservando el mismo modelo y una base independiente: **commerce_s04**.

```text
Postman: JSON
    → ProductController (@RequestBody ProductRequest)
    → ProductService (comprobaciones, categoría y transacción)
    → ProductRepository
    → Hibernate → MySQL

Respuesta: Product → JSON y estado HTTP
```

La base de esta demo procede conceptualmente de sesión 03, sin dependencia Maven entre proyectos. Se conservan sus consultas por categoría, JPQL de disponibles y SQL nativo por precio. Los archivos de sesión 03 no se modifican.

### DTO frente a entidad

**DTO** significa Data Transfer Object: un objeto que transporta datos entre partes de la aplicación.

| ProductRequest: entrada HTTP | Product: persistencia |
| --- | --- |
| Está en el paquete dto | Está en el paquete entity |
| No tiene @Entity ni @Service | Tiene @Entity y @Table |
| Recibe name, price, available y categoryId | Guarda id, name, price, available y Category |
| categoryId es un Long | category es una referencia a una entidad |
| No incluye id | MySQL genera id al crear |
| Usa Boolean para detectar un available omitido | Usa boolean porque la columna no admite null |

Son **cuatro propiedades de entrada**: nombre, precio, disponibilidad e ID de categoría. ProductRequest no es una tabla ni un bean de servicio. El convertidor JSON crea el DTO y completa sus propiedades mediante sus setters. Los getters permiten que el servicio lea los valores.

El DTO evita recibir directamente una entidad que contenga ID y relaciones modificables. En esta introducción transformamos sus datos manualmente; no necesitamos otra biblioteca. Las respuestas aún devuelven entidades: el DTO de salida se trabajará en sesión 05.

## 1. Preparación y repaso (5 minutos)

1. En Workbench ejecutar completo [schema.sql](../database/schema.sql) y después [data.sql](../database/data.sql).
2. Verificar tres categorías y seis productos en commerce_s04. Los scripts no borran datos ni sobrescriben IDs existentes; IF NOT EXISTS no migra una tabla incompatible.
3. Abrir el pom.xml de esta demo como proyecto independiente en IntelliJ. No crear otro repositorio Git ni otra carpeta demo.
4. Configurar Project SDK, importador y runner Maven con JDK 21; Maven home path: **Bundled (Maven 3)**.
5. En la configuración de ejecución de DemoApplication definir:

| Variable | Valor |
| --- | --- |
| DB_URL | jdbc:mysql://localhost:3306/commerce_s04 |
| DB_USERNAME | Tu usuario local de MySQL |
| DB_PASSWORD | Tu contraseña local |

No guardar credenciales en archivos versionados. Un .env no se carga automáticamente. Detener otras demos que usen 8080; recargar Maven y ejecutar DemoApplication.

La configuración conserva ddl-auto=validate, spring.sql.init.mode=never y open-in-view=false. Hibernate verifica el esquema, los scripts se ejecutan manualmente y los datos de la respuesta deben estar disponibles al salir del servicio. La categoría mantiene la carga EAGER introductoria de sesión 03. show-sql y format_sql permiten observar las consultas.

### Preparar Postman

**Preparar el acceso a localhost antes de clase.** Para esta guía recomendamos descargar e instalar la [aplicación Postman de escritorio](https://www.postman.com/downloads/). Ejecuta Postman y Spring Boot en el mismo equipo: localhost:8080 debe apuntar a tu aplicación local.

Si prefieres usar **Postman en el navegador**, descarga e instala el [Postman Desktop Agent](https://www.postman.com/downloads/postman-agent/), mantenlo ejecutándose y selecciona **Desktop Agent** en el selector de agentes de Postman web antes de enviar las peticiones. Este enlace descarga el agente local, no la aplicación completa de Postman.

**No selecciones Cloud Agent para esta demo:** envía las peticiones desde los servidores de Postman y no puede acceder al localhost de tu equipo. La aplicación de escritorio envía las peticiones localmente sin necesitar un agente adicional. Consulta las [diferencias oficiales entre agentes](https://learning.postman.com/docs/getting-started/basics/about-postman-agent/).

Usaremos **Postman de escritorio** como cliente HTTP; IntelliJ sigue siendo el IDE. En Postman crear una petición HTTP, elegir método, escribir URL y pulsar Send. Para POST y PUT seleccionar **Body → raw → JSON** y comprobar Content-Type: application/json. Para GET y DELETE seleccionar Body: none. No se requiere autenticación: elegir No Auth.

Puede utilizarse Insomnia enviando los mismos métodos, URLs, encabezados y cuerpos. La guía y colección de clase se concentran en Postman. La [documentación de Postman](https://learning.postman.com/docs/use/send-requests/create-requests/parameters) explica la selección de cuerpo JSON.

Primera comprobación: GET http://localhost:8080/api/categories. Debe devolver 200 con las categorías 1 Periféricos, 2 Audio y 3 Almacenamiento.

## 2. Crear un producto: POST (15 minutos)

### Leer e implementar el flujo

1. Abrir dto/ProductRequest.java. Identificar sus cuatro propiedades, constructor vacío, getters y setters.
2. Abrir ProductService.create. Primero comprueba datos; luego busca Category por ID; finalmente construye Product y llama a save.
3. Observar que el nuevo Product no tiene ID asignado. Con IDENTITY, MySQL genera el identificador.
4. Abrir ProductController.create: @PostMapping atiende POST y @RequestBody convierte el JSON a ProductRequest.
5. ResponseEntity.created devuelve **201 Created**, el producto y el encabezado **Location** con su ruta.

**Pregunta:** ¿por qué el servicio busca la categoría? Porque recibir categoryId no demuestra que esa categoría exista; no debemos crear otra categoría solo por recibir su ID.

### Probar el INSERT desde Postman

- Método: **POST**.
- URL: **http://localhost:8080/api/products**.
- Body → raw → JSON:

```json
{
  "name": "Cámara web",
  "price": 99.90,
  "available": true,
  "categoryId": 1
}
```

Pulsar Send. Esperar **201**; la respuesta contiene un id generado y un objeto category con id y name. Copiar el ID recibido; **no asumir que será 7**. No enviar id ni el objeto category en el cuerpo.

El encabezado Location será /api/products/ID_GENERADO. Hacer GET a esa ruta y comprobar 200. En Workbench ejecutar, sustituyendo el marcador por el número real:

```sql
SELECT id, name, price, available, category_id
FROM commerce_s04.products
WHERE id = ID_GENERADO;
```

Observar el INSERT en la consola. **POST no es el SQL INSERT**: es una petición HTTP que termina provocando una inserción mediante el servicio y JPA. Repetir POST puede crear otro producto, incluso con el mismo nombre.

## 3. Actualizar un producto: PUT (15 minutos)

En ProductService.update, localizar el producto por el ID de la URL antes de modificarlo. Buscar también la categoría existente y cambiar nombre, precio, disponibilidad y categoría. El ID se conserva.

El producto consultado queda administrado por JPA dentro de la transacción. Hibernate detecta los cambios al confirmar; save se mantiene explícito para comparar las operaciones CRUD, aunque no es imprescindible para esa entidad ya administrada. **save no significa siempre INSERT**.

En Postman:

- Método: **PUT**.
- URL: **http://localhost:8080/api/products/ID_GENERADO**.
- Body → raw → JSON:

```json
{
  "name": "Cámara web HD",
  "price": 119.90,
  "available": false,
  "categoryId": 2
}
```

Esperar **200** con el mismo ID, los nuevos datos y categoría Audio. Repetir GET y la consulta SQL anterior para comprobar que category_id ahora vale 2.

En esta API, PUT exige **todos los campos editables**. Enviar solo price devuelve 400; no implementamos actualización parcial PATCH. PUT a un producto inexistente devuelve 404 y no crea una nueva fila.

## 4. Eliminar un producto: DELETE (10 minutos)

Abrir ProductService.delete: busca el producto y llama a delete. No usamos cascada REMOVE hacia Category; eliminar el producto no elimina su categoría.

En Postman:

1. Seleccionar **DELETE**.
2. URL: **http://localhost:8080/api/products/ID_GENERADO**.
3. Body: **none**. El ID va en la URL.
4. Pulsar Send: esperar **204 No Content**. Un cuerpo vacío es el resultado correcto.
5. Hacer GET al mismo ID: esperar **404**.
6. Repetir la consulta SQL: no debe devolver filas.
7. Consultar GET /api/categories: la categoría sigue existiendo.

Practicar sobre el producto creado en el paso 2; conservar los seis productos semilla. En esta API repetir DELETE sobre un ID eliminado devuelve 404. No reejecutar data.sql para comprobar un borrado: el script volvería a insertar los IDs semilla faltantes.

## 5. Pruebas → Depuración → Mejora (15 minutos)

### Casos válidos y errores

| Caso | Resultado |
| --- | --- |
| GET /api/products | 200; lista |
| GET /api/products?categoryId=2 | 200; productos de categoría 2 |
| GET /api/products/available | 200; consulta JPQL |
| GET /api/products/by-price?maxPrice=100 | 200; consulta nativa |
| POST válido | 201; ID generado y Location |
| PUT válido | 200; mismo ID, nuevos datos |
| DELETE válido | 204; sin cuerpo |
| Nombre vacío o mayor de 120 caracteres | 400 |
| Precio negativo, mayor de 99999999.99 o con más de dos decimales significativos | 400 |
| Precio, available o categoryId omitido | 400 |
| categoryId menor o igual a cero | 400 |
| Categoría positiva inexistente | 404 |
| Producto inexistente en GET, PUT o DELETE | 404 |
| ID no numérico o JSON mal formado | 400 |
| Enviar JSON como text/plain | 415 |

Precio cero y available=false son válidos. El precio admite hasta dos decimales; los ceros finales adicionales no cambian su valor. La API usa comprobaciones Java explícitas y ResponseStatusException como mecanismo introductorio. No depende de un formato personalizado para los errores ni promete que el mensaje interno se publique. Bean Validation y manejo global se estudiarán después.

### Observar una actualización rechazada

Crear un producto de práctica. Hacer PUT cambiando nombre y precio, pero enviando categoryId=9223372036854775807, ausente en la base de clase. Esperar 404 y verificar con GET que los datos originales permanecen.

Este caso demuestra rechazo **antes de modificar la entidad**; no es prueba de rollback de un SQL ya ejecutado. Para observar rollback real usamos la prueba siguiente.

### Entender @Transactional y rollback

@Transactional en create, update y delete delimita una operación de escritura. Cuando la llamada pasa por el servicio administrado por Spring, este inicia o participa en una transacción y confirma los cambios si todo termina correctamente. Una RuntimeException que sale de la operación provoca rollback por defecto. No todas las excepciones tienen ese comportamiento sin configuración adicional. [Reglas de Spring](https://docs.spring.io/spring/reference/7.0/data-access/transaction/declarative/rolling-back.html).

La anotación readOnly=true de la clase expresa la intención de lectura para los otros métodos; no sustituye permisos de base de datos. Los métodos de escritura la sobrescriben. Las llamadas internas entre métodos del mismo objeto no crean otra transacción mediante el proxy: update y delete ya tienen su transacción exterior.

Para la demostración docente abrir **ProductCrudMySqlIT**, método **rollsBackEvenAfterSqlWasSentToMySql**:

1. Inicia una transacción de prueba.
2. Llama al servicio real para crear un producto propio.
3. Fuerza el envío del SQL con flush y comprueba que la fila existe dentro de esa transacción.
4. Provoca una IllegalStateException después del INSERT.
5. Comprueba desde fuera que el ID no existe: se revirtió la inserción.

TransactionTemplate es apoyo de la prueba, no una clase que los estudiantes deban reproducir en sus labs. **Flush envía SQL; commit confirma los cambios.** Un rollback puede dejar huecos en AUTO_INCREMENT: los IDs no son un contador de filas.

No se añade a la API una ruta para provocar fallos. Para depurar el CRUD colocar breakpoints en el controller y el servicio, inspeccionar el DTO, la categoría encontrada y el ID antes/después de save.

### Diagnóstico rápido

| Síntoma | Comprobar |
| --- | --- |
| No conecta con MySQL | Servicio activo, puerto, DB_URL y credenciales locales |
| Error de validación del esquema | Ejecutar schema.sql y revisar commerce_s04 |
| 404 inesperado | ID y base correctos; categorías disponibles |
| 400 con available omitido | El DTO distingue null de false |
| 415 al enviar POST | Body raw JSON y Content-Type application/json |
| Se crea otro producto al repetir POST | Cada envío es una creación; usar PUT para editar el existente |
| 8080 ocupado | Detener la demo de otra sesión |
| El IDE no sincroniza | JDK 21 y Maven Bundled (Maven 3) |

Como mejora, explicar qué cambiaría al agregar un DTO de salida para no exponer directamente Product. No implementarlo aún.

## Colección Postman lista para importar

1. En Postman elegir **Import** y seleccionar [commerce-s04.postman_collection.json](commerce-s04.postman_collection.json).
2. Revisar la variable de colección **baseUrl**: http://localhost:8080.
3. Ejecutar las peticiones **01 a 09 en orden**, manualmente con Send.
4. El POST válido guarda automáticamente el ID en **productId** mediante un script de apoyo. También puedes copiar el ID manualmente en las URLs.
5. PUT, GET y DELETE utilizan ese ID. Si el POST falla, detenerse y corregirlo antes de continuar.
6. Tras DELETE, la petición 08 espera 404 y la 09 espera 400 por precio negativo: son verificaciones correctas.

La colección no tiene contraseñas. No reemplazar productId por el ID de un producto semilla. Terminar cada ciclo antes de volver a ejecutar POST; si interrumpes después de crear, conserva el ID para limpiar ese producto con DELETE. Los scripts de comprobación son apoyo docente, no contenido obligatorio de Java.

## Ejecutar y verificar el proyecto

Abrir una terminal en esta carpeta demo, con JDK 21 y Maven 3 en PATH. Los valores siguientes son marcadores ficticios.

PowerShell:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/commerce_s04'
$env:DB_USERNAME = 'tu_usuario'
$env:DB_PASSWORD = 'tu_clave_local'
mvn spring-boot:run
```

Bash:

```bash
export DB_URL='jdbc:mysql://localhost:3306/commerce_s04'
export DB_USERNAME='tu_usuario'
export DB_PASSWORD='tu_clave_local'
mvn spring-boot:run
```

Stop en IntelliJ o Ctrl+C detiene la aplicación. MySQL conserva los datos. La limpieza manual consiste en eliminar únicamente los productos de práctica identificados; no borrar la base para reiniciar la clase.

| Comando desde demo | Alcance |
| --- | --- |
| mvn verify | Pruebas aisladas del servicio y empaquetado, sin MySQL |
| mvn -Pmysql-it verify | Añade integración CRUD/HTTP y rollback con MySQL real |

Verificación realizada: mvn -o -B -ntp verify y mvn -o -B -ntp -Pmysql-it verify finalizaron con BUILD SUCCESS, usando JDK 21, Maven Bundled 3.9.11 y MySQL 8.4.11. Pasaron 5 pruebas aisladas y 6 de integración. La prueba de integración comprobó escritura, actualización de categoría, eliminación, errores sin cambios parciales y rollback tras enviar SQL. Se usó la caché Maven local existente.

Las pruebas de integración requieren scripts y variables preparados. Crean sus propios productos y limpian solo sus IDs al terminar, sin borrar tablas ni datos semilla. Evitar modificaciones concurrentes del catálogo mientras se ejecutan. El servidor de pruebas usa un puerto libre.

Continuar con los [laboratorios](../labs/README.md). No se necesita otra demo instalada para compilar esta.
