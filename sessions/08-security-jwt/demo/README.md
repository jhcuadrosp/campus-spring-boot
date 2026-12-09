# Demo 08 — Login JWT y administración de Commerce API

Java 21 · Spring Boot **4.1.2** · Spring Security **7.1.2** (BOM de Boot) · Maven Bundled (Maven 3) · MySQL **commerce_s03** · springdoc **3.2.1**.

## Problema, análisis y diseño

Los visitantes consultan la tienda. Para modificar productos o categorías deben iniciar sesión. Aprenderás cómo se reciben las credenciales, se comprueban, se genera un token firmado y se valida en cada petición protegida.

**Autenticación** comprueba quién eres. **Autorización** determina qué puedes hacer. En esta sesión la regla es sencilla: cualquier usuario autenticado administra. Todavía no hay permisos distintos por rol; esa es la sesión 09.

La demo independiente parte de la sesión 07. Reutiliza sus entidades, DTO, validación, filtros y ProblemDetail, y completa el CRUD de categorías. No depende del build de otra sesión. La clave de firma y la cuenta local se configuran antes de ejecutar; no hay usuarios en MySQL ni H2.

## Preparación en IntelliJ y MySQL

1. Abre este [pom.xml](pom.xml) como proyecto Maven. Selecciona JDK 21 y **Bundled (Maven 3)**, sin Maven Wrapper.
2. Conserva MySQL en `localhost:3306/commerce_s03`. No necesitas nuevos scripts ni tablas. Para una instalación desde cero, usa [schema.sql de sesión 03](../../03-introduccion-jpa/database/schema.sql) y [data.sql](../../03-introduccion-jpa/database/data.sql), en ese orden. No reinicialices una base ya preparada.
3. Configura las variables siguientes en Run → Edit Configurations → Environment variables. Los cambios de productos y categorías serán visibles en las otras demos conectadas a esa misma base.
4. Detén otras demos que ocupen 8080 y ejecuta DemoApplication.

| Variable | Uso |
| --- | --- |
| SPRING_DATASOURCE_URL | Opcional; por defecto jdbc:mysql://localhost:3306/commerce_s03 |
| SPRING_DATASOURCE_USERNAME | Tu cuenta local MySQL |
| SPRING_DATASOURCE_PASSWORD | Su contraseña, configurada localmente |
| COMMERCE_AUTH_USERNAME | Usuario del panel; por defecto admin |
| COMMERCE_AUTH_PASSWORD | Contraseña de práctica del panel, distinta de la cuenta MySQL |
| COMMERCE_JWT_SECRET | Texto de al menos 32 bytes UTF-8 (32 caracteres ASCII); no la contraseña del usuario |
| COMMERCE_JWT_TTL_SECONDS | Opcional: 900 segundos; rango permitido 1–3600 |

La contraseña se convierte a un hash BCrypt al iniciar. El nombre y la contraseña iniciales no se guardan como filas de MySQL. No publiques las variables ni exportes tokens reales en la colección.

### Ejecución desde PowerShell

Ejecuta desde esta carpeta demo, con Java 21 y Maven 3 disponibles. Sustituye los marcadores por tus valores locales:

```powershell
$env:SPRING_DATASOURCE_USERNAME = 'tu_usuario_mysql'
$env:SPRING_DATASOURCE_PASSWORD = 'tu_clave_mysql'
$env:COMMERCE_AUTH_USERNAME = 'admin'
$env:COMMERCE_AUTH_PASSWORD = 'elige_una_clave_local'
$env:COMMERCE_JWT_SECRET = 'secret-key-commerce-jhcp-spring-boot'
mvn spring-boot:run
```

En Bash:

```bash
export SPRING_DATASOURCE_USERNAME='tu_usuario_mysql'
export SPRING_DATASOURCE_PASSWORD='tu_clave_mysql'
export COMMERCE_AUTH_USERNAME='admin'
export COMMERCE_AUTH_PASSWORD='elige_una_clave_local'
export COMMERCE_JWT_SECRET='secret-key-commerce-jhcp-spring-boot'
mvn spring-boot:run
```

