# Demo 09 — Autorizar por rol y conectar la tienda con Live Server

**Problema.** Una persona que inició sesión puede consultar su cuenta. Solo el administrador puede modificar el catálogo. ¿Qué sucede si dos personas envían el mismo producto con tokens válidos?

### Matriz de acceso

| Petición | Visitante | CUSTOMER | ADMIN |
| --- | --- | --- | --- |
| POST /api/auth/login | Puede presentar credenciales | Igual | Igual |
| GET /api/products y sus rutas de detalle y filtros | Público | Público | Público |
| GET /api/categories y /api/categories/{id} | Público | Público | Público |
| GET /api/auth/me | 401 | 200, su usuario y roles | 200, su usuario y roles |
| POST /api/products o /api/categories | 401 | 403 | 201 con datos válidos |
| PUT /api/products/{id} o /api/categories/{id} | 401 | 403 | 200 con datos válidos |
| DELETE de esos recursos por ID | 401 | 403 | 204 si las reglas permiten borrar |
| GET /swagger-ui.html y /v3/api-docs | Público | Público | Público |

El login correcto devuelve 200 y un JWT. Un intento con contraseña incorrecta devuelve 401 incluso en la ruta pública. Un administrador puede recibir 400 por un DTO inválido, 404 por un ID inexistente o 409 al intentar borrar una categoría con productos. Abrir el HTML del panel desde Live Server es público.

#### ¿Por qué aparece `hasRole("ADMIN")` y no `hasRole("CUSTOMER")`?

En [SecurityConfig.java](src/main/java/edu/jhcp/springboot/commerce/config/SecurityConfig.java), `.roles("CUSTOMER")` **asigna un rol a la cuenta**. En cambio, `.hasRole("ADMIN")` **exige un rol para una operación**. En esta tienda las escrituras del catálogo son exclusivas del administrador. Ninguna operación es exclusiva del cliente.

Sigue tres peticiones de la cuenta `cliente`:

1. **Ver productos.** `GET /api/products` usa `permitAll()`. El cliente puede ver el catálogo incluso antes del login, igual que un visitante.
2. **Consultar su identidad.** `GET /api/auth/me` usa `authenticated()`. Con un JWT válido, el cliente obtiene su usuario y `roles: ["CUSTOMER"]`. El administrador también puede consultar su propia identidad.
3. **Intentar crear un producto.** `POST /api/products` usa `hasRole("ADMIN")`. El JWT del cliente es válido, pero su autoridad es `ROLE_CUSTOMER`. La regla exige `ROLE_ADMIN` y devuelve **403** antes de entrar al controller.

Si cambiaras la regla de `/me` a `hasRole("CUSTOMER")`, el administrador de esta demo perdería acceso a su propia identidad: su cuenta solo tiene `ROLE_ADMIN`. Por eso usamos `authenticated()` para esa operación compartida. Las demás peticiones que no coinciden con ninguna regla quedan denegadas por `anyRequest().denyAll()`.

### 1. Arrancar ambos proyectos

