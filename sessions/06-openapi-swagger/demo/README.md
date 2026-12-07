# Demo — Documentar Commerce API desde el código

**Sesión 06.** Java 21, Spring Boot **4.1.2**, Maven 3, MySQL real y paquete edu.jhcp.springboot.commerce. Demo independiente basada en sesión 05. Conserva CRUD, validación, DTO, filtros y frontend con la marca **@JavierCuadrosTech**.

Objetivo: que otra persona pueda descubrir qué enviar a la API y comprobar sus respuestas sin leer toda su implementación.

## Preparación antes de la práctica

1. Ejecutar [schema.sql](../database/schema.sql) y después [data.sql](../database/data.sql) en MySQL Workbench. Preparan **commerce_s06**, con tres categorías y seis productos sintéticos, sin borrar ni sobrescribir filas existentes. IF NOT EXISTS no migra tablas incompatibles.
2. Abrir [pom.xml](pom.xml) como proyecto Maven independiente en IntelliJ. Configurar JDK 21 en proyecto, importador y runner; Maven home path: **Bundled (Maven 3)**.
3. Recargar Maven para descargar la nueva dependencia. No crear otro repositorio Git.
4. En la configuración de ejecución de DemoApplication, definir DB_USERNAME y DB_PASSWORD con la cuenta local; DB_URL es opcional y por defecto apunta a jdbc:mysql://localhost:3306/commerce_s06. No guardar credenciales en archivos versionados.
5. Detener otras demos que ocupen 8080 y ejecutar DemoApplication.
6. Abrir [Swagger UI](http://localhost:8080/swagger-ui.html). La redirección a /swagger-ui/index.html es normal.
7. Comparar con [OpenAPI JSON](http://localhost:8080/v3/api-docs) y con la [tienda](http://localhost:8080/).

No se necesita instalar Swagger UI por separado: sus recursos vienen en la dependencia. La documentación requiere que la aplicación arranque; en esta demo eso incluye conectarse a MySQL y validar su esquema. Se conservan ddl-auto=validate, spring.sql.init.mode=never y open-in-view=false.

## Problema → Análisis → Diseño

Un equipo de frontend necesita saber cómo consultar productos, qué campos enviar y qué significa cada respuesta. Los nombres de métodos Java no bastan para comunicar ese contrato.

> **Spring Boot construye, springdoc documenta, OpenAPI describe y Swagger UI visualiza.**

Spring Boot permite construir y ejecutar nuestra aplicación; springdoc genera su documentación a partir del código; OpenAPI establece cómo describir el contrato; Swagger UI lo presenta y permite probarlo.

### OpenAPI vs. Swagger UI: la analogía de un restaurante

**OpenAPI — El documento técnico**

Imagina un documento estructurado que define los platos disponibles, sus ingredientes, cantidades y condiciones para solicitarlos. Puede ser interpretado por personas y por el software que gestiona los pedidos del restaurante.

En una API, los platos representan las operaciones disponibles; los ingredientes y cantidades representan los datos y parámetros que debemos enviar; las condiciones indican requisitos y resultados posibles.

OpenAPI es la especificación estándar para describir ese contrato. El documento de nuestra API, escrito conforme a esa especificación, puede expresarse en JSON o YAML. Describe cómo solicitar una operación y qué respuesta esperar; no explica la receta interna del servicio ni cómo ejecuta sus consultas SQL.

**Swagger UI — El menú interactivo**

Es el menú que presenta esa información de manera organizada, visual y fácil de comprender. El cliente puede consultar las opciones, completar los datos de su pedido y enviarlo a la cocina.

En nuestra demo, Swagger UI lee el documento OpenAPI, muestra las operaciones y permite enviar peticiones mediante **Try it out → Execute**. La aplicación Spring Boot procesa la petición y devuelve una respuesta real.

| Característica | OpenAPI | Swagger UI |
| --- | --- | --- |
| ¿Qué es? | Una especificación estándar | Una herramienta visual |
| ¿Qué representa? | El contrato de la API | Una representación interactiva del contrato |
| Formato | Documento JSON o YAML | Interfaz web |
| ¿Quién lo consume? | Desarrolladores y herramientas de software | Principalmente desarrolladores y testers |
| ¿Permite ejecutar solicitudes directamente? | No, por sí solo | Sí, mediante su interfaz |
| Ruta en esta demo | `/v3/api-docs` (documento JSON) | `/swagger-ui.html` |

**Pregunta para la clase:** «Si cerramos el menú interactivo, ¿deja de funcionar la cocina?». No: la API sigue atendiendo peticiones. Podemos consumirla desde el frontend o Postman aunque no tengamos Swagger UI abierto.

### Vocabulario para continuar la demo

| Concepto | Explicación para la clase |
| --- | --- |
| OpenAPI | Especificación que describe operaciones, parámetros, cuerpos, esquemas y respuestas |
| Swagger UI | Interfaz que presenta el contrato y permite enviar peticiones |
| springdoc-openapi | Integra Spring Boot con la generación del contrato y Swagger UI |
| Comentario Java / Javadoc | Explicación para quien lee el código; en esta configuración no se publica automáticamente en Swagger UI |
| Anotación documental | Metadatos que enriquecen el contrato generado |

Recorrido de la documentación:

```text
Controllers + DTO + configuración
              ↓ springdoc
       /v3/api-docs (OpenAPI)
              ↓
       /swagger-ui.html (interfaz)
              ↓ Try it out → Execute
       API real → servicio → MySQL
```

Swagger UI no simula respuestas. POST, PUT y DELETE modifican la base real. Usar productos propios de práctica.

### ¿A quién pertenece cada anotación?

**Las anotaciones documentales que usamos son de Swagger Core y describen conceptos de OpenAPI. springdoc las integra con Spring Boot; Swagger UI muestra el documento resultante.** No son anotaciones de Swagger UI ni anotaciones propias de springdoc.

OpenAPI es una especificación independiente del lenguaje: define el contrato, no una biblioteca Java de anotaciones. Swagger Core proporciona esas anotaciones mediante su biblioteca swagger-annotations, que llega como dependencia transitiva del starter de springdoc. Una dependencia transitiva es una biblioteca que Maven incorpora porque otra dependencia la necesita. [Referencia oficial de las anotaciones de Swagger Core](https://github.com/swagger-api/swagger-core/wiki/Swagger-2.X---Annotations).

#### Configuración: OpenApiConfig

| Anotación | Pertenece a | Paquete Java | Papel en esta demo |
| --- | --- | --- | --- |
| @Configuration | Spring Framework | org.springframework.context.annotation | Registrar la clase de configuración en Spring |
| @OpenAPIDefinition | Swagger Core; documenta OpenAPI | io.swagger.v3.oas.annotations | Declarar metadatos del contrato |
| @Info | Swagger Core; documenta OpenAPI | io.swagger.v3.oas.annotations.info | Describir título, versión y propósito |
| @Contact | Swagger Core; documenta OpenAPI | io.swagger.v3.oas.annotations.info | Describir el contacto |

#### Controllers: ProductController y CategoryController

| Anotación | Pertenece a | Paquete Java | Papel en esta demo |
| --- | --- | --- | --- |
| @RestController, @RequestMapping | Spring Framework, módulo Spring MVC | org.springframework.web.bind.annotation | Exponer el controller y definir sus rutas |
| @GetMapping, @PostMapping, @PutMapping, @DeleteMapping | Spring MVC | org.springframework.web.bind.annotation | Asociar métodos Java con operaciones HTTP |
| @PathVariable, @RequestParam, @RequestBody | Spring MVC | org.springframework.web.bind.annotation | Recibir datos de la URL, query o cuerpo |
| @Valid | Jakarta Validation | jakarta.validation | Solicitar validación del DTO al integrarse con Spring MVC |
| @Tag | Swagger Core; documenta OpenAPI | io.swagger.v3.oas.annotations.tags | Agrupar operaciones |
| @Operation, @Parameter | Swagger Core; documenta OpenAPI | io.swagger.v3.oas.annotations | Describir operaciones y parámetros |
| @ApiResponses, @ApiResponse | Swagger Core; documenta OpenAPI | io.swagger.v3.oas.annotations.responses | Describir resultados HTTP posibles |
| @Header | Swagger Core; documenta OpenAPI | io.swagger.v3.oas.annotations.headers | Describir encabezados de respuesta |
| @Content | Swagger Core; documenta OpenAPI | io.swagger.v3.oas.annotations.media | Describir el contenido de una respuesta |
| @Schema | Swagger Core; documenta OpenAPI | io.swagger.v3.oas.annotations.media | Describir tipos dentro de encabezados o contenidos |

#### DTO: ProductRequest, ProductResponse y CategoryResponse

| Anotación | Pertenece a | Paquete Java | Papel en esta demo |
| --- | --- | --- | --- |
| @Schema | Swagger Core; documenta OpenAPI | io.swagger.v3.oas.annotations.media | Describir objetos, campos y ejemplos |
| @NotBlank, @Size, @NotNull, @DecimalMin, @Digits, @Positive | Jakarta Validation | jakarta.validation.constraints | Declarar restricciones de entrada en ProductRequest |

Jakarta Validation define las anotaciones de validación; Hibernate Validator es la implementación utilizada por el starter de validación. Spring MVC activa la validación del cuerpo marcado con @Valid. Aunque springdoc pueda reflejar restricciones en el contrato, no es quien valida la petición.

#### Entonces, ¿qué aportan springdoc y Swagger UI?

- **springdoc:** integra la generación documental con Spring Boot. Combina información de Spring MVC, DTO, restricciones y anotaciones de Swagger Core para producir OpenAPI. En esta demo también configuramos sus propiedades springdoc.paths-to-match y springdoc.swagger-ui.path; son propiedades, no anotaciones.
- **Swagger UI:** lee el documento OpenAPI y ofrece la interfaz para consultarlo y enviar peticiones. No lee nuestros archivos Java ni aporta las anotaciones de los controllers.
- **OpenAPI:** establece la estructura y el significado del contrato que intercambian estas herramientas.

**Respuesta breve para los estudiantes:** «@Operation y @Schema vienen de Swagger Core y sirven para documentar OpenAPI. springdoc las integra con nuestra aplicación y Swagger UI muestra el resultado».

**Cómo comprobarlo en IntelliJ:** revisar el import o navegar a la declaración de la anotación. Por ejemplo, io.swagger.v3.oas.annotations.media.Schema identifica su procedencia. No confundir @RequestBody de org.springframework.web.bind.annotation, usado en nuestra demo, con la anotación documental homónima de io.swagger.v3.oas.annotations.parameters.

## Ruta docente: qué abrir y en qué orden

Esta tabla permite explicar la implementación completa desde este README:

Antes del recorrido, consultar la [clasificación por biblioteca](#a-quién-pertenece-cada-anotación) para distinguir las anotaciones de ejecución, validación y documentación.

| Orden | Archivo | Qué enseñar | Qué observar |
| --- | --- | --- | --- |
| 1 | [pom.xml](pom.xml) | La dependencia springdoc-openapi-starter-webmvc-ui habilita OpenAPI y Swagger UI | Las dos URLs documentales |
| 2 | [DemoApplication.java](src/main/java/edu/jhcp/springboot/commerce/DemoApplication.java) | El escaneo de Spring alcanza el paquete config | No requiere otra aplicación ni servidor |
| 3 | [OpenApiConfig.java](src/main/java/edu/jhcp/springboot/commerce/config/OpenApiConfig.java) | Metadatos generales del contrato | Título, versión, descripción y contacto |
| 4 | [ProductController.java](src/main/java/edu/jhcp/springboot/commerce/controller/ProductController.java) | Operaciones, parámetros, respuestas y encabezados | Grupo Productos y detalles de GET/POST/PUT/DELETE |
| 5 | [ProductRequest.java](src/main/java/edu/jhcp/springboot/commerce/dto/ProductRequest.java) | Entrada, ejemplos y validaciones | Request body y esquema de entrada |
| 6 | [ProductResponse.java](src/main/java/edu/jhcp/springboot/commerce/dto/ProductResponse.java) y [CategoryResponse.java](src/main/java/edu/jhcp/springboot/commerce/dto/CategoryResponse.java) | Salida y objeto anidado | Schemas y respuesta con category |
| 7 | [CategoryController.java](src/main/java/edu/jhcp/springboot/commerce/controller/CategoryController.java) | Segundo grupo con una operación existente | GET de categorías |
| 8 | [application.properties](src/main/resources/application.properties) | springdoc.paths-to-match y springdoc.swagger-ui.path; ver la [explicación del paso 8](#paso-8-configurar-las-rutas-documentales-en-applicationproperties) | Solo operaciones bajo /api/** en el contrato; Swagger UI en /swagger-ui.html; tienda en / |
| 9 | [OpenApiMySqlIT.java](src/test/java/edu/jhcp/springboot/commerce/OpenApiMySqlIT.java) | Verificación del documento generado | Contrato acorde con DTO y respuestas |

Los servicios, repositorios y entidades mantienen sus responsabilidades de sesión 05. Las anotaciones documentales se colocan en la frontera HTTP y sus DTO; no hace falta anotar toda la aplicación.

## Implementación guiada (35 minutos)

### 1. De documentación automática a enriquecida (10 minutos)

**La dependencia `springdoc-openapi-starter-webmvc-ui` habilita la generación del documento OpenAPI y la interfaz Swagger UI en nuestra aplicación Spring Boot.**

Una **dependencia** es una biblioteca que nuestro proyecto utiliza. La declaramos en Maven para incorporar sus funcionalidades sin programarlas desde cero. Un **starter** reúne bibliotecas y configuración para facilitar una integración con Spring Boot. En este nombre, **webmvc** indica que corresponde al modelo web utilizado por nuestros controllers y **ui** significa interfaz de usuario.

Al agregarla y arrancar la aplicación:

1. springdoc inspecciona los controllers, sus rutas y los tipos de entrada y salida.
2. Genera un documento OpenAPI accesible en /v3/api-docs.
3. Sirve Swagger UI, que lee ese documento y lo presenta como una página navegable.
4. Desde esa página podemos ejecutar peticiones contra nuestros endpoints.

Para explicarlo: «La dependencia nos entrega las herramientas para construir y mostrar el manual de nuestra API. Las anotaciones nos permiten completar ese manual con explicaciones del negocio».

En una copia de trabajo de la demo 05, el primer paso sería agregar al pom:

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>3.2.1</version>
</dependency>
```

Esta demo ya contiene la dependencia y las anotaciones: no volver a agregarlas. Para mostrar el antes/después, comenzar con esa copia sin anotaciones documentales o recorrer los cambios en este proyecto.

springdoc deduce rutas, métodos HTTP y tipos a partir de Spring MVC. Las anotaciones agregan el significado empresarial que no puede deducir del código. Se fija 3.2.1 por compatibilidad con Boot 4.1.2 según la [matriz oficial](https://springdoc.org/#_what_is_the_compatibility_matrix_of_springdoc_openapi_with_spring_boot).

Preguntar: «¿Puede el tipo Long decirnos por sí solo si este identificador corresponde a un producto o a una categoría?».

Abrir OpenApiConfig:

- **@Configuration:** hace que Spring reconozca esta clase de configuración.
- **@OpenAPIDefinition:** declara información global del contrato.
- **@Info:** contiene título, descripción y versión de nuestra API.
- **@Contact:** publica el nombre de contacto @JavierCuadrosTech.

La versión 1.0 en @Info es una etiqueta de Commerce API; no es la versión de Spring Boot, springdoc ni del estándar OpenAPI. La configuración personaliza la presentación; la dependencia ya permite generar documentación sin esta clase.

#### ¿Qué significa cada anotación de OpenApiConfig?

Una **anotación** es información que colocamos en el código con el símbolo @ para que una herramienta o framework la interprete. No todas tienen el mismo propósito: @Configuration pertenece a Spring; las anotaciones OpenAPI que siguen pertenecen a io.swagger.v3.oas.annotations.

**@Configuration — Clase de configuración de Spring**

Se escribe sobre OpenApiConfig. Indica que esta clase contiene configuración de la aplicación y permite que Spring la registre y gestione dentro de su contenedor. Como está bajo el paquete de DemoApplication, el escaneo de componentes la encuentra.

En esta demo sirve como lugar para la configuración documental. No necesita un método @Bean porque usamos anotaciones para declarar los metadatos. Por sí sola, @Configuration no genera Swagger UI.

Para explicarlo: «Spring encuentra esta clase de configuración; springdoc interpreta la información documental que pusimos en ella».

**@OpenAPIDefinition — Definición general de la API**

Se coloca sobre la clase y permite declarar metadatos del contrato completo. Un **metadato** es información que describe otra información: aquí describimos nuestra API con su título, versión y contacto. No describe un producto individual ni crea una ruta HTTP.

En esta demo utiliza el atributo info para contener @Info. Podemos leer la estructura así:

```text
@OpenAPIDefinition
└── info: @Info
    ├── title: Commerce API
    ├── version: 1.0
    ├── description: propósito de la API
    └── contact: @Contact
        └── name: @JavierCuadrosTech
```

**@Info — Información de presentación**

Se escribe dentro de @OpenAPIDefinition. Sus atributos title, description y version permiten identificar qué API está consultando el lector y qué versión de su contrato se presenta. Swagger UI utiliza estos datos en la presentación general de la documentación.

Para explicarlo: «@Info es la portada del manual: nombre, propósito y versión».

**@Contact — Persona o equipo de contacto**

Se escribe dentro del atributo contact de @Info. En Commerce API usamos name para mostrar @JavierCuadrosTech. También permite declarar url y email si se dispone de datos apropiados para publicar; aquí no los configuramos.

Es información documental: no crea usuarios, no autentica y no envía mensajes.

**Comprobación en clase:** abrir Swagger UI y localizar el título, versión, descripción y contacto. En /v3/api-docs buscar la propiedad info para ver los mismos datos en JSON.

### 2. Documentar el controller (15 minutos)

Recorrer ProductController primero con GET /api/products/{id}, luego POST y DELETE. Comparar cada anotación con la sección correspondiente de Swagger UI.

| Anotación o atributo | Función | Ejemplo de esta demo |
| --- | --- | --- |
| @Tag | Agrupa operaciones y explica su propósito | Productos / Categorías |
| @Operation | Describe una operación | summary breve y description con reglas del CRUD |
| @Parameter | Explica un parámetro de ruta o query | ID, categoría opcional, precio máximo |
| @ApiResponses | Reúne respuestas posibles | Éxito y errores del POST |
| @ApiResponse | Describe un estado HTTP | 201 creado, 404 inexistente |
| useReturnTypeSchema=true | Obtiene el esquema del tipo Java retornado | ProductResponse o List<ProductResponse> |
| @Header | Documenta un encabezado de respuesta | Location del POST |
| @Content | Describe el contenido de una respuesta | Esquema de objeto para errores |
| @Schema | Describe un tipo, campo o ejemplo | Tipo string del encabezado Location |

#### @Tag — Organizar las operaciones

Tag significa **etiqueta**. Se usa para agrupar operaciones relacionadas en la documentación. En ProductController, @Tag(name="Productos", ...) agrupa sus operaciones bajo Productos; CategoryController usa Categorías.

El atributo name da nombre al grupo y description explica qué contiene. Esto cambia la organización de Swagger UI, pero no la URL ni la lógica de los métodos.

Para explicarlo: «Las etiquetas son las secciones del manual: aquí están las operaciones de productos y aquí las de categorías».

#### @Operation — Explicar una operación HTTP

Una **operación** combina método HTTP y ruta. GET /api/products y POST /api/products son operaciones diferentes aunque compartan URL.

@Operation se coloca sobre el método Java que atiende la petición. En esta demo usamos:

- summary: título breve que permite reconocer la operación, como «Crear un producto».
- description: explicación más detallada, por ejemplo qué datos exige o qué sucede si el ID no existe.

Swagger UI muestra el resumen junto a la operación y la descripción al desplegarla. @PostMapping sigue siendo quien vincula el método Java con POST; @Operation explica esa operación.

#### @Parameter — Explicar una entrada en ruta o query

Se coloca junto al parámetro Java del método. Aporta una descripción y un ejemplo para que quien consume la API sepa qué valor enviar.

En GET /api/products/{id}, el ID forma parte de la ruta. En GET /api/products?categoryId=2, categoryId es un parámetro de consulta o **query**. En ambos casos @Parameter complementa la información que springdoc deduce de Spring MVC.

Fragmento del método de consulta por ID:

```java
@Parameter(description = "Identificador del producto", example = "1")
@PathVariable("id") Long id
```

Leerlo en dos partes: «@PathVariable toma el ID de la URL; @Parameter explica ese ID en la documentación». example="1" proporciona un valor ilustrativo; no obliga al usuario a consultar siempre el producto 1.

Para documentar los campos de un cuerpo JSON usamos el DTO y @Schema, como veremos más adelante.

#### @ApiResponses y @ApiResponse — Explicar los resultados posibles

Una **respuesta HTTP** tiene un estado, encabezados y, cuando corresponde, un cuerpo. Una operación puede tener varios resultados según la petición recibida.

- **@ApiResponses**, en plural, reúne varias descripciones de respuesta sobre un mismo método.
- **@ApiResponse**, en singular, describe una respuesta: responseCode indica el código HTTP y description explica su significado. También puede documentar encabezados y contenido.

En el POST de productos documentamos 201 si se crea, 400 si la entrada es inválida, 404 si la categoría no existe y 415 si el formato del cuerpo no es soportado. Son posibilidades, no cuatro respuestas que se envían juntas.

Cuando documentamos una sola respuesta podemos usar directamente @ApiResponse, como en el GET de categorías, sin envolverla en @ApiResponses.

El atributo **useReturnTypeSchema=true** indica que se utilice el tipo retornado por el método para describir el cuerpo. Así, ProductResponse se representa como un objeto y List<ProductResponse> como una lista. No convierte el resultado: esa conversión HTTP sigue siendo responsabilidad de Spring.

Para explicarlo: «Le contamos al consumidor qué resultados debe estar preparado para recibir».

#### @Header — Documentar un encabezado de respuesta

Un **encabezado HTTP** transporta información adicional al cuerpo. Por ejemplo, al crear un producto enviamos Location con la ruta donde puede consultarse.

En esta demo @Header está dentro del atributo headers de @ApiResponse del 201. name identifica el encabezado, description explica su propósito y schema describe su valor como texto, con el ejemplo /api/products/7.

@Header no envía el encabezado. Lo envía ResponseEntity.created(...); la anotación lo documenta. Tampoco debe confundirse con @RequestHeader de Spring, que sirve para leer encabezados de una petición.

**Comprobación:** ejecutar POST y comparar la descripción de Location con el valor real mostrado en los encabezados de Server response.

#### @Content — Describir el cuerpo de la respuesta

Content significa **contenido**. Se utiliza dentro de @ApiResponse para indicar cómo se describe el cuerpo. Puede incluir el tipo de contenido, como application/json, su esquema y ejemplos.

Dos usos concretos de esta demo:

- En los errores, @Content(schema = @Schema(type = "object")) describe un objeto sin fijar todavía una estructura personalizada de campos.
- En DELETE, content = @Content deja la respuesta 204 sin contenido documentado, porque la implementación no devuelve cuerpo.

Un cuerpo vacío no es un objeto JSON vacío: 204 sin cuerpo y 200 con {} son respuestas diferentes. Tampoco se debe describir ProductResponse como cuerpo de un error solo porque el método lo retorna cuando tiene éxito.

Para explicarlo: «@ApiResponse indica el resultado; @Header describe información adicional y @Content describe el cuerpo, si lo hay».

**Diferencia decisiva:** @ApiResponse(responseCode="201") no cambia el estado HTTP. El 201 real se produce con ResponseEntity.created(...). @Parameter tampoco lee la URL: lo hacen @PathVariable y @RequestParam.

En DELETE, content = @Content expresa que el 204 no tiene cuerpo. En los errores se usa un esquema genérico de objeto, sin prometer campos que todavía no hemos estandarizado. El manejo global de errores corresponde a la sesión 07.

No confundir **@RequestBody de Spring MVC** con una anotación del mismo nombre del paquete OpenAPI. Esta demo utiliza la de Spring para deserializar JSON. springdoc detecta el cuerpo mediante ella y el tipo ProductRequest; no necesitamos otra anotación para habilitarlo.

Preguntar: «Si documento 200 en DELETE pero el método devuelve 204, ¿qué verá el cliente?». Respuesta: recibirá 204; habremos escrito una documentación incorrecta.

### 3. Documentar los DTO (10 minutos)

#### @Schema — Describir la forma de los datos

Schema significa **esquema**: una descripción de cómo son los datos, sus propiedades y tipos. En este contexto no es el esquema de tablas MySQL ni el archivo schema.sql. Es la forma de los datos que recibe o entrega la API.

@Schema se puede utilizar sobre una clase DTO para describir el objeto completo y sobre sus campos para explicar cada propiedad. En esta demo:

- **description** explica el significado del dato.
- **example** proporciona un valor ilustrativo que Swagger UI puede utilizar para construir su ejemplo de JSON.
- **type**, cuando se utiliza explícitamente, describe el tipo documental, como string u object. Normalmente springdoc lo deduce del tipo Java.

Fragmento del campo name de ProductRequest:

```java
@Schema(description = "Nombre comercial; no admite solo espacios", example = "Cámara web")
@NotBlank(message = "El nombre es obligatorio")
@Size(max = 120, message = "El nombre admite hasta 120 caracteres")
private String name;
```

Explicación línea a línea:

1. @Schema ayuda al consumidor a entender qué representa name y qué valor podría enviar.
2. @NotBlank exige un texto que no sea nulo, vacío ni solo espacios.
3. @Size limita su longitud.
4. String name declara la propiedad Java que se recibe en el DTO.

Las líneas 2 y 3 se comprueban al procesar el DTO con @Valid. La primera no implementa esas validaciones.

**Comprobación:** desplegar Schemas en Swagger UI y comparar ProductRequest con ProductResponse. En entrada se pide categoryId; en salida aparece category con id y name, descrita por CategoryResponse. Después abrir POST y reconocer el ejemplo de entrada.

Abrir ProductRequest, ProductResponse y CategoryResponse:

- @Schema en la clase describe el objeto completo.
- @Schema en cada campo aporta description y example.
- Los ejemplos ilustran valores; no asignan valores por defecto ni crean filas en MySQL.
- ProductRequest tiene name, price, available y categoryId; no admite elegir el ID del nuevo producto.
- ProductResponse tiene id, name, price, available y **category**, un CategoryResponse anidado.
- Los DTO de salida no exponen entidades JPA.

Las restricciones Jakarta de sesión 05 permanecen: @NotBlank, @Size, @NotNull, @DecimalMin, @Digits y @Positive. springdoc refleja parte de estas restricciones en el esquema; las reglas explicadas en texto también deben comprobarse con peticiones reales.

**@Schema describe; @Valid y las restricciones Jakarta validan.** Cambiar example="99.90" no cambia el precio enviado ni evita que alguien envíe un precio negativo.

### Paso 8: configurar las rutas documentales en application.properties

Este paso completa la ruta docente antes de ejecutar las pruebas. Su explicación forma parte de los 35 minutos de implementación guiada; no añade otro bloque práctico.

Abrir [application.properties](src/main/resources/application.properties) y localizar:

```properties
# Documentar únicamente nuestra API. La tienda sigue disponible en /.
springdoc.paths-to-match=/api/**
# Esta es la ruta predeterminada; se deja explícita para reconocerla en clase.
springdoc.swagger-ui.path=/swagger-ui.html
```

**springdoc.paths-to-match=/api/** — Seleccionar qué operaciones documentar**

Esta propiedad indica qué patrones de rutas deben coincidir para incluir las operaciones en el documento OpenAPI. En el valor `/api/**`, los dos asteriscos abarcan los segmentos que siguen a `/api/`: por ejemplo, /api/products, /api/products/1 y /api/categories.

El filtro selecciona operaciones para la documentación; no cambia los @RequestMapping, no bloquea peticiones ni añade seguridad. Una ruta fuera de ese patrón puede seguir funcionando aunque no aparezca en el contrato.

La tienda sigue disponible en / porque Spring Boot continúa sirviendo el index.html de static/. Esta propiedad no mueve ni deshabilita el frontend.

Para explicarlo: «Elegimos qué parte de la aplicación aparecerá en el manual. Las rutas siguen funcionando donde ya estaban».

**springdoc.swagger-ui.path=/swagger-ui.html — Definir la entrada a Swagger UI**

Esta propiedad establece la ruta de acceso a la interfaz documental. En nuestra aplicación local se abre con http://localhost:8080/swagger-ui.html. El valor coincide con el predeterminado de springdoc; lo dejamos explícito para reconocerlo en clase.

Es normal que el navegador redirija a /swagger-ui/index.html. Esta configuración no cambia las rutas de los productos ni la URL del documento OpenAPI, que permanece en /v3/api-docs.

Para explicarlo: «Esta es la dirección para abrir el manual interactivo; el documento que ese manual utiliza tiene otra dirección».

**Comprobación en clase**

| Dirección | Qué debe observar el estudiante |
| --- | --- |
| http://localhost:8080/ | La tienda sigue disponible |
| http://localhost:8080/swagger-ui.html | Abre Swagger UI, con posible redirección a /swagger-ui/index.html |
| http://localhost:8080/v3/api-docs | JSON del contrato; su propiedad paths contiene las operaciones bajo /api/ |
| http://localhost:8080/api/products | El endpoint conserva su respuesta JSON de productos |

Las URLs de Swagger UI y del documento siguen accesibles aunque no comiencen por /api/: paths-to-match filtra las operaciones descritas, no las rutas que sirven la propia documentación. Si se modifican estas propiedades durante la explicación, reiniciar la aplicación para aplicar los cambios.

## Pruebas con Swagger UI (15 minutos)

En cada operación: desplegarla → **Try it out** → completar parámetros o body → **Execute**. Comparar la sección documental de respuestas con **Server response**, que muestra la respuesta real.

1. Ejecutar GET /api/categories. Elegir un categoryId que exista, por ejemplo 1 con los datos semilla.
2. Ejecutar GET /api/products y GET /api/products/{id} con id=1.
3. Probar los filtros: categoryId=2, /available y /by-price?maxPrice=100. Son consultas separadas; los filtros no se combinan.
4. En POST /api/products, enviar:

```json
{
  "name": "Cámara web de práctica S06",
  "price": 99.90,
  "available": true,
  "categoryId": 1
}
```

5. Comprobar **201**, copiar el ID real y el encabezado **Location**. El ID 7 de los ejemplos es ilustrativo.
6. Ejecutar GET con ese ID. La respuesta contiene category como objeto.
7. En PUT con ese ID, enviar los cuatro campos: cambiar price a 119.90 y available a false. Esperar 200 y el mismo ID. PUT no es una actualización parcial.
8. Ejecutar DELETE con ese ID: **204 y cuerpo vacío**. Repetir GET: **404**. Eliminar solo registros propios.

| Comprobación adicional | Resultado esperado |
| --- | --- |
| POST con name vacío o price=-1 | 400 |
| POST con available=false y demás datos válidos | 201; false es válido |
| POST con categoryId positivo inexistente | 404 |
| PUT omitiendo available | 400 |
| GET por ID no numérico | 400 |
| GET /api/products/by-price sin maxPrice | 400 |
| GET con categoría sin coincidencias | 200 y [] |
| GET /api/products/by-price?maxPrice=-1 | 200 y []; no se aplica @Positive a ese query |

Si haces el POST adicional válido, elimina también ese producto propio al finalizar. Para comparar un Content-Type no soportado (415), usar Postman con text/plain: Swagger UI guía el envío según el contrato.

## Depuración → Mejora (5 minutos)

Ejercicio docente reversible: cambiar temporalmente la descripción de DELETE para que prometa JSON, reiniciar y contrastarla con su respuesta real vacía. Explicar que una descripción no cambia el código; corregir el texto y repetir. Mantener el código final coherente.

| Síntoma | Hipótesis y comprobación |
| --- | --- |
| La aplicación no arranca | Revisar MySQL, variables y ejecución de los scripts; leer el primer error del log |
| /swagger-ui.html responde 404 | Revisar que se ejecuta sesión 06, que Maven cargó el starter webmvc-ui y que el puerto es el correcto |
| Swagger UI no carga el contrato | Abrir /v3/api-docs directamente y revisar estado HTTP y log |
| Una anotación no se resuelve | Revisar imports io.swagger.v3.oas.annotations y recargar Maven |
| Una descripción no cambia | Reiniciar la aplicación y recargar la página; la demo no tiene recarga automática |
| La documentación dice éxito, pero la petición falla | Comparar JSON real, ID/categoría y restricciones; mirar Server response |

Mejora: reemplazar descripciones vagas como «busca productos» por una explicación del criterio y del caso sin coincidencias. Continuar con los [labs](../labs/README.md) durante el tiempo sobrante.

## Tiempo de la práctica

| Actividad | Minutos |
| --- | ---: |
| Problema, contrato y documentación automática | 10 |
| Operaciones y parámetros | 15 |
| DTO y ejemplos | 10 |
| Pruebas reales del CRUD | 15 |
| Depuración y mejora | 5 |
| Margen previsto para labs | 5 |
| **Total máximo** | **60** |

La base debe estar preparada antes. No se reescribe todo el CRUD en clase: se explican los cambios sobre la sesión 05. Si surgen dificultades, el margen puede ser cero; los labs se continúan en casa.

## Reproducción y verificación

Desde esta carpeta demo, con Maven 3 y JDK 21 en PATH:

PowerShell:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/commerce_s06'
$env:DB_USERNAME = 'tu_usuario'
$env:DB_PASSWORD = 'tu_clave_local'
mvn spring-boot:run
```

Bash:

```bash
export DB_URL='jdbc:mysql://localhost:3306/commerce_s06'
export DB_USERNAME='tu_usuario'
export DB_PASSWORD='tu_clave_local'
mvn spring-boot:run
```

Un archivo .env no se carga automáticamente. Stop en IntelliJ o Ctrl+C detiene la aplicación; los datos permanecen en MySQL.

La [colección Postman](commerce-s06.postman_collection.json) se conserva como alternativa. Usar [Postman de escritorio](https://www.postman.com/downloads/) o Postman web con [Desktop Agent](https://www.postman.com/downloads/postman-agent/), para acceder al localhost de tu equipo. Swagger UI funciona directamente en el navegador contra esta misma aplicación.

| Comando desde demo | Alcance |
| --- | --- |
| mvn verify | Seis pruebas de validación MVC sin base y empaquetado |
| mvn -Pmysql-it verify | Añade ocho pruebas de CRUD y cuatro de documentación con MySQL real |

El perfil mysql-it requiere scripts y variables. Sus pruebas CRUD crean y limpian sus propios IDs; las documentales solo consultan. No editar datos en paralelo. OpenApiMySqlIT verifica operaciones, esquemas, obligatoriedad, ejemplos, estados, Location, 204 sin cuerpo y acceso HTTP a recursos de Swagger UI. ProductCrudMySqlIT conserva comprobaciones del frontend y JSON.

No se añade seguridad ni un formato global de errores en esta sesión.

Verificación realizada el 6 de diciembre de 2026: **mvn -B -ntp verify** y **mvn -o -B -ntp -Pmysql-it verify** terminaron con BUILD SUCCESS usando JDK 21 y Maven Bundled. Pasaron **18 pruebas: seis de validación, ocho de CRUD y cuatro de OpenAPI/Swagger UI**, con MySQL real. Se comprobó acceso HTTP a la interfaz, sus recursos y configuración; no se realizó una revisión visual en navegador.