Los procesos ejecutados desde esa terminal heredan sus variables; IntelliJ abierto por separado necesita sus propias variables de ejecución. `.env` no se carga automáticamente. Si regeneras la clave, los tokens firmados con la anterior dejan de verificarse. Para mantenerlos hasta su expiración conserva la misma clave local. Falta de variables o una clave demasiado corta impiden el arranque con un mensaje de configuración.

Abre [tienda pública](http://localhost:8080/), [login y panel](http://localhost:8080/admin.html) y [Swagger UI](http://localhost:8080/swagger-ui.html). Detén la aplicación con Stop en IntelliJ o Ctrl+C en la terminal.

## Ruta de aprendizaje: archivos y resultados

| Paso | Archivo | Qué aprenderás |
| --- | --- | --- |
| 1 | [pom.xml](pom.xml) | Dependencias de seguridad y validación de JWT |
| 2 | [SecurityConfig](src/main/java/edu/jhcp/springboot/commerce/config/SecurityConfig.java) | Beans, cuenta, hash, clave, decoder y cadena de filtros |
| 3 | [LoginRequest](src/main/java/edu/jhcp/springboot/commerce/dto/LoginRequest.java) y [AuthController](src/main/java/edu/jhcp/springboot/commerce/controller/AuthController.java) | Recibir credenciales y validar la entrada |
| 4 | [AuthService](src/main/java/edu/jhcp/springboot/commerce/service/AuthService.java) | Autenticar usuario y contraseña |
| 5 | [JwtService](src/main/java/edu/jhcp/springboot/commerce/service/JwtService.java) y [TokenResponse](src/main/java/edu/jhcp/springboot/commerce/dto/TokenResponse.java) | Construir claims, firmar y responder |
| 6 | [SecurityProblemHandlers](src/main/java/edu/jhcp/springboot/commerce/security/SecurityProblemHandlers.java) | Errores anteriores al controller |
| 7 | [GlobalExceptionHandler](src/main/java/edu/jhcp/springboot/commerce/exception/GlobalExceptionHandler.java) | Errores del login dentro de MVC y errores de negocio |
| 8 | [CategoryController](src/main/java/edu/jhcp/springboot/commerce/controller/CategoryController.java) y [CategoryService](src/main/java/edu/jhcp/springboot/commerce/service/CategoryService.java) | CRUD de categorías y conflicto con productos asociados |
| 9 | [OpenApiConfig](src/main/java/edu/jhcp/springboot/commerce/config/OpenApiConfig.java) | Declarar Bearer para Swagger UI |
| 10 | [auth.js](src/main/resources/static/js/auth.js), [app.js](src/main/resources/static/js/app.js) y [admin.html](src/main/resources/static/admin.html) | Login, memoria de la pestaña y envío del token |

## Paso 1. Dependencias del pom

Estas son las dependencias añadidas, sin versiones individuales porque las administra Boot 4.1.2:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-oauth2-resource-server</artifactId>
</dependency>
```

La primera incorpora Spring Security; la segunda incorpora el soporte para recibir y validar tokens Bearer JWT, incluido JOSE/Nimbus. El starter de Resource Server también incorpora seguridad transitivamente; declaramos el primero explícitamente para reconocerlo en clase. No añadimos JJWT ni otra biblioteca de firma y no fijamos versiones que compitan con el BOM.

**Resource Server** significa que nuestra API protege recursos mediante tokens. Usar ese soporte no implica implementar aquí todos los flujos de OAuth2. El endpoint de login propio es un emisor didáctico, no un servidor completo de autorización OAuth2.

## Paso 2. Registrar los componentes de seguridad

`@Configuration` pertenece a Spring y marca la clase de configuración. `@Bean` registra el objeto devuelto por un método para que Spring lo gestione e inyecte. Los parámetros de esos métodos reciben beans compatibles. `@Value` obtiene un valor de configuración, como el emisor o la duración.

| Bean | Responsabilidad |
| --- | --- |
| PasswordEncoder | BCryptPasswordEncoder genera hashes y compara contraseñas con matches |
| UserDetailsService | InMemoryUserDetailsManager encuentra nuestra cuenta de práctica en memoria Java; no es una base H2 |
| AuthenticationManager | ProviderManager delega en DaoAuthenticationProvider la comprobación de credenciales |
| SecretKey | Material criptográfico para HS256, obtenido de la variable local |
| JwtEncoder | NimbusJwtEncoder genera el JWT firmado |
| JwtDecoder | NimbusJwtDecoder valida la firma y los claims configurados |
| SecurityFilterChain | Define las rutas permitidas y autenticadas y el tratamiento de errores |

**Hash:** transformación para comprobar contraseñas sin guardar la contraseña original en el directorio de usuarios. BCrypt añade salt; dos hashes de la misma contraseña pueden ser diferentes. No compares los hashes generados como cadenas: usa PasswordEncoder.matches. El hash de contraseña y la clave de firma JWT tienen propósitos distintos.

Spring Boot activa la infraestructura web de seguridad mediante auto-configuración al encontrar las dependencias. Nuestra demo declara SecurityFilterChain y no necesita repetir `@EnableWebSecurity`. Esa anotación pertenece a Spring Security y activa explícitamente esa infraestructura cuando la configuración no la proporciona, como en un contexto de pruebas sin Boot. Ninguna anotación aislada crea todo el login.

## Paso 3. Recibir los parámetros del login

El endpoint público es **POST /api/auth/login**. Recibe JSON en el cuerpo, no parámetros de URL:

```json
{
  "username": "admin",
  "password": "la_clave_local_que_configuraste"
}
```

`@RestController` registra un controller con respuestas en el cuerpo. `@RequestMapping` fija `/api/auth`; `@PostMapping` añade `/login`. `@RequestBody` convierte el JSON a LoginRequest y `@Valid` aplica sus restricciones. `@NotBlank` impide textos vacíos y `@Size` limita la longitud. El límite de contraseña de esta práctica evita entradas largas; usa una contraseña local ASCII dentro de ese límite, teniendo presente que BCrypt limita la entrada por bytes.

LoginRequest es un **record de Java**: declara datos inmutables con constructor y accesores generados, llamados `username()` y `password()`. No es una entidad JPA. TokenResponse y UserResponse también usan record para DTO pequeños. No imprimas LoginRequest: el toString generado contiene sus valores.

Un JSON inválido o campos vacíos se rechazan antes de ejecutar la autenticación. El advice de sesión 07 devuelve 400 y, si corresponde, mensajes por campo.

## Paso 4. Comprobar credenciales antes de emitir

AuthService crea una solicitud `UsernamePasswordAuthenticationToken.unauthenticated(...)`. Esta clase representa una solicitud de autenticación con usuario y contraseña; pese a llamarse Token, **no es el JWT** que se enviará al navegador.

AuthenticationManager.authenticate consulta UserDetailsService y comprueba la contraseña con PasswordEncoder. Si todo coincide, devuelve un Authentication autenticado. Si falla, lanza AuthenticationException y no se ejecuta la emisión.

El servicio pasa a JwtService la identidad comprobada. No firma un username arbitrario enviado por el cliente. Usuario desconocido y contraseña incorrecta reciben el mismo 401: «Usuario o contraseña incorrectos».

**Comprobación:** coloca un breakpoint después de authenticate. Una contraseña incorrecta debe impedir que se llegue a JwtService.issue.

## Paso 5. Generar el JWT desde Java

JWT significa JSON Web Token. En esta demo usamos un JWT firmado con HS256 y representación compacta de tres partes:

```text
base64url(encabezado).base64url(payload).firma
```

| Parte | Contenido |
| --- | --- |
| Header | alg=HS256 y typ=JWT |
| Payload | sub, iss, iat y exp |
| Firma | HMAC-SHA256 calculado con la clave secreta sobre las dos primeras partes codificadas |

Base64URL es codificación, **no cifrado**. Cualquiera que tenga el token puede leer su payload; la firma detecta alteraciones, no oculta los datos. No se agregan contraseñas, claves ni información privada.

Fragmento implementado en JwtService:

```java
Instant now = Instant.now();
JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer(issuer)
        .subject(authenticated.getName())
        .issuedAt(now)
        .expiresAt(now.plusSeconds(ttlSeconds))
        .build();
JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
String token = encoder.encode(JwtEncoderParameters.from(header, claims))
        .getTokenValue();
```

- **Instant** pertenece a Java y representa un instante. `now` se toma una sola vez para calcular emisión y expiración.
- **JwtClaimsSet** pertenece a Spring Security y construye las afirmaciones o claims.
- **sub** identifica al usuario verificado; **iss** identifica a nuestro emisor, `commerce-api-s08`.
- **iat** es la fecha de emisión y **exp** la expiración, representadas en JWT como segundos desde el inicio de la época Unix. `expiresIn` de la respuesta es una duración en segundos.
- **JwsHeader** y **MacAlgorithm.HS256** indican explícitamente el algoritmo. No permitimos que el cliente elija uno diferente en el decoder.
- **JwtEncoderParameters.from** reúne encabezado y claims. `encode` delega la firma a NimbusJwtEncoder; `getTokenValue` devuelve la cadena compacta.
- En SecurityConfig, `ImmutableSecret` de Nimbus proporciona la clave a ese encoder. SecretKey y SecretKeySpec son tipos criptográficos de Java; no calculamos el HMAC manualmente.

El backend responde con `accessToken`, `tokenType: "Bearer"` y `expiresIn: 900`. El header `Cache-Control: no-store` solicita no almacenar la respuesta de login en cachés.

HS256 usa la misma clave para firmar y verificar. Nuestra configuración recibe **texto directo**, sin exigir Base64. En SecurityConfig, `secret.getBytes(StandardCharsets.UTF_8)` convierte ese texto a bytes y SecretKeySpec los entrega al algoritmo HmacSHA256. La clave debe tener al menos 32 bytes UTF-8 y no estar en blanco. Con caracteres ASCII, cada carácter ocupa un byte; letras acentuadas pueden ocupar más de uno.

Para esta práctica funciona `secret-key-commerce-jhcp-spring-boot`: tiene 36 caracteres ASCII. Puedes escribirla directamente en `commerce.jwt.secret` o conservar `commerce.jwt.secret=${COMMERCE_JWT_SECRET}` y definir la variable local. El ejemplo público es exclusivamente didáctico: superar la longitud mínima no hace impredecible una frase. En producción se necesita una clave aleatoria y privada.

La biblioteca codifica automáticamente el encabezado y el payload del JWT en Base64URL; esa codificación es independiente de cómo escribimos la clave. No debes convertir tu clave a Base64. Quien la conozca puede firmar tokens: el frontend nunca la recibe. Si venías usando la configuración anterior con Base64, vuelve a iniciar sesión después de este cambio: la representación textual ahora se usa literalmente y cambia los bytes de firma.

### Inspección con jwt.io

1. Abre [jwt.io](https://www.jwt.io/) y usa primero su ejemplo ficticio.
2. Reconoce header, payload y firma. Relaciona `alg`, `sub` e `iat` con JwtService.
3. Observa que puedes leer el payload sin conocer el secreto. Esto es decodificar, no autenticar.
4. Con el ejemplo y su clave exclusivamente didáctica, observa la verificación de firma. Al alterar el payload conservando la firma, deja de verificarse.
5. Compara con un token **desechable de práctica local** emitido por nuestra demo; no pegues claves reales ni tokens de producción en herramientas externas. No necesitas introducir nuestra clave para visualizar sus claims. La validación de nuestra firma se comprueba contra `/api/auth/me` y en las pruebas locales.
6. El ejemplo de la web puede contener `admin: true`: ese campo no concede permisos automáticamente y nuestra demo no lo emite. Los roles llegan en sesión 09.

**Signature Verified** solo habla de la firma comprobada con la clave suministrada; la API aún debe verificar vigencia, emisor y sus reglas. Un token con otra clave que jwt.io pueda verificar no será aceptado por Commerce API.

## Paso 6. Enviar el token y proteger rutas

El cliente envía el token como encabezado en cada operación protegida:

```http
Authorization: Bearer <accessToken>
```

No se envía la contraseña otra vez. No pongas el token en la URL. En un despliegue real se utiliza HTTPS; aquí trabajamos en localhost.

| Ruta o método | Regla |
| --- | --- |
| GET /, /index.html, /admin.html, /css/**, /js/** y /images/** | Público |
| GET /swagger-ui.html, /swagger-ui/** y /v3/api-docs/** | Público para práctica |
| POST /api/auth/login | Público; el cuerpo debe pasar validación y autenticación |
| GET /api/products y /api/products/** | Público, incluidos filtros |
| GET /api/categories y /api/categories/** | Público |
| GET /api/auth/me | Autenticado |
| POST, PUT y DELETE de productos y categorías | Autenticado |
| Otras peticiones /api/** | Requieren autenticación; no crean endpoints automáticamente |
| Resto de peticiones | Denegado por defecto |

`permitAll()` permite pasar sin autenticación; `authenticated()` exige una identidad válida. Los matchers se evalúan en orden. Un Bearer inválido enviado incluso a una ruta pública puede ser rechazado por el filtro: para las consultas públicas el frontend no envía token.

`SecurityFilterChain` configura los filtros; Spring usa su filtro Bearer para extraer el token. **No escribimos un filtro JWT propio.** JwtDecoder comprueba firma HS256, fecha de expiración, `nbf` cuando existe y emisor; además exigimos que exista `exp`. Usamos margen de reloj cero para que la expiración sea observable en clase. En sistemas distribuidos se debe estudiar la sincronización y tolerancia de reloj.

Solo después de validar la autenticación la petición llega al controller. En `/api/auth/me`, el parámetro Authentication lo proporciona Spring; `getName()` usa la identidad autenticada. No buscamos el usuario MySQL de conexión.

### Configuraciones que debes comprender

- **STATELESS:** Spring Security no usa una sesión HTTP para recordar el login. Cada petición protegida presenta su token.
- **formLogin y httpBasic desactivados:** usamos nuestro JSON de login y Bearer, sin formulario automático ni autenticación Basic del navegador.
- **requestCache desactivado:** no guardamos peticiones para redirigir tras un login de formulario.
- **logout desactivado en filtros:** el frontend elimina el token local. No hay endpoint de revocación.
- **CSRF desactivado en este diseño:** la API no autentica con cookies enviadas automáticamente, sino con un encabezado Bearer explícito. No es una receta universal; si se introducen cookies de autenticación hay que revisar esta decisión.
- **DispatcherType.ERROR permitido:** permite el despacho interno del contenedor a su tratamiento de error; no publica libremente todas las rutas.
- **CORS:** no se configura porque página y API tienen el mismo origen. Se estudiará en sesión 09.

## Paso 7. Mantener errores consistentes

| Origen | Quién responde | Ejemplo |
| --- | --- | --- |
| Filtros de seguridad | SecurityProblemHandlers, AuthenticationEntryPoint | Token ausente, expirado, alterado o de otro emisor: 401 |
| Acceso denegado por la cadena | SecurityProblemHandlers, AccessDeniedHandler | 403; sin diferenciación por roles todavía |
| Login dentro de MVC | GlobalExceptionHandler.handleAuthentication | Usuario o contraseña incorrectos: 401 |
| DTO inválido | handleMethodArgumentNotValid heredado y personalizado | 400 con errors |
| Servicio | Handlers de ResourceNotFoundException y BusinessConflictException | 404 o 409 |
| Restricción de integridad de MySQL | Handler de DataIntegrityViolationException | 409 seguro, sin publicar SQL |

**AuthenticationEntryPoint** responde cuando se necesita autenticación válida; **AccessDeniedHandler** responde a una denegación de acceso. Ambas interfaces pertenecen a Spring Security; `@Override` pertenece a Java. SecurityProblemHandlers las implementa y escribe ProblemDetail en la respuesta servlet con JsonMapper. Devuelve `WWW-Authenticate: Bearer` en 401.

Las excepciones que ocurren dentro de los filtros no pasan automáticamente por `@RestControllerAdvice`. La excepción de credenciales incorrectas ocurre en nuestro controller/servicio de login, por eso añadimos un handler específico al advice antes de que su tratamiento genérico la convierta en 500.

Se conserva `type: about:blank`, un título, status coherente, detail seguro e instance con URN UUID. 401 significa falta de autenticación válida; 403 significa acceso denegado. Estar autenticado no evita errores de validación o negocio. Un 409 no pide volver a iniciar sesión.

Los logs conservan detalles de fallos inesperados con referencia instance. No se registran contraseñas ni tokens completos. Las propiedades `spring.web.error.include-*` solo afectan al respaldo de Boot; no construyen nuestro contrato. Explicación de URI y campos: [ProblemDetail en sesión 07](../../07-excepciones/demo/README.md#qué-es-problemdetail).

## Paso 8. Administrar productos y categorías

La tienda pública solo permite consultar y filtrar. El panel en `/admin.html` contiene login y administración. El HTML es público: descargarlo no da permisos. El backend exige el JWT aunque alguien quite `hidden` o invoque fetch desde Console.

CategoryRequest valida nombre obligatorio y longitud máxima 80. CategoryResponse expone id y name. CategoryService incorpora transacciones de escritura para POST/PUT/DELETE. `existsByCategory_Id` consulta si hay productos antes de eliminar; si los hay lanza BusinessConflictException. La FK de MySQL sigue protegiendo ante concurrencia. No hay borrado en cascada.

| Acción | Petición | Resultado |
| --- | --- | --- |
| Crear categoría | POST /api/categories con `{"name":"Accesorios propios"}` | 201 y Location |
| Cambiar nombre | PUT /api/categories/{id} con el nombre completo | 200 |
| Borrar categoría vacía | DELETE /api/categories/{id} | 204 sin cuerpo |
| Borrar categoría con productos | DELETE /api/categories/{id} | 409; reasignar productos antes |
| Borrar producto disponible | DELETE /api/products/{id} | 409; actualizar available=false antes |

El panel mantiene el CRUD de productos y filtros de la tienda. Al editar una categoría se actualizan listas y nombres mostrados. Los formularios y diálogos presentan errores mediante textContent, no HTML recibido. Si una operación falla, no se anuncia como exitosa.

## Paso 9. Seguir el frontend y la sesión

`auth.js` escucha submit, envía LoginRequest con fetch y guarda `accessToken` solo en `window.commerceAuth.token`, en memoria de la pestaña. Consulta `/api/auth/me` para comprobar la identidad, oculta el login y muestra el panel. CSS permanece en styles.css.

La función `api` de app.js agrega Authorization a las escrituras y `/api/auth/me`. Revisa response.ok porque fetch no rechaza automáticamente por 400/401/409. Lee detail y errors del JSON, o utiliza un mensaje de respaldo si no puede leer JSON.

Cuando recibe 401 en una operación protegida, limpia el token, cierra diálogos y vuelve al login con un aviso. Un fallo de conexión es distinto: el servidor no respondió. Un token en memoria reduce persistencia accidental, pero no protege frente a JavaScript malicioso ejecutado en la página.

**Cerrar sesión** elimina el token de esta pestaña. Recargar también lo pierde. Un token previamente copiado a Postman seguirá siendo válido hasta expirar o cambiar la clave; no implementamos revocación ni refresh tokens. No confundir la experiencia de logout con revocación del lado del servidor.

## Paso 10. Swagger UI y colección Postman

`@SecurityScheme` (Swagger Core) declara `bearerAuth`, de tipo HTTP y esquema bearer. `@SecurityRequirement(name="bearerAuth")` identifica operaciones protegidas en el contrato. **Estas anotaciones documentan; SecurityFilterChain impone el acceso.** `@ApiResponse`, `@Content` y `@Schema` describen estados y cuerpos, sin ejecutarlos.

En Swagger UI:

1. Ejecuta POST /api/auth/login con tu cuenta local.
2. Copia accessToken y abre **Authorize**. Pega solo el token, sin duplicar la palabra Bearer.
3. Ejecuta `/api/auth/me` y una escritura de prueba. Comprueba el encabezado enviado.
4. Cierra la autorización y repite una escritura: debe recibir 401.

`springdoc.override-with-generic-response=false` mantiene los errores documentados por operación; no desactiva el advice. Paths-to-match limita documentación a `/api/**` y swagger-ui.path conserva la entrada `/swagger-ui.html`.

Importa [commerce-s08.postman_collection.json](commerce-s08.postman_collection.json). Usa [Postman de escritorio](https://www.postman.com/downloads/) o la web con [Desktop Agent](https://www.postman.com/downloads/postman-agent/) para alcanzar localhost de tu equipo. No uses un agente cloud para acceder a tu MySQL/API local.

Configura username/password localmente y ejecuta carpetas 01 a 05. Login guarda token en una variable de colección; las peticiones públicas utilizan No Auth. Crear categoría y producto guarda sus IDs; la última carpeta elimina solo esos registros propios. Si interrumpes el recorrido, conserva los IDs para limpiar después. No exportes la colección con secretos ni registres respuestas de login en capturas compartidas.

## Procedencia de anotaciones y tipos nuevos

| Elemento | Procedencia | Uso |
| --- | --- | --- |
| @Configuration, @Bean, @Value, @Service, @Component | Spring Framework | Registro, configuración e inyección |
| @RestController, @RequestMapping, @PostMapping, @RequestBody | Spring MVC | Rutas y conversión del cuerpo |
| @ExceptionHandler, @RestControllerAdvice | Spring MVC | Traducir excepciones que llegan al flujo MVC |
| @Valid, @NotBlank, @Size | Jakarta Validation | Comprobar DTO |
| @Override, record, Instant, StandardCharsets | Java | Herencia, DTO inmutable, tiempo y codificación |
| Authentication, PasswordEncoder, SecurityFilterChain | Spring Security | Identidad, contraseñas y control HTTP |
| JwtEncoder, JwtDecoder, JwtClaimsSet, JwsHeader | Spring Security OAuth2/JOSE | Firma y validación de tokens |
| @SecurityScheme, @SecurityRequirement, @Schema | Swagger Core | Documentar seguridad y datos en OpenAPI |
| JsonMapper | Jackson 3 | Convertir ProblemDetail a JSON en la respuesta de filtros |

## Pruebas y depuración en 60 minutos

Distribución: problema 5; configuración 10; login y JWT 15; protección 10; Swagger/Postman/frontend 10; depuración 5; margen para labs 5. Si el margen se agota, los labs continúan en casa. El CRUD y el diseño visual están preparados para concentrarte en la integración de seguridad.

| Comprobación | Resultado |
| --- | --- |
| Abrir tienda sin login | Catálogo y filtros disponibles |
| POST de producto o categoría sin Authorization | 401; no se modifica la base |
| Login incorrecto | 401 con mensaje genérico |
| Login correcto y GET /api/auth/me | 200 con username |
| Alterar la firma sin volver a firmar | 401 |
| Token expirado o de otro emisor | 401 |
| Crear producto con nombre vacío, precio y categoría negativos, con token válido | 400 con tres campos en errors |
| Borrar categoría con productos o producto disponible | 409 |
| Corregir conflicto y borrar | 204 sin JSON |

Abre F12 → **Network → Fetch/XHR**. En login revisa Payload y Response solo localmente. En una escritura revisa Headers para Authorization, Payload para el DTO y Response para ProblemDetail. Initiator identifica la llamada JavaScript. No compartas capturas que revelen la contraseña o el token.

Coloca breakpoints en AuthController.login, AuthService.login, JwtService.issue y en el controller de una escritura. Con token inválido, el último breakpoint no se alcanza y SecurityProblemHandlers devuelve 401. Con token válido pero conflicto de negocio, sí se alcanza el servicio y el advice devuelve 409.

**Fallo provocado:** configura localmente COMMERCE_JWT_TTL_SECONDS=30, reinicia, inicia sesión y espera a superar exp. Una escritura devuelve 401 y el panel vuelve al login. Un nuevo login resuelve el problema. Restaurar 900 y reiniciar no cambia los tokens ya emitidos.

| Síntoma | Revisión |
| --- | --- |
| No arranca | Variables obligatorias, MySQL, clave de texto UTF-8 y longitud mínima |
| Login 400 | Campos username/password y Content-Type application/json |
| Login 401 | Cuenta del panel, no credenciales MySQL |
| Escritura 401 | Bearer único, token completo, vigencia, emisor y misma clave |
| Aparece un formulario automático de Spring | Verifica que SecurityConfig se detecte y que ejecutas la demo 08 |
| Sigue 409 después del login | Es una regla de negocio: corrige disponibilidad o productos asociados |
| Recargar obliga a iniciar sesión | Es esperado: token solo en memoria |
| Detener el servidor | Fallo de conexión, no respuesta HTTP 500 |

## Verificación reproducible

Desde demo:

```text
mvn verify
mvn -Pmysql-it verify
```

El primero ejecuta pruebas aisladas de validación, errores y cadena de seguridad con firma real, sin MySQL. El segundo añade servidor HTTP y MySQL reales; requiere las variables de conexión. Las pruebas de integración configuran su propia cuenta y clave efímeras, crean datos propios y limpian exclusivamente sus IDs. No edites esos registros durante la ejecución.

### Resultado de la verificación de esta entrega

El 9 de diciembre de 2026 se ejecutó `mvn -o -B -ntp -Pmysql-it verify` con Java 21, Maven 3.9.11 y MySQL local en commerce_s03: **28 pruebas aprobadas**, 24 aisladas y 4 de integración HTTP/MySQL. Se incluyó la lectura de la clave como texto UTF-8 y el rechazo de claves cortas o vacías. Se verificaron login, ausencia de token, token alterado/expirado/emisor incorrecto, validación, errores de negocio, CRUD de categorías y productos, documentación y recursos públicos. Los datos propios de integración se limpiaron por ID.

También se ejecutó un recorrido automatizado en Edge sin ventana: tienda pública sin botones de escritura, filtros y restablecer, login incorrecto/correcto, envío real de Bearer, creación/edición/borrado de categorías y productos, conflictos 409, regreso al login por token inválido, logout y pérdida de sesión al recargar. No hubo errores JavaScript; se comprobó el login a 390 px de ancho sin desbordamiento horizontal. Las capturas y salidas temporales están en target/, excluido de Git. La colección Postman tiene 25 peticiones y se validó como JSON; no se afirma haberla ejecutado mediante el runner de Postman.

Los escenarios manuales propuestos amplían el aprendizaje; este registro describe únicamente las comprobaciones realizadas.

## Mejora y continuidad

Los [tres labs](../labs/README.md) practican identidad, expiración y un aviso anticipado de sesión. No implementan otra vez el CRUD ni incorporan soluciones. En sesión 09 se diferenciarán permisos por roles y se estudiará CORS. Para producción quedan pendientes gestión persistente de usuarios, recuperación de cuentas, límites de intentos, rotación de claves y decisiones de revocación; no son objetivos de esta práctica introductoria.

Referencias: [Spring Security y JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html), [soporte de JWT propios](https://docs.spring.io/spring-security/reference/servlet/oauth2/index.html), [jwt.io](https://www.jwt.io/) y [propiedades de Spring Boot 4.1](https://docs.spring.io/spring-boot/4.1/appendix/application-properties/index.html). La versión efectiva del curso es la del pom y su BOM, aunque las páginas oficiales muestren versiones posteriores.
