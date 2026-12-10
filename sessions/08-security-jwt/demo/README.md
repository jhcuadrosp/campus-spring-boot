# Demo 08 — Login JWT y administración de Commerce API

Java 21 · Spring Boot **4.1.2** · Spring Security **7.1.2** (BOM de Boot) · Maven Bundled (Maven 3) · MySQL **commerce_s03** · springdoc **3.2.1**.

## Problema, análisis y diseño

Los visitantes consultan la tienda. Para modificar productos o categorías deben iniciar sesión. Aprenderás cómo se reciben las credenciales, se comprueban, se genera un token firmado y se valida en cada petición protegida.

**Autenticación** comprueba quién eres. **Autorización** determina qué puedes hacer. En esta sesión la regla es sencilla: cualquier usuario autenticado administra. Todavía no hay permisos distintos por rol; esa es la sesión 09.

La demo independiente parte de la sesión 07. Reutiliza sus entidades, DTO, validación, filtros y ProblemDetail, y completa el CRUD de categorías. No depende del build de otra sesión. La clave de firma y la cuenta local se configuran antes de ejecutar; no hay usuarios en MySQL ni H2.

## Preparación en IntelliJ y MySQL

1. Abre este [pom.xml](pom.xml) como proyecto Maven. Selecciona JDK 21 y **Bundled (Maven 3)**, sin Maven Wrapper.
2. Conserva MySQL en `localhost:3306/commerce_s03`. No necesitas nuevos scripts ni tablas. Para una instalación desde cero, usa [schema.sql de sesión 03](../../03-introduccion-jpa/database/schema.sql) y [data.sql](../../03-introduccion-jpa/database/data.sql), en ese orden. No reinicialices una base ya preparada.
3. Revisa los valores locales de application.properties siguiendo los pasos de ejecución desde IntelliJ que aparecen abajo. Si utilizas variables de entorno, la tabla siguiente explica su función. Los cambios de productos y categorías serán visibles en las otras demos conectadas a esa misma base.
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

### Ejecutar la demo desde IntelliJ

Para esta práctica utiliza IntelliJ; no necesitas ejecutar comandos en PowerShell ni Bash.