1. En IntelliJ abre [pom.xml](pom.xml), importa con **Bundled (Maven 3)** y selecciona JDK 21. Spring Boot 4.1.2 conserva los starters de Security, Resource Server, Web MVC y JPA de la sesión 08, MySQL y springdoc. La política de roles y CORS se construye con esas dependencias.
2. Arranca MySQL con el catálogo de la sesión 03 en `localhost:3306/commerce_s03`. Para una instalación nueva utiliza sus [scripts de esquema y datos](../../03-introduccion-jpa/database/). El arranque valida el esquema. Usa registros propios para las escrituras.
3. En **Run → Edit Configurations → Environment variables**, configura las variables de la tabla. Lee sus correspondencias en [application.properties](src/main/resources/application.properties). Detén cualquier demo que ocupe 8080 y ejecuta `DemoApplication.main` en modo Debug.
4. En VS Code usa **File → Open Folder** y selecciona únicamente [frontend/](../frontend/). Con la extensión Live Server instalada, abre `index.html` y elige **Open with Live Server**. Verifica la barra de direcciones: [tienda](http://127.0.0.1:5500/) y [panel](http://127.0.0.1:5500/admin.html). Si el puerto difiere, establece `liveServer.settings.port` en 5500 y reinicia Live Server. Abre [Swagger UI](http://localhost:8080/swagger-ui.html) en el puerto del backend.
5. Abre DevTools → **Network**, selecciona **All** y activa **Preserve log**. Al cargar la tienda verás HTML y JS de 5500 y peticiones al catálogo en 8080. Al terminar detén Live Server e IntelliJ.

| Variable | Valor local |
| --- | --- |
| SPRING_DATASOURCE_USERNAME y SPRING_DATASOURCE_PASSWORD | Usuario MySQL (por defecto root) y contraseña local |
| COMMERCE_ADMIN_USERNAME y COMMERCE_ADMIN_PASSWORD | Usuario por defecto `admin` y una contraseña de práctica elegida por ti |
| COMMERCE_CUSTOMER_USERNAME y COMMERCE_CUSTOMER_PASSWORD | Usuario por defecto `cliente` y otra contraseña de práctica |
| COMMERCE_JWT_SECRET | Texto privado de práctica de al menos 32 bytes UTF-8. El emisor de esta sesión es `commerce-api-s09` y la duración, 900 segundos. |

### 2. Desde la cuenta hasta la autoridad

Sigue este orden en IntelliJ. Para repasar los beans de BCrypt y Nimbus o el tratamiento de credenciales incorrectas, consulta el [recorrido de la sesión 08](../../08-security-jwt/demo/README.md).

1. **Al arrancar**, Spring descubre [SecurityConfig](src/main/java/edu/jhcp/springboot/commerce/config/SecurityConfig.java). `@Configuration`, `@Bean` y `@Value` pertenecen a Spring Framework. Registran la configuración, crean los colaboradores e inyectan sus valores. En `userDetailsService`, `.roles("ADMIN")` registra una autoridad denominada `ROLE_ADMIN`. La otra cuenta lleva `ROLE_CUSTOMER`. El nombre y el hash BCrypt se conservan en memoria Java.
2. **Durante el login**, [AuthController](src/main/java/edu/jhcp/springboot/commerce/controller/AuthController.java) recibe el JSON con `username` y `password`. [AuthService](src/main/java/edu/jhcp/springboot/commerce/service/AuthService.java) pide al manager que compruebe las credenciales. El rol proviene de la cuenta verificada. Pon un breakpoint antes de emitir y evalúa `authenticated.getAuthorities()`.
3. **Al emitir**, [JwtService.issue](src/main/java/edu/jhcp/springboot/commerce/service/JwtService.java) copia las autoridades de rol al claim `roles`, quitando el prefijo. Para el cliente verás `"roles":["CUSTOMER"]`. `sub` contiene el nombre de usuario. La firma cubre ambos campos. El DTO del login conserva `accessToken`, `tokenType` y `expiresIn`.
4. **En otra petición**, el navegador o Postman presenta `Authorization: Bearer <token>`. La cadena usa el decoder para verificar firma, emisor y vigencia. Después `JwtAuthenticationConverter` emplea `JwtGrantedAuthoritiesConverter` para leer `roles` y agregar `ROLE_`. Son clases de Spring Security. Este paso conecta el nombre almacenado en el JWT con el permiso que espera la regla. En `AuthController.me` inspecciona `authentication.getName()` y `authentication.getAuthorities()`. El GET del cliente devuelve, por ejemplo, `{"username":"cliente","roles":["CUSTOMER"]}`.
5. **Al autorizar**, `securityFilterChain` aplica la primera regla que coincide. `permitAll()` abre Swagger, el login y los GET del catálogo. `authenticated()` permite que cada cuenta consulte su identidad. `hasRole("ADMIN")` exige `ROLE_ADMIN` para POST, PUT y DELETE del catálogo. `anyRequest().denyAll()` cierra las rutas restantes. La política está centralizada aquí. En Swagger, `@SecurityRequirement` documenta Bearer y `@ApiResponse` describe el 403 de las operaciones administrativas. Ambas anotaciones son de Swagger Core.

**Sigue el valor de ADMIN en dos peticiones.** Un rol es el nombre que damos a una función del usuario. Una *autoridad* es el permiso concreto que Spring Security puede comparar al decidir si deja pasar una petición.

| Momento | Qué línea seguir | Qué valor observar |
| --- | --- | --- |
| 1. Al preparar la cuenta | `User.withUsername(admin)…roles("ADMIN")` en `SecurityConfig` | El constructor de usuarios de Spring agrega el prefijo convencional y guarda la autoridad `ROLE_ADMIN`. |
| 2. Primer POST: login correcto | `authenticated.getAuthorities()` en `JwtService.issue` | El resultado de la autenticación ya contiene `ROLE_ADMIN`. El usuario solo envió nombre y contraseña. |
| 3. Antes de firmar | `roles.add(authority.getAuthority().substring("ROLE_".length()))`, seguido de `.claim("roles", roles)` | El código de la demo quita el prefijo y crea el campo **`"roles":["ADMIN"]`**. El encoder firma el JWT con ese campo. |
| 4. Siguiente POST: crear producto | `roleConverter()` configura el conversor que se usa después de validar el Bearer | Spring lee `ADMIN` del JWT y construye la autoridad `ROLE_ADMIN` para **esta petición**. |
| 5. Antes de entrar al controller | `.hasRole("ADMIN")` en la regla de escritura | Por convención, `hasRole` antepone `ROLE_` al nombre solicitado y busca una coincidencia en las autoridades de la petición. Aquí equivale a `hasAuthority("ROLE_ADMIN")`. Con `ROLE_CUSTOMER` la comparación falla y la API responde 403. |

El prefijo aparece en dos operaciones diferentes. El **conversor** prepara el valor que **tiene** el usuario. La **regla** prepara el valor que **exige** el endpoint. Spring compara ambos textos. Por eso se escribe `hasRole("ADMIN")`, con el nombre corto. Estas son las líneas que configuran la lectura del JWT:

```java
roles.setAuthoritiesClaimName("roles");
roles.setAuthorityPrefix("ROLE_");
JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
converter.setJwtGrantedAuthoritiesConverter(roles);
```

En `securityFilterChain`, localiza estas dos reglas y predice el resultado para cada cuenta antes de enviar la petición:

```java
.requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
.requestMatchers(HttpMethod.POST, "/api/products", "/api/categories").hasRole("ADMIN")
```

Para que el alumno pruebe el mismo POST a mano, primero crea una categoría con ADMIN y sustituye `7` por su ID. Selecciona **Body → raw → JSON** y conserva este cuerpo para los tres intentos:

```json
{"name":"Teclado de práctica","price":25,"available":false,"categoryId":7}
```

### 3. Postman e IntelliJ: un producto, tres resultados

Importa la [colección de sesión 09](commerce-s09.postman_collection.json) en Postman de escritorio o utiliza Desktop Agent para acceder a localhost. Configura `adminUsername`, `customerUsername` y sus dos contraseñas en los valores locales de la colección. Ejecuta las carpetas en orden. Los dos logins guardan por separado `customerToken` y `adminToken`. Los GET «Mi identidad» comprueban ambos roles.

En la carpeta 03 crea la categoría propia como administrador. La colección guarda `categoryId`. Envía las tres peticiones «Crear producto» con idéntico cuerpo. Cambia solo la autorización:

| Qué envías | Breakpoint que debes alcanzar | Qué comprobar tras Resume |
| --- | --- | --- |
| No Auth | `SecurityProblemHandlers.commence` | 401 y encabezado WWW-Authenticate. No se ejecuta la escritura. |
| Bearer de CUSTOMER | `SecurityProblemHandlers.handle` | 403 y ProblemDetail de acceso denegado. El cliente puede seguir consultando /me. |
| Bearer de ADMIN | `ProductController.create` en la llamada a `productService.create(request)` | 201, DTO con ID y encabezado Location. La colección guarda `productId`. |

Los dos primeros breakpoints están en los [manejadores de los filtros](src/main/java/edu/jhcp/springboot/commerce/security/SecurityProblemHandlers.java). El tercero está en el [controller de productos](src/main/java/edu/jhcp/springboot/commerce/controller/ProductController.java). Los errores de negocio posteriores llegan al advice MVC. Termina las carpetas de errores y limpieza para desactivar y eliminar el producto y borrar su categoría.

### 4. CORS desde la tienda

Un **origen** es la combinación de esquema, host y puerto. La página se descarga de `http://127.0.0.1:5500` y [app.js](../frontend/js/app.js) antepone `http://localhost:8080` a las rutas de la API. El navegador pide autorización CORS al backend para compartir respuestas entre esos orígenes. Usa exactamente el host y puerto configurados: `localhost:5500` y `127.0.0.1:5500` son orígenes distintos.

#### ¿Dónde se configura CORS en Spring?

| Elemento | Qué es en Java | Dónde se utiliza |
| --- | --- | --- |
| `@CrossOrigin` | Anotación de Spring Web | Sobre una clase controller o sobre uno de sus métodos. Por ejemplo, `@CrossOrigin(origins = "http://127.0.0.1:5500")` sobre un método declara el origen permitido para esa operación. |
| `WebMvcConfigurer` | Interfaz de Spring MVC | Una clase de configuración implementa la interfaz y sobrescribe el método `addCorsMappings(CorsRegistry registry)` para declarar reglas compartidas por varias rutas. Spring MVC puede combinar estas reglas con las anotaciones de los controllers. |
| `CorsConfigurationSource` | Interfaz de Spring Web | Proporciona la política CORS correspondiente a una petición. **Commerce API utiliza esta opción** con la clase `UrlBasedCorsConfigurationSource`, que selecciona la política según la ruta. |

**Sigue los dos métodos de la demo.** Abre [SecurityConfig.java](src/main/java/edu/jhcp/springboot/commerce/config/SecurityConfig.java).

1. En `corsSource(...)`, anotado con `@Bean`, se crea un objeto `CorsConfiguration`. `setAllowedOrigins` indica el origen de Live Server, `setAllowedMethods` enumera los métodos admitidos y `setAllowedHeaders` permite enviar `Authorization` y `Content-Type`. Con `setExposedHeaders`, el frontend también puede leer `Location` en la respuesta. Finalmente, `source.registerCorsConfiguration("/api/**", policy)` asocia esa política a las rutas de la API.
2. En `securityFilterChain(...)`, Spring inyecta esa fuente de configuración. La llamada `.cors(cors -> cors.configurationSource(corsSource))` la conecta con los filtros de Spring Security. La expresión con `->` es una lambda de Java que indica qué fuente debe consultar el filtro.

#### ¿Por qué se atiende el preflight antes de validar el JWT?

Imagina que pulsas **Guardar producto** desde Live Server. Cuando el navegador necesita comprobar el permiso CORS, envía primero `OPTIONS /api/products`. Anuncia el método previsto (`POST`) y los **nombres** de las cabeceras que quiere enviar (`authorization` y `content-type`). El valor secreto del Bearer viaja después, en la petición real. Exigir un JWT al propio `OPTIONS` impediría completar esa consulta previa.

Si el preflight se rechaza, el navegador se detiene ahí. Si se acepta, envía el `POST` con el JWT. Ahora Spring Security valida el token y aplica `hasRole("ADMIN")`: con un JWT de CUSTOMER devuelve **403** y con un JWT de ADMIN y un producto válido se llega al controller y se obtiene **201**. Esta es la prioridad que importa en la demo: primero comprobar el permiso del origen para enviar la petición y después comprobar la identidad y el rol en la petición real.

#### Compruébalo en Network

1. **Catálogo público.** Recarga la tienda. Un GET sencillo puede llegar directamente al servidor. Inspecciona Request Headers → Origin y Response Headers → Access-Control-Allow-Origin.
2. **Origen permitido.** Entra al panel y envía el login. Un POST con Content-Type application/json o un GET /me con Authorization puede generar antes un **OPTIONS**. En esa fila observa `Origin`, `Access-Control-Request-Method` y `Access-Control-Request-Headers`. El backend responde con el origen permitido. Después aparece el POST o GET real y se aplican sus reglas de autenticación. Un preflight válido puede estar en caché: abre una ventana privada nueva para verlo desde el inicio.
3. **Origen rechazado.** Cambia el puerto de Live Server a **5501**, reinícialo y abre `http://127.0.0.1:5501/admin.html`. Intenta el login. En Network inspecciona el OPTIONS rechazado y en Console el aviso de CORS. El navegador no envía el POST real después de ese rechazo. Restaura 5500 al terminar.
4. **Compara con un 403 por rol.** Desde un origen permitido, una escritura con JWT CUSTOMER sí recibe el JSON ProblemDetail del backend. Con el origen rechazado el navegador restringe el acceso a la respuesta. Postman permite probar los roles; la aplicación de la política del navegador se observa en Network.

#### ¿Qué pasa con los métodos GET?

Desde Live Server, compara **dos GET al mismo backend**. Al cargar la tienda, `GET /api/products` lleva una consulta sencilla y el navegador puede enviarlo directamente. Después del login, `GET /api/auth/me` incluye `Authorization: Bearer …`. Esa cabecera hace que el navegador necesite permiso previo para enviarla entre orígenes. En **Network**, la petición `OPTIONS` anuncia el nombre `authorization` en `Access-Control-Request-Headers`. El JWT viaja en el GET posterior.

#### Resumen de cuándo se necesita preflight

La tabla se aplica a las llamadas `fetch` **entre orígenes** como las de esta demo. Cuando se necesita permiso previo, el navegador envía `OPTIONS` o reutiliza un permiso de preflight vigente en su caché.

| Condición de la petición | ¿Necesita preflight? | Ejemplo |
| --- | --- | --- |
| GET, HEAD o POST que cumple las condiciones de petición simple | No | GET del catálogo sin Bearer, o POST de formulario con `application/x-www-form-urlencoded` y cabeceras permitidas. |
| Método fuera de la lista simple | Sí | PUT o DELETE del catálogo. PATCH también lo requiere y queda fuera de los métodos autorizados por esta demo. |
| JavaScript añade una cabecera fuera de la lista permitida para peticiones simples | Sí, incluso en GET | `Authorization`, `X-API-Key` o `X-Custom-Header`. La política de la demo permite Authorization. |
| JavaScript envía un Content-Type fuera de los admitidos para peticiones simples | Sí, incluso en GET o POST | POST del login con `application/json`, o una petición con `application/xml`. Importa el encabezado **enviado**: recibir JSON como respuesta al GET del catálogo no provoca preflight. |

Los tipos de contenido admitidos para una petición simple son `text/plain`, `application/x-www-form-urlencoded` y `multipart/form-data`, siempre que también se cumplan las condiciones de método y cabeceras. *Simple* es una clasificación de CORS distinta de *seguro* en HTTP: un POST simple puede modificar datos. `CONNECT` y `TRACE` son métodos prohibidos para `fetch`; el navegador impide enviarlos. [Guía CORS de MDN](https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/CORS) · [Métodos en el estándar Fetch](https://fetch.spec.whatwg.org/#methods)

### 5. Seguir el frontend y depurar

#### Del login a la reapertura del navegador

1. **Iniciar sesión.** El formulario envía usuario y contraseña al backend. Cuando recibe el JWT, [auth.js](../frontend/js/auth.js) ejecuta `localStorage.setItem(TOKEN_KEY, result.accessToken)`. La clave se llama `commerce.s09.accessToken`. Guarda únicamente el token.
2. **Cerrar y volver a abrir.** Al volver a `http://127.0.0.1:5500/admin.html` con el mismo perfil del navegador, el frontend lee `localStorage.getItem(TOKEN_KEY)`. Los paneles empiezan ocultos. Si hay un token, `showVerifiedPanel()` consulta **GET /api/auth/me**. [app.js](../frontend/js/app.js) añade el encabezado `Authorization: Bearer …`.
3. **Verificar.** El backend valida la firma, el emisor y la vigencia del JWT. Si lo acepta, el controller devuelve el usuario y los roles de esa petición. El frontend muestra el panel correspondiente a CUSTOMER o ADMIN. Spring Security sigue siendo **STATELESS**: autentica cada petición protegida usando su Bearer. Almacenar el token en el navegador no prolonga su fecha de expiración.
4. **Terminar la sesión.** Al pulsar **Cerrar sesión** o recibir un **401** por un token vencido o inválido, el frontend usa `localStorage.removeItem(TOKEN_KEY)` y muestra el login. Un **403** conserva el token porque la cuenta sigue autenticada. Si la API está desconectada durante la reapertura, el panel permanece oculto: vuelve a cargar cuando el backend esté disponible.

**Compruébalo en DevTools.** Inicia sesión desde Live Server. En **Application → Local Storage → http://127.0.0.1:5500** localiza la clave. Trátala como una credencial y evita compartir su valor. En **Network**, filtra por `/api/auth/me` y pulsa **F5**. Observa el GET con Bearer, el 200 y los roles de la respuesta. Cierra el navegador y vuelve a abrir el mismo panel: si el token sigue vigente verás el mismo recorrido sin repetir el POST de login. Pulsa **Cerrar sesión**, comprueba que la clave desaparece y recarga. Ahora debe aparecer el formulario. El almacenamiento pertenece al origen: usa siempre el mismo esquema, host y puerto.

| Síntoma | Qué comprobar |
| --- | --- |
| El login responde 401 | Usuario y contraseña de la cuenta de la aplicación. |
| /me responde 401 con token | Token vigente de la sesión 09 y prefijo Bearer una sola vez. |
| Un administrador recibe 403 | Revisa /me y la conversión del claim roles. Comprueba qué token está enviando el cliente. |
| La tienda abre pero no carga datos | Mira el puerto del acceso a /api y el Origin exacto en Network. Comprueba que Spring Boot esté en ejecución. |
| Todo funciona en Postman y falla en el navegador | Mira la fila OPTIONS, el origen autorizado y los encabezados solicitados. |

### 6. Verificación reproducible

Desde esta carpeta ejecuta `mvn test` para probar login, tokens, permisos y preflight con los filtros reales. Ejecuta `mvn -Pmysql-it verify` con MySQL y las variables de conexión para probar HTTP, OpenAPI y CRUD con limpieza de IDs propios. La práctica completa dura 60 minutos siguiendo la [distribución de la sesión](../README.md). Avanza después con los [tres laboratorios](../labs/README.md).

### Comprobaciones realizadas

La ejecución local de `mvn -o -B -ntp -Pmysql-it verify` pasó 26 pruebas aisladas y cuatro de integración HTTP/MySQL. En Edge se comprobó el catálogo y el panel con Live Server en `127.0.0.1:5500`, ambas cuentas, la misma creación de producto con respuestas 401, 403 y 201 y el rechazo de una consulta protegida desde el segundo origen en 5501. La comprobación eliminó el producto y la categoría que creó.