1. Abre [application.properties](src/main/resources/application.properties). Identifica las propiedades `commerce.auth.username` y `commerce.auth.password`: son las credenciales del panel, no las de MySQL. Conserva los valores locales acordados para la práctica.
2. Identifica `commerce.jwt.secret`, `commerce.jwt.issuer` y `commerce.jwt.ttl-seconds`. La clave se escribe como texto de al menos 32 bytes UTF-8; no tienes que convertirla a Base64. El emisor configurado se usa al crear y validar el token; 900 segundos equivalen a 15 minutos.
3. Si el archivo ya contiene valores directos para estas propiedades, puedes ejecutar con esa configuración local. Si contiene marcadores como `${COMMERCE_AUTH_PASSWORD}`, define la variable correspondiente en **Run → Edit Configurations → Environment variables**. La tabla anterior sirve como referencia para esta alternativa; no debes configurar el mismo dato de ambas formas para seguir la práctica.
4. Comprueba la conexión local a `commerce_s03` y detén cualquier otra demo que use el puerto 8080.
5. Abre [DemoApplication](src/main/java/edu/jhcp/springboot/commerce/DemoApplication.java) y pulsa el triángulo verde junto a `main`. Espera a que la consola confirme el arranque.
6. Abre la [tienda pública](http://localhost:8080/), el [login y panel](http://localhost:8080/admin.html) o [Swagger UI](http://localhost:8080/swagger-ui.html). Usa las credenciales del panel configuradas en el paso 1.
7. Después de cambiar las propiedades, detén y vuelve a ejecutar la aplicación. Si cambias la clave de firma, inicia sesión nuevamente: los tokens anteriores ya no se verifican con la nueva clave.

Los valores de ejemplo son para la práctica local; no publiques credenciales reales. Un archivo `.env` no se carga automáticamente. Una clave vacía o demasiado corta impide el arranque. Para detener la demo pulsa **Stop** en IntelliJ.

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

### Orden para comprender e implementar Spring Security

Sigue este recorrido sobre el código que ya está preparado. Las dependencias aportan las herramientas, las propiedades aportan los valores y la configuración conecta los componentes; el controller define los endpoints.

| Orden | Archivo y elementos | Qué debes identificar |
| --- | --- | --- |
| 1. Dependencias | [pom.xml](pom.xml) | Los starters de Security y Resource Server aportan autenticación y soporte JWT. Agregarlos no construye por sí solo nuestro login JSON. |
| 2. Valores | [application.properties](src/main/resources/application.properties) | `commerce.auth.username/password` definen la cuenta de práctica; `commerce.jwt.secret/issuer/ttl-seconds` definen clave, emisor y vigencia. Son propiedades propias de esta aplicación. |
| 3. Configuración | [SecurityConfig](src/main/java/edu/jhcp/springboot/commerce/config/SecurityConfig.java) | `@Configuration` identifica la configuración; `@Bean` registra componentes; `@Value` lee las propiedades. Revisa `passwordEncoder`, `userDetailsService`, `authenticationManager`, `jwtKey`, `jwtEncoder`, `jwtDecoder` y `securityFilterChain`, en ese orden. |
| 4. Login | [AuthController](src/main/java/edu/jhcp/springboot/commerce/controller/AuthController.java), [LoginRequest](src/main/java/edu/jhcp/springboot/commerce/dto/LoginRequest.java) y [AuthService](src/main/java/edu/jhcp/springboot/commerce/service/AuthService.java) | `@RestController`, `@RequestMapping`, `@PostMapping`, `@RequestBody` y `@Valid` reciben y validan el JSON; `@Service` registra el servicio que comprueba las credenciales. |
| 5. Emisión | [JwtService](src/main/java/edu/jhcp/springboot/commerce/service/JwtService.java) y [TokenResponse](src/main/java/edu/jhcp/springboot/commerce/dto/TokenResponse.java) | `@Service` registra el emisor; `@Value` obtiene emisor y duración. `JwtEncoder` firma y el DTO transporta el token al cliente. |
| 6. Petición protegida | `securityFilterChain`, `jwtDecoder` y `AuthController.me` | La cadena exige autenticación, el decoder valida el JWT y `@GetMapping` dirige la petición al método que devuelve la identidad. |
| 7. Errores | [SecurityProblemHandlers](src/main/java/edu/jhcp/springboot/commerce/security/SecurityProblemHandlers.java) y [GlobalExceptionHandler](src/main/java/edu/jhcp/springboot/commerce/exception/GlobalExceptionHandler.java) | `@Component` registra los manejadores de filtros; `@RestControllerAdvice` y `@ExceptionHandler` atienden excepciones del flujo MVC. |
| 8. Documentación | [OpenApiConfig](src/main/java/edu/jhcp/springboot/commerce/config/OpenApiConfig.java) y anotaciones del controller | `@SecurityScheme` y `@SecurityRequirement` describen Bearer en Swagger UI. No sustituyen las reglas de acceso de SecurityConfig. |

Los constructores reciben los beans necesarios mediante inyección de dependencias. Al existir un único constructor no hace falta escribir `@Autowired`. La tabla de procedencia al final distingue las anotaciones de Spring, Jakarta y Swagger Core.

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

## Paso 2. ¿Quién llama a SecurityConfig?

### Del pom al primer login

| Momento | Qué ocurre en esta demo |
| --- | --- |
| 1. Al importar el `pom.xml` | Maven incorpora las bibliotecas. `spring-boot-starter-security` aporta las herramientas de autenticación y `spring-boot-starter-security-oauth2-resource-server` aporta el soporte para recibir y verificar el Bearer JWT. |
| 2. Al arrancar la aplicación | Spring descubre `SecurityConfig` por `@Configuration`. Al procesar los métodos `@Bean`, crea los objetos que necesita la aplicación. Por ejemplo, `passwordEncoder()` devuelve el objeto que sabe comprobar contraseñas con BCrypt. |
| 3. Al conectar los objetos | Spring entrega el directorio de usuarios y el encoder al método `authenticationManager(...)`. Ese método construye el proveedor y devuelve el manager. Spring inyecta el manager y `JwtService` en el constructor de `AuthService`, y entrega ese servicio al constructor de `AuthController`. |
| 4. Al enviar `POST /api/auth/login` | El controller recibe el DTO validado y llama a `authService.login(request)`. El servicio utiliza el manager ya creado. Si las credenciales coinciden, pide a `JwtService` que emita el token y devuelve el resultado al controller. |

**Obsérvalo en IntelliJ.** Antes de arrancar en modo Debug, coloca un breakpoint en `return new ProviderManager(provider)` de `SecurityConfig` y otro en la llamada a `authenticationManager.authenticate(...)` de `AuthService.login`. Arranca, continúa con **Resume** y envía dos logins desde Postman. En una misma ejecución de la demo, el primer punto se alcanza una vez durante el arranque. El segundo se alcanza con cada login válido en formato, incluso si la contraseña es incorrecta. Así puedes ver cuándo Spring **crea** el objeto y cuándo el servicio **lo usa**.

Para seguir las clases de Spring Security en el depurador, toma como ejemplo un estudiante que envía su usuario y contraseña. `UsernamePasswordAuthenticationToken.unauthenticated(...)` reúne los datos de ese intento. El servicio llama a `authenticate` a través de la interfaz `AuthenticationManager`. En esta demo, detrás de la interfaz hay un `ProviderManager` que entrega el intento a `DaoAuthenticationProvider`. El proveedor busca la cuenta en `InMemoryUserDetailsManager` y pide a `BCryptPasswordEncoder` que compare la contraseña recibida con el hash guardado. Si coincide, devuelve una identidad comprobada que `JwtService` puede usar como sujeto del JWT.

Abre [SecurityConfig.java](src/main/java/edu/jhcp/springboot/commerce/config/SecurityConfig.java). Al arrancar, **Spring llama a los métodos de configuración** para crear objetos y guardarlos en su contexto. Cuando llega un login, **AuthController llama a AuthService**. El servicio ya recibió los objetos preparados al arrancar. Puedes reconocer aquí la inversión de control de la sesión 02.

| Anotación de Spring Framework | Qué ocurre en esta demo |
| --- | --- |
| `@Configuration` | Permite que el escaneo iniciado desde la aplicación descubra esta clase y procese su configuración. Lo necesario es registrar la clase en el contexto. Aquí se usa esta anotación porque el proyecto confía en el escaneo. Si la quitas sin registrar la clase de otra forma, se pierde esta configuración propia. |
| `@Bean` | Cada método anotado indica cómo fabricar un objeto que Spring podrá entregar a otros componentes. Por ejemplo, en `jwtEncoder(SecretKey key)`, Spring entrega la clave creada por `jwtKey`. Resuelve las dependencias por tipo, independientemente del orden en que leas los métodos. |
| `@Value` | Spring resuelve una propiedad y pasa su valor al parámetro. Por ejemplo, `@Value("${commerce.jwt.issuer}") String issuer` recibe el emisor de la configuración de la aplicación. |

**Primera lectura en clase.** Sigue tres preguntas en el archivo. ¿Quién comprueba la contraseña? Los primeros tres métodos. ¿Quién firma y quién verifica el JWT? Los tres siguientes. ¿Qué peticiones exigen ese JWT? El último método. Spring Boot ya activa la infraestructura web de seguridad en esta demo.

### La cuenta y la contraseña

1. **`passwordEncoder()` devuelve un `BCryptPasswordEncoder`.** Al preparar la cuenta se llama a `encode(password)`, que produce un hash con una sal aleatoria. Al iniciar sesión se usa `matches(contraseñaRecibida, hashGuardado)`. Así puede comprobarse la contraseña aunque dos llamadas a `encode` produzcan hashes diferentes.
2. **`userDetailsService(...)` prepara la cuenta del panel.** Recibe el encoder y los valores de usuario y contraseña. Rechaza valores en blanco. `User.withUsername(username)` inicia la construcción de la cuenta, `.password(...)` recibe el hash y `.authorities("CATALOG_USER")` asigna una etiqueta de permiso. `.build()` construye el usuario. `InMemoryUserDetailsManager` lo conserva en memoria y permite buscarlo por nombre. Esto permite practicar el login sin crear una tabla de usuarios. Ninguna ruta de esta sesión comprueba específicamente `CATALOG_USER`: las escrituras exigen una identidad autenticada. La etiqueta tampoco se incluye en el JWT emitido por esta demo.
3. **`authenticationManager(...)` conecta la búsqueda con la comprobación.** `new DaoAuthenticationProvider(users)` recibe el directorio donde buscar la cuenta. `setPasswordEncoder(encoder)` indica cómo comprobar la contraseña. El nombre *Dao* no obliga a usar MySQL: aquí el directorio está en memoria. `new ProviderManager(provider)` devuelve la implementación de `AuthenticationManager` que delegará cada intento de login al proveedor configurado.

### La clave, el emisor y el verificador del JWT

4. **`jwtKey(secret)` prepara una clave compartida.** Lee `commerce.jwt.secret`, obtiene sus bytes UTF-8 y rechaza texto en blanco o de menos de 32 bytes. `new SecretKeySpec(bytes, "HmacSHA256")` representa esos mismos bytes como una clave de Java asociada al algoritmo HMAC-SHA256. La firma se calcula después, cuando se emite un token.
5. **`jwtEncoder(key)` proporciona el objeto que firma.** Lee `new NimbusJwtEncoder(new ImmutableSecret<>(key))` de dentro hacia fuera. `new ImmutableSecret<>(key)` presenta la clave al componente de Nimbus que necesita una fuente de claves. `new NimbusJwtEncoder(...)` construye el encoder de Spring Security con esa fuente. Más tarde, `JwtService.issue` lo usará para firmar los datos del usuario autenticado.
6. **`jwtDecoder(key, issuer)` prepara la verificación.** `withSecretKey(key)` usa la misma clave compartida y `macAlgorithm(HS256)` fija el algoritmo aceptado. Su `build()` crea el decoder. Después, `setJwtValidator(...)` combina tres comprobaciones que se aplicarán al recibir el token: `JwtTimestampValidator(Duration.ZERO)` comprueba expiración y, si existe, el inicio de validez, sin segundos de tolerancia. `JwtIssuerValidator(issuer)` exige el emisor configurado. `JwtClaimValidator("exp", ...)` exige que exista la fecha de expiración. El decoder verifica también la firma. En el paso 5 puedes seguir la emisión del token que luego pasará por estas comprobaciones.

### Las reglas de acceso

7. **`securityFilterChain(http, errors)` construye la cadena de filtros.** Spring proporciona `HttpSecurity`, el objeto que permite describir la seguridad HTTP, y `SecurityProblemHandlers`, que escribe las respuestas de error. El método devuelve una `SecurityFilterChain` al arrancar. Spring Security ejecuta sus filtros cuando llega cada petición, antes del controller. El [detalle línea por línea](#cómo-leer-securityfilterchain-línea-por-línea) está junto a los ejemplos de peticiones del paso 6.

## Paso 3. Recibir los parámetros del login

El endpoint público es **POST /api/auth/login**. Recibe JSON en el cuerpo, no parámetros de URL:

```json
{
  "username": "admin",
  "password": "la_clave_local_que_configuraste"
}
```

`@RestController` registra un controller con respuestas en el cuerpo. `@RequestMapping` fija `/api/auth`; `@PostMapping` añade `/login`. `@RequestBody` convierte el JSON a LoginRequest y `@Valid` aplica sus restricciones. `@NotBlank` impide textos vacíos y `@Size` limita la longitud. El límite de contraseña de esta práctica evita entradas largas; usa una contraseña local ASCII dentro de ese límite, teniendo presente que BCrypt limita la entrada por bytes.

En [LoginRequest.java](src/main/java/edu/jhcp/springboot/commerce/dto/LoginRequest.java) hay dos tipos de anotaciones sobre cada argumento:

| Campo | Qué comprueba Jakarta Validation cuando el controller usa `@Valid` | Qué describe `@Schema` en OpenAPI |
| --- | --- | --- |
| `username` | `@NotBlank` rechaza un valor ausente, vacío o compuesto solo por espacios. `@Size(max = 80)` comprueba la longitud del texto Java. | `example = "admin"` muestra un ejemplo en Swagger UI. El usuario debe enviar el nombre de su cuenta. |
| `password` | `@NotBlank` exige contenido y `@Size(max = 72)` limita la longitud del texto Java. Con caracteres multibyte esta medida puede diferir del límite en bytes de BCrypt. | `format = "password"` indica a las herramientas que se trata de una contraseña y permite enmascarar su entrada. `accessMode = Schema.AccessMode.WRITE_ONLY` documenta que el cliente puede enviarla y que debe omitirse de las respuestas. |

`@Schema` pertenece a Swagger Core y describe el contrato. En Java, la respuesta del login omite la contraseña porque el controller devuelve un `TokenResponse` con solo tres campos. Una contraseña incorrecta pero con formato válido pasa la validación del DTO. La comprobación de identidad ocurre en el paso 4.

LoginRequest es un **record de Java**: declara datos inmutables con constructor y accesores generados, llamados `username()` y `password()`. No es una entidad JPA. TokenResponse y UserResponse también usan record para DTO pequeños. No imprimas LoginRequest: el toString generado contiene sus valores.

Un JSON inválido o campos vacíos se rechazan antes de ejecutar la autenticación. El advice de sesión 07 devuelve 400 y, si corresponde, mensajes por campo.

### Dónde están los endpoints de la carpeta «02 — Autenticación»

La colección tiene **tres peticiones de ejemplo, pero solo dos endpoints**. «Credenciales incorrectas» vuelve a llamar al mismo login con otros datos; no existe un controller de login incorrecto.

| Petición en Postman | Método y ruta | Implementación | ¿Necesita token? |
| --- | --- | --- | --- |
| Login — guardar token local | `POST /api/auth/login` | `AuthController.login(LoginRequest request)` | No; comprueba usuario y contraseña del cuerpo |
| Mi identidad | `GET /api/auth/me` | `AuthController.me(Authentication authentication)` | Sí; envía Bearer |
| Credenciales incorrectas | `POST /api/auth/login` | El mismo método `login`, con credenciales inválidas | No; se espera 401 |

Los dos métodos están en [AuthController.java](src/main/java/edu/jhcp/springboot/commerce/controller/AuthController.java), dentro de `src/main/java/edu/jhcp/springboot/commerce/controller/`.

### Cómo se construye POST /api/auth/login

Este fragmento muestra las anotaciones funcionales del código existente; las anotaciones de documentación se omiten aquí para concentrarte en el flujo:

```java
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        TokenResponse token = authService.login(request);
        return ResponseEntity.ok(token);
    }
    // El mismo controller también contiene me, explicado en el paso 6.
}
```

1. `@RequestMapping("/api/auth")` y `@PostMapping("/login")` se combinan para formar `/api/auth/login`. El método HTTP es POST.
2. En `SecurityConfig.securityFilterChain`, el matcher de ese POST usa `permitAll()`: permite intentar el login sin token previo. Esto no significa que cualquier contraseña sea aceptada.
3. `@RequestBody` convierte el JSON en [LoginRequest](src/main/java/edu/jhcp/springboot/commerce/dto/LoginRequest.java). `@Valid` comprueba `@NotBlank` y `@Size`: usuario de hasta 80 caracteres y contraseña de hasta 72, con la precaución de bytes de BCrypt explicada arriba.
4. Spring proporciona `AuthService` al constructor. `authService.login(request)` delega la comprobación de credenciales al servicio descrito en el paso 4.
5. Si la comprobación tiene éxito, `JwtService.issue` genera el token y devuelve un [TokenResponse](src/main/java/edu/jhcp/springboot/commerce/dto/TokenResponse.java).
6. `ResponseEntity.ok(token)` devuelve HTTP **200 OK** con el DTO en el cuerpo. Spring MVC lo convierte a JSON. Si las credenciales son incorrectas, el servicio lanza una excepción y el manejador devuelve **401** antes de llegar al `return` del controller.

**Compruébalo en Postman.** Envía un login correcto y busca `accessToken` en **Body**. En **Headers**, abre `Cache-Control` y localiza la directiva `no-store`: Spring Security la añade para indicar a las cachés que eviten guardar la respuesta. Repite con una contraseña incorrecta y comprueba el estado 401.

Con duración configurada en 900 segundos, el cuerpo tiene esta forma (el token mostrado es un marcador, no uno utilizable):

```json
{
  "accessToken": "<JWT generado por la aplicación>",
  "tokenType": "Bearer",
  "expiresIn": 900
}
```

### Probar login y credenciales incorrectas en Postman

1. Importa la [colección](commerce-s08.postman_collection.json). Configura `baseUrl` como `http://localhost:8080` y las variables locales `username` y `password` con la cuenta del panel.
2. Abre **02 — Autenticación → Login — guardar token local**. En **Authorization** usa **No Auth**. En **Body → raw → JSON** se envían `username` y `password`; el encabezado es `Content-Type: application/json`.
3. Pulsa **Send**. Debes recibir 200 y los tres campos anteriores. El script posterior a la respuesta guarda `accessToken` en la variable de colección `token` cuando el estado es 200; si ese login falla, elimina esa variable.
4. Abre **Credenciales incorrectas**. La colección envía un usuario inexistente y una contraseña incorrecta al mismo endpoint. Debes recibir 401 y `detail: "Usuario o contraseña incorrectos."`, sin token nuevo.
5. Revisa [GlobalExceptionHandler.handleAuthentication](src/main/java/edu/jhcp/springboot/commerce/exception/GlobalExceptionHandler.java): `@ExceptionHandler(AuthenticationException.class)` transforma el fallo del servicio en ProblemDetail con HTTP 401 y encabezado `WWW-Authenticate: Bearer`.

La petición separada «Credenciales incorrectas» comprueba el 401, pero no elimina el token guardado por un login exitoso anterior. Fallar otro intento de login no revoca un JWT ya emitido. Un cuerpo con campos vacíos produce **400 de validación**, distinto de **401 por credenciales incorrectas**.

## Paso 4. Comprobar credenciales antes de emitir

Abre [AuthService.java](src/main/java/edu/jhcp/springboot/commerce/service/AuthService.java). Spring entrega dos colaboradores a su constructor: `AuthenticationManager` para comprobar las credenciales y `JwtService` para emitir el JWT. El controller llama a `login(LoginRequest request)` y recibe un `TokenResponse` si el intento tiene éxito.

1. **Preparar el intento.** `UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password())` reúne los dos valores recibidos en un objeto de Spring Security marcado como pendiente de autenticación. En este punto cualquiera pudo escribir ese nombre.
2. **Buscar la cuenta y comprobar la contraseña.** `authenticationManager.authenticate(...)` recibe ese intento. `AuthenticationManager` es una interfaz funcional porque declara un único método abstracto, `authenticate`. El objeto inyectado es el `ProviderManager` construido en el paso 2. Delega en `DaoAuthenticationProvider`, que busca el usuario mediante `UserDetailsService.loadUserByUsername` y comprueba la contraseña con `PasswordEncoder.matches`. Aquí ocurre la comparación efectiva.
3. **Seguir el resultado.** Estas dos líneas de `AuthService.login` muestran dónde se separan los recorridos.

```java
Authentication authenticated = authenticationManager.authenticate(attempt);
return jwtService.issue(authenticated);
```

Si la contraseña coincide, el proveedor devuelve la identidad comprobada a través de `ProviderManager`. La primera línea la asigna a `authenticated`. La segunda la usa para emitir el JWT y el controller devuelve **200 OK**.

**¿Cómo se llega al 401 si el servicio no tiene un `throw` ni un `catch`?**

1. Si `PasswordEncoder.matches(...)` devuelve `false`, **`DaoAuthenticationProvider` lanza `BadCredentialsException`**.
2. En esta demo, `ProviderManager` tiene un único proveedor. Su llamada a `authenticate(attempt)` termina con esa excepción. Java interrumpe la primera línea antes de asignar `authenticated` y sale del servicio. Se omiten tanto la emisión del JWT como el `return ResponseEntity.ok(token)` del controller.
3. Spring MVC busca un manejador para la excepción. Como `BadCredentialsException` hereda de `AuthenticationException`, selecciona el método anotado con `@ExceptionHandler(AuthenticationException.class)` en [GlobalExceptionHandler](src/main/java/edu/jhcp/springboot/commerce/exception/GlobalExceptionHandler.java). Ese método construye el **401** con el mensaje «Usuario o contraseña incorrectos.». Un usuario desconocido recibe el mismo mensaje.

En Java, `var` permite al compilador deducir el tipo de una variable local. En este método usamos tipos explícitos para seguir los tres pasos: `UsernamePasswordAuthenticationToken attempt` contiene el intento inicial, `Authentication authenticated` contiene el resultado verificado y `jwtService.issue(authenticated)` devuelve un `TokenResponse`.

**Compruébalo en IntelliJ con dos intentos.** Ejecuta la demo en **Debug**. Coloca un breakpoint en `return jwtService.issue(authenticated)` de `AuthService.login` y otro en la línea `return ResponseEntity.status(401)` de `GlobalExceptionHandler.handleAuthentication`. En Postman usa `POST /api/auth/login` con el mismo usuario del panel en ambos intentos.

| Contraseña enviada | Dónde se detiene IntelliJ | Qué observar y cómo comprobar la respuesta |
| --- | --- | --- |
| La correcta | En `jwtService.issue(authenticated)` | Evalúa `authenticated.getName()` con **Alt+F8**. Verás el usuario que acaba de comprobar Spring. Pulsa **Resume** y comprueba que Postman recibe **200** y un `accessToken`. |
| Una incorrecta y no vacía | En `handleAuthentication` | En **Variables**, inspecciona el tipo real de `exception`: verás `BadCredentialsException`. Pulsa **Resume** y comprueba que Postman recibe **401** con el mensaje genérico. En este intento el breakpoint de emisión del JWT no se alcanza. |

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
- **sub** identifica al usuario verificado; **iss** identifica al emisor configurado en `commerce.jwt.issuer` (por ejemplo, `commerce-api`).
- **iat** es la fecha de emisión y **exp** la expiración, representadas en JWT como segundos desde el inicio de la época Unix. `expiresIn` de la respuesta es una duración en segundos.
- **JwsHeader** y **MacAlgorithm.HS256** indican explícitamente el algoritmo. No permitimos que el cliente elija uno diferente en el decoder.
- **JwtEncoderParameters.from** reúne encabezado y claims. `encode` delega la firma a NimbusJwtEncoder; `getTokenValue` devuelve la cadena compacta.
- En SecurityConfig, `ImmutableSecret` de Nimbus proporciona la clave a ese encoder. SecretKey y SecretKeySpec son tipos criptográficos de Java; no calculamos el HMAC manualmente.

El backend responde con `accessToken`, `tokenType: "Bearer"` y `expiresIn: 900`.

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

### Cómo se construye GET /api/auth/me («Mi identidad»)

En el mismo [AuthController](src/main/java/edu/jhcp/springboot/commerce/controller/AuthController.java) está implementado:

```java
@GetMapping("/me")
@SecurityRequirement(name = "bearerAuth")
@Operation(summary = "Consultar mi identidad",
        description = "Requiere token válido. No devuelve contraseñas ni el token.")
@ApiResponse(responseCode = "200", description = "Usuario autenticado", useReturnTypeSchema = true)
public UserResponse me(Authentication authentication) {
    return new UserResponse(authentication.getName());
}
```

1. `@GetMapping("/me")` se combina con `/api/auth` de la clase. No recibe JSON ni username por URL: consulta quién hizo la petición autenticada.
2. Esta ruta no coincide con los permisos públicos del catálogo. Por eso cae en `.requestMatchers("/api/**").authenticated()` de SecurityConfig.
3. Los filtros extraen el Bearer y el `JwtDecoder` valida firma, emisor y vigencia antes de ejecutar `me`.
4. Durante el login, [JwtService.issue](src/main/java/edu/jhcp/springboot/commerce/service/JwtService.java) escribe el nombre comprobado en el campo `sub` del JWT mediante `.subject(authenticated.getName())`. Cuando llega el GET con ese JWT, Spring Security deja la identidad validada en el contexto de seguridad de la petición. Spring MVC la entrega al parámetro `authentication` del método `me`. En esta demo, `authentication.getName()` toma su valor de `sub`.
5. [UserResponse](src/main/java/edu/jhcp/springboot/commerce/dto/UserResponse.java) contiene únicamente `username`. La respuesta es HTTP 200 y, si la cuenta usada es admin, `{"username":"admin"}`. No se renueva ni se devuelve otro token.
6. `@SecurityRequirement(name = "bearerAuth")` pertenece a Swagger Core. El nombre enlaza esta operación con el esquema HTTP Bearer declarado mediante `@SecurityScheme` en [OpenApiConfig](src/main/java/edu/jhcp/springboot/commerce/config/OpenApiConfig.java). Así Swagger UI indica que «Mi identidad» requiere un token y puede enviarlo si lo introduces en **Authorize**. Spring Security aplica la regla de acceso descrita en el punto 2 y verifica el token en el punto 3.

**Comprueba en IntelliJ de dónde sale el nombre.**

1. Ejecuta la demo en **Debug** y coloca un breakpoint en la línea de `AuthController.me` que contiene `return new UserResponse(authentication.getName())`.
2. En Postman ejecuta **Login — guardar token local** con tu cuenta y luego **Mi identidad**. Al detenerte en el breakpoint, observa en **Variables** que el objeto `authentication` es de tipo `JwtAuthenticationToken`.
3. Abre **Evaluate Expression** (`Alt+F8` en Windows) y evalúa `authentication.getName()`. Después evalúa `((org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken) authentication).getToken().getClaimAsString("sub")`. La segunda expresión accede al JWT de esa misma petición y lee directamente el campo `sub`. La conversión de tipo permite acceder al método `getToken()` desde el depurador.
4. Compara los resultados. Si entraste como `admin`, ambos muestran `"admin"`. Pulsa **Resume** y observa en Postman el JSON `{"username":"admin"}`: el método copió ese nombre al DTO de respuesta.

En Postman, abre **Mi identidad → Authorization**. Esta petición **hereda la autorización de la colección**: la colección define **Bearer Token** con `{{token}}`. Por eso no necesita una configuración duplicada en cada GET protegido, y un arreglo `header` vacío en el JSON de la colección no significa que se envíe sin autorización. Después de un login correcto, ejecuta la petición y comprueba el encabezado efectivo `Authorization: Bearer ...` en la consola de Postman.

Para comparar, cambia temporalmente esta petición a **No Auth**: obtendrás 401. Restaura **Inherit auth from parent** para volver a recibir 200 con un token vigente. Con token ausente o inválido no se ejecuta `me`: responde [SecurityProblemHandlers.commence](src/main/java/edu/jhcp/springboot/commerce/security/SecurityProblemHandlers.java), antes de llegar al controller.

### ¿Por qué algunos GET no llevan Authorization?

**La protección depende de la ruta y la regla configurada, no únicamente del verbo HTTP.** Los GET de productos y categorías son públicos para que cualquier visitante vea la tienda. En cambio, GET `/api/auth/me` es privado porque consulta la identidad. POST `/api/auth/login` es público para poder iniciar sesión; POST, PUT y DELETE del catálogo son privados porque modifican datos.

Recorrido para depurar: coloca breakpoints en `AuthController.login`, `AuthService.login`, `JwtService.issue` y `AuthController.me`. El login válido pasa por los tres primeros; consultar la identidad con Bearer válido llega a `me` sin emitir otro JWT. Con contraseña incorrecta se ejecuta `GlobalExceptionHandler.handleAuthentication`; con token inválido se ejecuta `SecurityProblemHandlers.commence` y no se alcanza `me`.

### Cómo leer securityFilterChain línea por línea

Para la primera lectura, localiza `authorizeHttpRequests` (quién puede entrar), `STATELESS` (cada petición protegida presenta su token) y `oauth2ResourceServer(...jwt...)` (quién verifica el Bearer). Para predecir el resultado de una petición, busca la **primera regla que coincida** con su método y ruta.

| Llamada, en el orden del archivo | Efecto en Commerce API |
| --- | --- |
| `csrf(AbstractHttpConfigurer::disable)` | Desactiva la protección frente a solicitudes falsificadas que aprovechan credenciales enviadas automáticamente por el navegador. Aquí la aplicación envía el Bearer explícitamente en un encabezado. Una aplicación que autentique mediante cookies requiere revisar esta decisión. |
| `sessionManagement(...STATELESS)` | Spring Security no crea ni usa una sesión HTTP para recordar la identidad. Aunque el login anterior haya sido exitoso, la siguiente petición protegida debe enviar el Bearer. |
| `requestCache(...disable)` | Evita guardar la petición inicial para reproducirla después del login. El cliente recibe el error y decide si vuelve a enviarla. |
| `formLogin(...disable)` | Desactiva el mecanismo de formulario de Spring Security. El panel usa nuestro POST con JSON. |
| `httpBasic(...disable)` | Desactiva la autenticación HTTP Basic. El cliente usa Bearer en las operaciones protegidas. |
| `logout(...disable)` | Desactiva el endpoint de logout provisto por los filtros. El botón del panel elimina la copia del token en la pestaña. |
| `authorizeHttpRequests(access -> ...)` | Abre la lista ordenada de reglas de acceso. `access -> ...` es una lambda de Java que configura esas reglas. |
| `dispatcherTypeMatchers(ERROR).permitAll()` | Permite al contenedor despachar internamente un error para que se produzca su respuesta. |
| Primer grupo de `requestMatchers(GET, ...).permitAll()` | Permite abrir la tienda, el HTML del panel, CSS, JavaScript, imágenes y documentación de Swagger. Abrir el HTML por sí solo no autoriza una escritura. |
| `requestMatchers(POST, "/api/auth/login").permitAll()` | Permite enviar credenciales para obtener el primer token. |
| GET de productos y categorías con `permitAll()` | Permite consultar el catálogo y sus filtros sin iniciar sesión. |
| `requestMatchers("/api/**").authenticated()` | Exige una identidad válida para las demás peticiones de la API, incluidas las escrituras y el GET de identidad. |
| `anyRequest().denyAll()` | Deniega cualquier petición que no haya coincidido con una regla anterior. |
| `exceptionHandling(...)` | Conecta los errores generales de seguridad con `errors`. `authenticationEntryPoint` produce 401 cuando falta autenticación válida y `accessDeniedHandler` produce 403 cuando se deniega el acceso. |
| `oauth2ResourceServer(resource -> resource.jwt(jwt -> { }) ...)` | Activa el procesamiento de Bearer JWT con el bean `JwtDecoder`. El cuerpo vacío de la lambda indica que aquí se usa la configuración JWT ya disponible. Los dos handlers de este bloque conectan también los fallos del procesamiento Bearer con el mismo formato de error. |
| `build()` | Completa el patrón *builder* de `HttpSecurity`: reúne la configuración y los filtros y devuelve la cadena ejecutable. La comprobación de usuario, contraseña o JWT ocurre más tarde, cuando llega una petición. |

**¿Son obligatorias todas las líneas?** La configuración depende del comportamiento que necesite cada aplicación. En esta demo las reglas públicas y protegidas, el soporte Bearer y el decoder permiten demostrar el control de acceso. `STATELESS` expresa cómo se recuerda la identidad entre peticiones. Las líneas del formulario, Basic, logout y caché explicitan decisiones sobre mecanismos alternativos. Los handlers propios conservan el formato ProblemDetail de la sesión 07. Para una explicación corta, sigue un GET público y luego `GET /api/auth/me` con y sin token. Así puedes enseñar las decisiones principales y consultar los demás ajustes cuando aparezca su efecto.

## Paso 7. Mantener errores consistentes

| Origen | Quién responde | Ejemplo |
| --- | --- | --- |
| Filtros de seguridad | SecurityProblemHandlers, AuthenticationEntryPoint | Token ausente, expirado, alterado o de otro emisor: 401 |
| Acceso denegado por la cadena | SecurityProblemHandlers, AccessDeniedHandler | 403; sin diferenciación por roles todavía |
| Login dentro de MVC | GlobalExceptionHandler.handleAuthentication | Usuario o contraseña incorrectos: 401 |
| DTO inválido | handleMethodArgumentNotValid heredado y personalizado | 400 con errors |
| Servicio | Handlers de ResourceNotFoundException y BusinessConflictException | 404 o 409 |
| Restricción de integridad de MySQL | Handler de DataIntegrityViolationException | 409 seguro, sin publicar SQL |

### ¿Por qué creamos SecurityProblemHandlers?

Sigue una petición desde Postman. Primero pasa por los **filtros de Spring Security**, que comprueban si puede continuar. Si continúa, llega al **`DispatcherServlet`**, la entrada de Spring MVC. MVC selecciona el método del controller y, si ocurre una excepción durante ese procesamiento, puede buscar un `@ExceptionHandler` en nuestro `@RestControllerAdvice` (`GlobalExceptionHandler`).

Ahora imagina que envías `GET /api/auth/me` sin token. Los filtros detectan que la ruta exige autenticación y terminan la petición **antes de entregarla al DispatcherServlet**. Por eso MVC nunca invoca `AuthController.me` ni tiene una excepción que enviar al advice. Creamos [SecurityProblemHandlers](src/main/java/edu/jhcp/springboot/commerce/security/SecurityProblemHandlers.java) para que también en ese punto el cliente reciba el JSON `ProblemDetail` que aprendió a leer en la sesión 07.

| Elemento de la clase | Para qué sirve |
| --- | --- |
| `@Component` (Spring Framework) | Spring descubre la clase, crea el bean y le inyecta `JsonMapper` por constructor. Después entrega ese bean al parámetro `errors` de `SecurityConfig.securityFilterChain`. |
| `implements AuthenticationEntryPoint` | Cuando falta una identidad válida, Spring Security llama a `commence(request, response, exception)` con una `AuthenticationException`. Dentro de ese método, la demo añade el encabezado `WWW-Authenticate: Bearer` y llama a `write` pasando **401** como segundo argumento. |
| `implements AccessDeniedHandler` | Cuando el usuario está autenticado pero una regla le deniega el acceso, Spring Security llama a `handle(request, response, exception)` con una `AccessDeniedException`. Dentro de ese método, la demo llama a `write` pasando **403** como segundo argumento. En esta sesión cualquier usuario autenticado puede administrar el catálogo. |
| `@Override` | Los nombres y los parámetros de `commence` y `handle` vienen de las interfaces de Spring Security. Con esta anotación, Java comprueba que implementamos sus métodos con la firma correcta. |

**¿De dónde sale el estado que ves en Postman?** Spring Security elige el método y le entrega la petición, la respuesta y la excepción. El código de la demo elige el número HTTP dentro de ese método. Por ejemplo, sigue el segundo argumento de esta línea de `commence`:

```java
write(response, 401, "Autenticación requerida", "Inicia sesión y envía un token válido y vigente.");
```

Al entrar en `private void write(HttpServletResponse response, int status, String title, String detail)`, el parámetro `status` vale `401`. Si llegas desde `handle`, vale `403`. **Ambos métodos llaman a `write` porque comparten el trabajo de construir la respuesta.** Este método privado usa `status` para crear el `ProblemDetail` y para fijar el estado HTTP con `response.setStatus(status)`. Luego escribe el cuerpo como JSON de tipo `application/problem+json`. Así el estado que muestra Postman y el campo `status` del cuerpo coinciden en ambos casos.

**¿Quién llama al bean?** En [SecurityConfig](src/main/java/edu/jhcp/springboot/commerce/config/SecurityConfig.java), `.authenticationEntryPoint(errors)` y `.accessDeniedHandler(errors)` conectan ese mismo objeto con los dos tipos de fallo, tanto en el manejo general de la cadena como en el procesamiento Bearer. Al arrancar, Spring conecta los componentes. Durante cada petición, los filtros deciden si deben invocar uno de esos métodos.

**Observa dos respuestas 401 en IntelliJ.** Pon un breakpoint en la primera instrucción de `SecurityProblemHandlers.commence` y otro en el `return` de [GlobalExceptionHandler.handleAuthentication](src/main/java/edu/jhcp/springboot/commerce/exception/GlobalExceptionHandler.java). Ejecuta en **Debug** y prueba en Postman:

1. Envía `GET /api/auth/me` con **No Auth**. Se alcanza `commence` porque falta el Bearer. Pulsa **Resume** y observa el 401.
2. Envía `POST /api/auth/login` con **No Auth**, un usuario existente y una contraseña incorrecta y no vacía. Esta ruta pública pasa los filtros. El controller llama a `AuthService.login` y el proveedor lanza `BadCredentialsException`. Ahora se alcanza `handleAuthentication` en el advice. Al continuar también obtienes 401, esta vez por un fallo ocurrido durante el login dentro de MVC.

Se conserva `type: about:blank`, un título, status coherente, detail seguro e instance con URN UUID. 401 significa falta de autenticación válida; 403 significa acceso denegado. Estar autenticado no evita errores de validación o negocio. Un 409 no pide volver a iniciar sesión.

Los logs conservan detalles de fallos inesperados con referencia instance. No se registran contraseñas ni tokens completos. Las propiedades `spring.web.error.include-*` solo afectan al respaldo de Boot; no construyen nuestro contrato. Explicación de URI y campos: [ProblemDetail en sesión 07](../../07-excepciones/demo/README.md#qué-es-problemdetail).

## Paso 8. Administrar productos y categorías

La tienda pública solo permite consultar y filtrar. El panel en `/admin.html` contiene login y administración. El HTML es público: descargarlo no da permisos. El backend exige el JWT aunque alguien quite `hidden` o invoque fetch desde Console.

### Crear un producto: ¿quién protege el POST?

En [ProductController.create](src/main/java/edu/jhcp/springboot/commerce/controller/ProductController.java), `@SecurityRequirement(name = "bearerAuth")` documenta en OpenAPI que esta operación espera un token Bearer. El nombre `bearerAuth` le indica a Swagger UI qué esquema de autenticación utilizar. **La regla que decide si la petición puede entrar al controller está en [SecurityConfig.securityFilterChain](src/main/java/edu/jhcp/springboot/commerce/config/SecurityConfig.java).**

Lee los cuatro `requestMatchers` de arriba hacia abajo. **Se aplica la primera regla que coincide con la petición.** Cuando se indica un método HTTP, deben coincidir el método y la ruta. El patrón `/**` incluye las rutas que cuelgan de ese prefijo.

| Orden en SecurityConfig | Qué petición coincide | Qué permite |
| --- | --- | --- |
| 1. GET de páginas, recursos y documentación | Por ejemplo, `GET /admin.html` o `GET /swagger-ui.html` | `permitAll()` permite abrirlos sin token. Cargar el HTML del panel y enviar un producto desde él son dos peticiones distintas. |
| 2. POST del login | `POST /api/auth/login` | `permitAll()` permite enviar las credenciales sin un token previo. El servicio comprueba el usuario y la contraseña para emitir el primer JWT. |
| 3. GET de productos y categorías | Por ejemplo, `GET /api/products` o `GET /api/products/7` | `permitAll()` permite consultar el catálogo sin iniciar sesión. |
| 4. Resto de `/api/**` | Cualquier método bajo `/api` que haya pasado las tres reglas anteriores sin coincidencia | `authenticated()` exige una identidad autenticada. Aquí entran tanto `POST /api/products` como `GET /api/auth/me`. |

Sigue ahora **`POST /api/products`**. La primera regla pide GET. La segunda admite POST, pero solo en la ruta del login. La tercera coincide con la ruta de productos, pero pide GET. Por tanto, se aplica la cuarta. Con un JWT válido, cualquier usuario autenticado de esta sesión puede llegar a `create`. Si falta el token, Spring Security devuelve 401 antes de entrar al controller.

**Compruébalo con el mismo POST en IntelliJ y Postman.**

1. Arranca la demo en **Debug**. En `ProductController.create`, coloca el breakpoint en la primera instrucción ejecutable: `ProductResponse created = productService.create(request);`.
2. En Postman prepara un `POST {{baseUrl}}/api/products` con **Body → raw → JSON**. Por ejemplo, usa `{"name":"Producto de práctica","price":25,"available":false,"categoryId":1}`. Sustituye `1` por un ID existente que hayas visto en `GET /api/categories`.
3. En **Authorization** selecciona **No Auth** y pulsa **Send**. Obtendrás **401**. El breakpoint no se alcanza y el producto no se crea.
4. Ejecuta el login de la colección. Regresa al mismo POST y selecciona **Bearer Token** con `{{token}}`. Conserva el mismo cuerpo y pulsa **Send**. Con un JWT vigente, IntelliJ se detiene en el breakpoint. Expande `request` en **Variables** para ver los datos del producto antes de guardarlo. Pulsa **Resume**: Postman recibe **201 Created** y el encabezado `Location` con la ruta del producto creado.

### Administrar categorías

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
| @RestController, @RequestMapping, @PostMapping, @GetMapping, @RequestBody | Spring MVC | Rutas y conversión del cuerpo |
| @ExceptionHandler, @RestControllerAdvice | Spring MVC | Traducir excepciones que llegan al flujo MVC |
| @Valid, @NotBlank, @Size | Jakarta Validation | Comprobar DTO |
| @Override, record, Instant, StandardCharsets | Java | Herencia, DTO inmutable, tiempo y codificación |
| Authentication, PasswordEncoder, SecurityFilterChain | Spring Security | Identidad, contraseñas y control HTTP |
| JwtEncoder, JwtDecoder, JwtClaimsSet, JwsHeader | Spring Security OAuth2/JOSE | Firma y validación de tokens |
| @SecurityScheme, @SecurityRequirement, @Operation, @ApiResponse, @Schema | Swagger Core | Documentar seguridad y datos en OpenAPI |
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
