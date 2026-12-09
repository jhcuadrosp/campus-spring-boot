# Demo — Explicar y manejar errores en Commerce API

**Sesión 07.** Java 21, Spring Boot **4.1.2**, Maven Bundled (Maven 3), MySQL real y edu.jhcp.springboot.commerce. Demo independiente basada en sesión 06; mantiene DTO, validaciones, Swagger UI, filtros y tienda con la marca **@JavierCuadrosTech**. No necesita nuevas dependencias.

> El servicio detecta el problema, la excepción interrumpe la operación y el manejador global construye una respuesta comprensible.

## Antes de comenzar

1. Reutiliza **commerce_s03** de la sesión 03: esta demo no cambia sus tablas ni relaciones. Si la base ya está preparada, no necesitas volver a crearla. Para una instalación inicial, ejecuta [schema.sql](../database/schema.sql) y después [data.sql](../database/data.sql) en MySQL Workbench. Los scripts crean lo que falte y agregan datos semilla ausentes, sin borrar ni sobrescribir filas. IF NOT EXISTS no migra tablas incompatibles.
2. Abrir [pom.xml](pom.xml) como proyecto independiente en IntelliJ, con JDK 21 para proyecto, importador y runner; seleccionar **Bundled (Maven 3)**.
3. Revisa la conexión en application.properties: spring.datasource.url=jdbc:mysql://localhost:3306/commerce_s03. Puedes sobrescribir la configuración local con las variables estándar de Spring SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME y SPRING_DATASOURCE_PASSWORD en la ejecución de DemoApplication.
4. Detener otras demos en 8080 y arrancar DemoApplication.
5. Abrir [tienda](http://localhost:8080/), [Swagger UI](http://localhost:8080/swagger-ui.html) y [contrato OpenAPI](http://localhost:8080/v3/api-docs).

En esta sesión trabajarás sobre un CRUD ya implementado. Aprenderás a detectar errores, representarlos mediante excepciones y devolver respuestas que el cliente pueda comprender. Prepara MySQL manualmente antes de iniciar; no se usa H2.

Las demos mantienen proyectos Maven independientes, pero esta sesión comparte los datos de commerce_s03. Las altas, modificaciones y eliminaciones realizadas aquí serán visibles desde cualquier demo conectada a esa misma base. Trabaja con productos propios y no supongas que el catálogo conserva exactamente los valores iniciales si ya lo modificaste.

## Problema → Análisis → Diseño (5 minutos)

Un cliente necesita distinguir «corrige el precio», «el producto no existe», «primero desactiva el producto» y «ocurrió un fallo del servidor». Responder con un error técnico o con 200 para todos los casos no le ayuda a decidir qué hacer.

| Caso | Estado | Categoría del problema |
| --- | --- | --- |
| Nombre vacío o precio negativo | 400 | Entrada inválida |
| JSON mal formado, ID no numérico o query obligatorio ausente | 400 | Petición que Spring no puede procesar |
| Producto o categoría inexistente | 404 | Recurso no encontrado |
| Borrar un producto con available=true | 409 | Conflicto con el estado actual |
| Método o tipo de contenido no soportado | 405 / 415 | Protocolo HTTP |
| Fallo inesperado | 500 | Problema interno del servidor |

**Nueva regla didáctica:** antes de eliminar un producto, marcarlo como no disponible mediante PUT con available=false. Es una regla específica de esta sesión, no un comportamiento automático de Spring ni una obligación universal de los comercios electrónicos.

El JSON de éxito permanece igual. Lo que cambia es el contrato de errores y la condición para borrar.

## Antes del recorrido: ¿qué es @RestControllerAdvice?

**@RestControllerAdvice es una anotación de Spring Framework que permite definir comportamiento compartido para los controllers y escribir las respuestas directamente en el cuerpo HTTP. En esta demo la usamos para centralizar el manejo de excepciones.**

Su import es:

```java
import org.springframework.web.bind.annotation.RestControllerAdvice;
```

No pertenece a Java, Jakarta Validation, OpenAPI ni Swagger. Ya está disponible con las dependencias web de Spring de este proyecto; no necesitas agregar otra biblioteca.

### ¿Qué significa y para qué sirve?

En este contexto, **advice** significa comportamiento que se aplica de forma compartida a los controllers. Piensa en una oficina de atención de errores: los controllers reciben las peticiones y, si se propaga una excepción que puede manejarse, Spring busca el método apropiado en esa oficina.

La anotación combina dos funciones:

| Componente | Función |
| --- | --- |
| @ControllerAdvice | Permite compartir métodos de manejo entre controllers y registrar esa clase en Spring mediante el escaneo de componentes |
| @ResponseBody | Indica que los valores devueltos se escriben en el cuerpo HTTP, en lugar de interpretarse como nombres de vistas |

En nuestra API, los convertidores de Spring serializan ProblemDetail como JSON. La anotación no define por sí sola el formato del error, el mensaje ni el estado HTTP: estos se construyen en los métodos del manejador.

### ¿Cómo se aplica en esta demo?

1. **Ubica la clase:** abre [GlobalExceptionHandler.java](src/main/java/edu/jhcp/springboot/commerce/exception/GlobalExceptionHandler.java), dentro de edu.jhcp.springboot.commerce.exception. Ese paquete está bajo el de DemoApplication, por lo que Spring lo encuentra al escanear la aplicación.
2. **Identifica la anotación:** @RestControllerAdvice está sobre la clase. No necesitas repetirla en ProductController ni en CategoryController.
3. **Identifica los métodos:** @ExceptionHandler indica qué tipo de excepción atiende cada método. Por ejemplo, handleConflict recibe BusinessConflictException y construye la respuesta 409.
4. **Revisa la herencia:** esta clase extiende ResponseEntityExceptionHandler para aprovechar el manejo de errores de Spring MVC. Esa herencia es una decisión de nuestra implementación, no un requisito obligatorio para usar @RestControllerAdvice.
5. **Comprueba el recorrido:** intenta borrar un producto propio disponible. El servicio lanza BusinessConflictException; Spring invoca handleConflict y el cliente recibe el ProblemDetail con estado 409.

Fragmento de la implementación existente, con el resto de métodos omitido:

```java
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BusinessConflictException.class)
    public ProblemDetail handleConflict(BusinessConflictException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage());
    }

    // Otros handlers y el método privado problem ya están definidos en esta clase.
}
```

El método problem es un helper propio de la demo que construye el cuerpo; no viene de @RestControllerAdvice. Este fragmento muestra la relación entre las piezas y no debe copiarse como una clase completa.

### Diferencia entre las tres anotaciones

| Anotación | Dónde se coloca | Qué hace en esta aplicación |
| --- | --- | --- |
| @RestController | Sobre ProductController o CategoryController | Declara un controller que atiende rutas y escribe respuestas HTTP |
| @RestControllerAdvice | Sobre GlobalExceptionHandler | Declara la clase que comparte el manejo de errores entre controllers |
| @ExceptionHandler | Sobre un método del manejador | Indica el tipo de excepción que ese método atiende |

**No son obligatorias para que exista una API.** Elegimos @RestControllerAdvice para organizar el manejo global y evitar repetirlo en cada controller. @ExceptionHandler también puede usarse dentro de un controller para un tratamiento local; en esta demo centralizamos los casos compartidos.

Sin filtros de selección, el advice se aplica de forma general a los controllers dentro del flujo MVC. No captura errores de arranque, de cualquier hilo de Java ni problemas que ya hayan sido resueltos antes. Tampoco crea endpoints ni sustituye a @Valid.

**Comprueba lo aprendido:** ¿qué sucedería si solo agregas @RestControllerAdvice a una clase vacía? Spring podría detectarla, pero no habrías definido un tratamiento personalizado. Para atender una excepción necesitas un método adecuado o el manejo heredado de una clase base.

## Recorrido de aprendizaje: archivos y resultados

Abre los archivos en este orden. En cada paso identifica el cambio respecto a la sesión 06, comprende el concepto aplicado y realiza la comprobación indicada.

| Paso | Archivo | Qué aprenderás | Cómo comprobarlo |
| --- | --- | --- | --- |
| 1 | [ResourceNotFoundException.java](src/main/java/edu/jhcp/springboot/commerce/exception/ResourceNotFoundException.java) y [BusinessConflictException.java](src/main/java/edu/jhcp/springboot/commerce/exception/BusinessConflictException.java) | Excepción propia, RuntimeException, extends y super | No tienen anotaciones de Spring ni códigos HTTP |
| 2 | [ProductService.java](src/main/java/edu/jhcp/springboot/commerce/service/ProductService.java) | throw, orElseThrow, propagación y regla previa al DELETE | Un conflicto impide ejecutar repository.delete |
| 3 | [GlobalExceptionHandler.java](src/main/java/edu/jhcp/springboot/commerce/exception/GlobalExceptionHandler.java) | @RestControllerAdvice, @ExceptionHandler, clase base y @Override | Un lugar central traduce errores a HTTP |
| 4 | [ValidationProblemDetail.java](src/main/java/edu/jhcp/springboot/commerce/dto/ValidationProblemDetail.java) | Heredar ProblemDetail y agregar errors | Un POST inválido devuelve mensajes por campo |
| 5 | [ProductController.java](src/main/java/edu/jhcp/springboot/commerce/controller/ProductController.java) y [CategoryController.java](src/main/java/edu/jhcp/springboot/commerce/controller/CategoryController.java) | Documentar el contrato de error y el 409 donde corresponde | Swagger muestra application/problem+json |
| 6 | [application.properties](src/main/resources/application.properties) | Propiedades documentales y protección de respuestas de fallback | Documentación acotada y ausencia de detalles internos |
| 7 | [app.js](src/main/resources/static/js/app.js) | Leer detail, errors e instance en el cliente | Mensaje del 409 al intentar borrar desde la tienda |
| 8 | [GlobalExceptionHandlerTest.java](src/test/java/edu/jhcp/springboot/commerce/GlobalExceptionHandlerTest.java) | Fallo simulado con Mockito y respuesta real de MVC | 500 seguro sin crear un endpoint que falle |
| 9 | [ProductCrudMySqlIT.java](src/test/java/edu/jhcp/springboot/commerce/ProductCrudMySqlIT.java) y [OpenApiMySqlIT.java](src/test/java/edu/jhcp/springboot/commerce/OpenApiMySqlIT.java) | Integración, datos conservados y contrato documentado | Conflicto, corrección, borrado y esquemas |

### Paso a paso de lo implementado

La demo 07 ya contiene los cambios: no necesitas crear de nuevo sus clases. Sigue estos pasos para estudiar cómo se implementaron. Si quieres reproducirlos, utiliza una copia de trabajo de la base de sesión 06 sin modificar esa sesión ni crear otro repositorio:

1. **Prepara y ejecuta la demo con commerce_s03.** Revisa el pom: no se agregó una biblioteca para manejar excepciones. Aprenderás a reconocer las capacidades que Spring ya proporciona. Comprueba que la aplicación arranca y consulta productos.
2. **Lee las dos excepciones de exception/.** ResourceNotFoundException y BusinessConflictException extienden RuntimeException y reciben un mensaje en su constructor. Aprenderás a representar problemas distintos con tipos Java propios.
3. **Revisa los cambios de ProductService.** Las búsquedas lanzan ResourceNotFoundException y delete comprueba available antes de borrar. Aprenderás cómo throw interrumpe una operación. Comprueba que un producto disponible recibe 409 y permanece almacenado.
4. **Examina ValidationProblemDetail en dto/.** Hereda los campos de ProblemDetail y agrega errors y su getter. Aprenderás a extender una respuesta estándar con mensajes por campo. Localiza errors en un POST inválido.
5. **Recorre GlobalExceptionHandler en exception/.** Identifica @RestControllerAdvice, la clase base, los métodos @ExceptionHandler y los métodos sobrescritos. Aprenderás cómo Spring selecciona un tratamiento y construye la respuesta. Sigue un 404 con un breakpoint.
6. **Compara los controllers con Swagger UI.** Revisa application/problem+json, los esquemas y el 409 de DELETE. Aprenderás a distinguir la documentación de la implementación: la anotación describe y el handler responde.
7. **Revisa application.properties.** Identifica la base, las rutas de springdoc y las propiedades de errores de respaldo. Aprenderás qué controla cada configuración. Comprueba que la tienda y la documentación siguen disponibles en sus rutas.
8. **Sigue la función api de app.js.** Localiza la lectura de detail/errors/instance, el mensaje alternativo y el Error que recibe el formulario o diálogo. Aprenderás cómo presentar un fallo HTTP al usuario sin cerrar el formulario por error.
9. **Ejecuta la colección y las pruebas.** Comprueba 409 antes de desactivar, 204 después, errores por campo y datos conservados ante un PUT rechazado. Aprenderás a verificar el estado, el cuerpo y el efecto real de una petición.
10. **Observa la petición de extremo a extremo.** Sigue la [guía de Network, Console y depuración](#seguir-una-petición-en-el-código-network-y-console). Aprenderás a relacionar la acción del navegador con el método Java, la respuesta y el mensaje visible.

Las secciones siguientes desarrollan estos pasos. Prepara la base antes del bloque práctico de 60 minutos y utiliza el proyecto existente para concentrarte en los cambios.

## 1. Excepciones y regla de negocio (10 minutos)

Al terminar este paso podrás identificar dónde se lanza una excepción y explicar por qué las instrucciones posteriores no se ejecutan.

### ¿Qué es una excepción?

Es un objeto Java que representa una situación que interrumpe el flujo normal. Lanzarla no significa automáticamente responder con cierto HTTP: alguien debe traducir esa situación a una respuesta.

- **RuntimeException:** clase de Java para excepciones no comprobadas. El compilador no obliga a capturarlas ni a declararlas con throws. Eso no significa que deban ignorarse.
- **extends:** declara herencia; nuestra excepción es un tipo especializado de RuntimeException.
- **super(message):** llama al constructor de la clase padre y conserva el mensaje.
- **throw:** lanza un objeto excepción e interrumpe la ejecución normal del método.
- **throws:** declara en la firma que un método puede propagar excepciones; no lanza ninguna. En nuestras excepciones no comprobadas no es obligatorio escribirlo.
- **try/catch:** permite capturar una excepción. No lo repetimos en cada controller porque centralizaremos su tratamiento.

Fragmento de ResourceNotFoundException:

```java
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
```

La excepción no necesita @Component, @Service ni @ResponseStatus. Es un objeto que creamos cuando ocurre el problema. El mensaje que pasamos es texto de negocio controlado por nosotros.

### ¿Dónde se lanza?

En ProductService, findEntity y findCategory utilizan Optional.orElseThrow: si el repositorio no encuentra el registro, la expresión lambda construye una ResourceNotFoundException. Optional representa un resultado que puede estar presente o ausente; la lambda se ejecuta cuando está ausente.

En delete:

```java
if (product.isAvailable()) {
    throw new BusinessConflictException(
            "Antes de eliminar el producto, cambia available a false mediante PUT.");
}
productRepository.delete(product);
```

**Comprueba tu comprensión:** si available es true, ¿se ejecuta delete del repositorio? Predice el resultado y recorre el método con el depurador. Verás que throw interrumpe el flujo y la excepción se propaga hacia el llamador.

Antes, el servicio construía ResponseStatusException con un estado HTTP. Ahora expresa el problema con una excepción propia; el manejador decide cómo representarlo en HTTP. El controller sigue delegando sin bloques try/catch repetidos.

### ResourceNotFoundException: cómo se implementó el recurso inexistente

**Qué aprenderás:** conectar la clase que representa el problema con el lugar que lo detecta y con la respuesta que recibe el cliente.

1. **Definición de la clase:** abre [exception/ResourceNotFoundException.java](src/main/java/edu/jhcp/springboot/commerce/exception/ResourceNotFoundException.java). Esta clase fue creada en el proyecto, dentro del paquete edu.jhcp.springboot.commerce.exception. Extiende RuntimeException y su constructor conserva el mensaje con super(message).
2. **Creación del objeto y lanzamiento:** abre [ProductService.java](src/main/java/edu/jhcp/springboot/commerce/service/ProductService.java). En findEntity, el repositorio busca el producto y orElseThrow crea y lanza la excepción cuando no existe. findCategory hace lo mismo con la categoría.
3. **Operaciones afectadas:** findById, update y delete necesitan un producto existente; create y update necesitan una categoría existente. No se lanza esta excepción cuando un filtro devuelve una lista vacía.
4. **Control personalizado:** en [GlobalExceptionHandler.java](src/main/java/edu/jhcp/springboot/commerce/exception/GlobalExceptionHandler.java), handleNotFound tiene @ExceptionHandler(ResourceNotFoundException.class). Recibe la excepción y devuelve problem(HttpStatus.NOT_FOUND, exception.getMessage()).
5. **Resultado observable:** HTTP 404 y un ProblemDetail con el mensaje «Producto no encontrado» o «Categoría no encontrada». El mensaje se publica porque lo definimos nosotros; no proviene de una excepción técnica de la base de datos.

Fragmento real de findEntity:

```java
return productRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));
```

El archivo define el tipo de excepción; **new crea el objeto cuando ocurre el problema**. No se crea un objeto de esta excepción para cada petición correcta.

**Compruébalo:** consulta un ID numérico que hayas confirmado inexistente. Coloca breakpoints en findEntity y handleNotFound. Para el caso de categoría, envía un POST válido con un categoryId positivo inexistente: un body inválido se rechaza con 400 antes de llegar al servicio.

### BusinessConflictException: cómo se implementó la regla de borrado

**Qué aprenderás:** diferenciar «el recurso no existe» de «existe, pero su estado no permite esta operación».

1. **Definición de la clase:** abre [exception/BusinessConflictException.java](src/main/java/edu/jhcp/springboot/commerce/exception/BusinessConflictException.java). Es la segunda excepción creada en el proyecto; extiende RuntimeException y recibe un mensaje de negocio.
2. **Detección y lanzamiento:** en ProductService.delete se obtiene primero el producto. Si product.isAvailable() es true, se crea la excepción con new y se lanza con throw. repository.delete solo se ejecuta si se supera esa condición.
3. **Control personalizado:** handleConflict, en GlobalExceptionHandler, recibe BusinessConflictException mediante @ExceptionHandler y la traduce a HttpStatus.CONFLICT.
4. **Resultado observable:** HTTP 409 y un mensaje que indica cambiar available a false mediante PUT. El producto permanece en la base.

El método de control ya implementado es:

```java
@ExceptionHandler(BusinessConflictException.class)
public ProblemDetail handleConflict(BusinessConflictException exception) {
    return problem(HttpStatus.CONFLICT, exception.getMessage());
}
```

**Compruébalo:** crea un producto propio disponible, intenta borrarlo, desactívalo con PUT y repite DELETE. Debes observar 409 y luego 204. Si el ID no existe, el flujo falla primero en findEntity y responde 404, antes de comprobar available.

### Qué piezas necesitas para una excepción personalizada

Las dos implementaciones anteriores siguen la misma secuencia:

| Pieza | Dónde se implementó | Para qué sirve |
| --- | --- | --- |
| Tipo de excepción | Una clase en exception/ que extiende RuntimeException | Dar un nombre al problema |
| Condición y lanzamiento | Un método de ProductService | Detectar cuándo ocurre y detener la operación |
| Traducción a HTTP | Un método de GlobalExceptionHandler con @ExceptionHandler | Elegir el estado y construir la respuesta |
| Descripción y comprobación | Anotaciones del controller y pruebas | Publicar el contrato y verificar el comportamiento |

Crear únicamente la clase no define una respuesta 404 o 409. Tampoco basta con documentar ese código en Swagger: el handler debe implementarlo. GlobalExceptionHandler es una clase de control; ProblemDetail y ValidationProblemDetail son cuerpos de respuesta, **no excepciones que debas lanzar**.

### Propagación y transacciones

```text
Petición → controller → servicio → repositorio
                          ↓ problema
                    lanza excepción
                          ↓ se propaga fuera del servicio y controller
                manejador global de Spring MVC
                          ↓
                 estado HTTP + ProblemDetail
```

@Transactional ya se conocía: por defecto, una RuntimeException que sale del método transaccional provoca rollback. En el conflicto de borrado todavía no se ha enviado DELETE; impedir la operación no exige haber cambiado datos primero. No capturar la excepción dentro del servicio para fingir éxito.

## 2. Manejador global y ProblemDetail (15 minutos)

Al terminar este paso podrás seguir una excepción hasta su handler e interpretar los campos de la respuesta HTTP.

### @RestControllerAdvice

Pertenece a Spring MVC. Registra una clase con comportamiento transversal para controllers; combina @ControllerAdvice con @ResponseBody. Este último indica que los valores devueltos se escriben en el cuerpo de la respuesta, en lugar de interpretarse como nombres de vistas.

En nuestra demo el advice no está restringido a un controller: maneja los errores del flujo MVC que le corresponden. No es un endpoint y no captura cualquier fallo del proceso Java, como un error de arranque o de un hilo independiente.

Puedes pensar en el advice como una oficina de atención de errores compartida por los controllers: centraliza las respuestas para evitar repetir su construcción en cada uno.

### @ExceptionHandler

También pertenece a Spring MVC. Se coloca sobre un método del advice e indica qué tipo de excepción atiende.

```java
@ExceptionHandler(ResourceNotFoundException.class)
public ProblemDetail handleNotFound(ResourceNotFoundException exception) {
    return problem(HttpStatus.NOT_FOUND, exception.getMessage());
}
```

ResourceNotFoundException.class es la referencia al tipo Java que Spring debe reconocer, no una instancia. Spring entrega la excepción al parámetro del método. La función privada problem construye el cuerpo; no es una función especial de Spring.

BusinessConflictException tiene su handler para 409. El handler de Exception actúa como respaldo para fallos no cubiertos por un tratamiento más específico. No convierte todos los errores en 500: los casos reconocidos por sus handlers y por la clase base conservan su estado.

### ResponseEntityExceptionHandler y @Override

ResponseEntityExceptionHandler es una clase de Spring que ya conoce excepciones habituales de MVC. La extendemos para reutilizar ese despacho y los encabezados HTTP.

**Sí: handleMethodArgumentNotValid y handleExceptionInternal son métodos heredados de ResponseEntityExceptionHandler.** Nuestra clase sobrescribe su implementación para personalizar las respuestas.

La herencia evita que registremos y resolvamos desde cero cada excepción del framework. No es obligatoria para crear un advice: la utilizamos porque necesitamos adaptar tanto errores propios como errores estándar de Spring MVC.

| Método en GlobalExceptionHandler | ¿Sobrescribe un método del padre? | Mecanismo utilizado | Responsabilidad |
| --- | --- | --- | --- |
| handleMethodArgumentNotValid | Sí | @Override | Crear errors con los mensajes de validación del DTO |
| handleExceptionInternal | Sí | @Override | Adaptar el cuerpo de otros errores MVC manteniendo estado y headers |
| handleNotFound | No; es propio | @ExceptionHandler(ResourceNotFoundException.class) | Traducir el recurso de negocio inexistente a 404 |
| handleConflict | No; es propio | @ExceptionHandler(BusinessConflictException.class) | Traducir el conflicto de negocio a 409 |
| handleUnexpected | No; es propio | @ExceptionHandler(Exception.class) | Responder con un 500 seguro ante una excepción sin tratamiento más específico |
| problem | No; es un helper privado | Llamada Java normal | Construir los campos comunes de ProblemDetail |

**@Override y @ExceptionHandler no son equivalentes.** @Override pertenece a Java y comprueba una relación de herencia. @ExceptionHandler pertenece a Spring MVC y asocia un tipo de excepción con un método que puede resolverla.

La clase padre ya incluye un método handleException con @ExceptionHandler para las excepciones MVC que soporta. Ese método distribuye el tratamiento hacia métodos especializados, como handleMethodArgumentNotValid. Como lo sobrescribimos, Java ejecuta nuestra versión. Por eso no añadimos un segundo @ExceptionHandler para esa misma excepción.

**@Override pertenece a Java:** pide al compilador comprobar que estamos sobrescribiendo un método heredado. No registra por sí misma un handler.

En GlobalExceptionHandler sobrescribimos:

- **handleMethodArgumentNotValid:** agrega mensajes por campo cuando falla @Valid.
- **handleExceptionInternal:** prepara un cuerpo seguro para otros errores MVC, manteniendo su estado y encabezados.

No añadimos otro @ExceptionHandler a esos métodos: la clase base ya tiene el mecanismo que reconoce esas excepciones. super.handleExceptionInternal(...) llama a la implementación heredada; evita volver a invocar nuestro propio método.

Sus parámetros representan la excepción, cuerpo, encabezados, estado y contexto de la petición. HttpStatus contiene constantes como NOT_FOUND; HttpStatusCode representa el código de estado; HttpHeaders conserva encabezados como Allow; WebRequest permite trabajar con el contexto web.

La respuesta 405 debe conservar Allow para indicar métodos permitidos. Un handler genérico que devolviera 500 para todo perdería ese significado.

### Tres recorridos diferentes dentro del mismo manejador

```text
BusinessConflictException lanzada en el servicio
  → handleConflict, registrado con @ExceptionHandler
  → problem(409, mensaje) → respuesta

MethodArgumentNotValidException producida por Spring MVC
  → mecanismo heredado de ResponseEntityExceptionHandler
  → nuestra versión de handleMethodArgumentNotValid
  → ValidationProblemDetail con errors
  → super.handleExceptionInternal → respuesta

HttpMessageNotReadableException producida al leer el JSON
  → mecanismo heredado de ResponseEntityExceptionHandler
  → tratamiento especializado heredado para JSON ilegible
  → nuestra versión de handleExceptionInternal
  → ProblemDetail seguro
  → super.handleExceptionInternal → respuesta
```

**No todos los errores pasan por nuestra versión de handleExceptionInternal.** Los handlers propios retornan directamente el resultado de problem. El de validación llama explícitamente a super.handleExceptionInternal, es decir, al método del padre; así conserva el cuerpo con errors que acaba de construir.

El nombre handleExceptionInternal no significa «manejar solamente errores 500». Es un punto interno de procesamiento de la clase base y puede recibir estados 400, 404, 405, 406, 415 o del servidor.

### Cómo leer handleExceptionInternal paso a paso

Abre el método en GlobalExceptionHandler y sigue este orden:

1. **Recibe el contexto.** exception es el objeto que falló; body es el cuerpo propuesto por el tratamiento heredado; headers son los encabezados; status es el estado ya determinado por ese tratamiento; request representa la petición.
2. **Selecciona un mensaje general por estado.** El switch usa status.value(). No crea excepciones ni decide qué método las captura: el error ya llegó a este método.
3. **Afina el mensaje por tipo de excepción.** Las condiciones instanceof reconocen tres casos concretos y sustituyen detail por una explicación más útil.
4. **Crea safeBody.** El helper problem recibe el mismo status y el detalle seguro. En esta implementación se reemplaza el body recibido para no publicar detalles técnicos.
5. **Registra los errores del servidor.** Si status.is5xxServerError() es true, escribe la excepción y la referencia instance en el log. Un 400 no entra en esta rama.
6. **Delega la respuesta final al padre.** super.handleExceptionInternal recibe safeBody, los headers y el status conservados. No vuelve a ejecutar nuestro override ni genera un bucle.

Las tres comprobaciones por tipo son:

| Condición del método | Qué reconoce | Ejemplo | Resultado habitual |
| --- | --- | --- | --- |
| exception instanceof HttpMessageNotReadableException | No se pudo leer o convertir el JSON del body | POST con JSON incompleto | 400 y detalle sobre el JSON |
| exception instanceof TypeMismatchException | No se pudo convertir un parámetro de ruta o query | GET /api/products/abc | 400 y detalle sobre el tipo |
| exception instanceof MissingServletRequestParameterException | Falta un query obligatorio | GET /api/products/by-price sin maxPrice | 400 y detalle de parámetro ausente |

El resto de los casos utiliza el mensaje del switch, salvo que tenga un tratamiento diferente antes de llegar aquí:

| Rama por estado | Ejemplo de excepción que puede llegar mediante la clase base | Qué conserva o adapta |
| --- | --- | --- |
| 400 | Otro error de petición MVC tratado como 400 | Mensaje general de entrada inválida |
| 404 | NoResourceFoundException o NoHandlerFoundException | Mensaje de recurso o ruta no encontrado |
| 405 | HttpRequestMethodNotSupportedException | Mensaje de método no permitido y encabezado Allow |
| 406 | HttpMediaTypeNotAcceptableException | Mensaje sobre el formato de respuesta solicitado |
| 415 | HttpMediaTypeNotSupportedException | Mensaje sobre el formato del cuerpo enviado |
| default con 5xx | Por ejemplo, HttpMessageNotWritableException al escribir una respuesta | Mensaje público seguro y registro técnico en logs |
| default con otro estado | Otro caso cubierto por el tratamiento heredado | Estado original y mensaje general seguro |

El estado no identifica de forma única una excepción: varias clases pueden producir 400. Además, un 404 de ResourceNotFoundException de nuestro negocio utiliza handleNotFound, no esta rama heredada para rutas o recursos MVC.

### Cómo funciona @ExceptionHandler(Exception.class)

Es nuestro respaldo para excepciones del flujo MVC que no tengan un tratamiento más específico aplicable. No se ejecuta después de todos los demás handlers ni recibe todas sus respuestas.

En esta clase, ResourceNotFoundException y BusinessConflictException tienen métodos específicos. Las excepciones MVC conocidas tienen el mecanismo heredado. Una IllegalStateException inesperada, como la simulada en la prueba, llega a handleUnexpected y recibe 500.

El orden de escritura de estos métodos en el archivo no establece esa prioridad. Tampoco se interceptan automáticamente todos los fallos del proceso: una excepción de arranque o de un hilo independiente no queda cubierta por este advice.

### ¿Qué es ProblemDetail?

Es una clase de Spring que representa el formato de errores HTTP definido por **RFC 9457**, un estándar que permite a distintos clientes interpretar una estructura común. Es una respuesta, no una excepción.

| Campo | Significado y uso en esta demo |
| --- | --- |
| type | URI que identifica el tipo de problema; conservamos about:blank para usar el significado general del estado HTTP |
| title | Título legible, como «Recurso no encontrado» |
| status | Código HTTP numérico; debe coincidir con el estado real de la respuesta |
| detail | Explicación de esta situación y, cuando aplica, cómo corregirla |
| instance | Referencia de esta ocurrencia; generamos una URN con UUID |

El tipo de contenido es **application/problem+json**: sigue siendo JSON, pero identifica el formato de problema. Los éxitos siguen usando el contrato anterior.

Ejemplo ilustrativo de 404:

```json
{
  "type": "about:blank",
  "title": "Recurso no encontrado",
  "status": 404,
  "detail": "Producto no encontrado",
  "instance": "urn:uuid:9c208b79-065d-4a0a-bf36-291a6e33bd0f"
}
```

#### URI, URL y URN: identificar no siempre significa abrir una página

**URI** significa *Uniform Resource Identifier*, o identificador uniforme de recursos. Es una cadena de texto que identifica algo, por ejemplo un producto, un tipo de problema o una ocurrencia concreta de un error.

Una **URL** es una URI que indica cómo localizar un recurso. Una **URN** es una URI que lo identifica mediante un nombre. Por eso no todas las URI son direcciones web que puedas abrir en el navegador.

| Ejemplo | Qué representa |
| --- | --- |
| http://localhost:8080/api/products/10 | Una URL y, por tanto, una URI: indica dónde solicitar el producto 10; ese producto puede existir o no |
| about:blank | La URI usada en nuestro type: dentro de Problem Details indica que utilizamos el significado general del estado HTTP |
| urn:uuid:9c208b79-065d-4a0a-bf36-291a6e33bd0f | Una URN que identifica una ocurrencia del error mediante un UUID; no proporciona una dirección para consultarla |

**UUID** significa *Universally Unique Identifier*, identificador universalmente único. En nuestra demo generamos uno nuevo para cada cuerpo de error y le anteponemos urn:uuid: para formar su URI.

En ProblemDetail, **type identifica la clase de problema e instance identifica una ocurrencia concreta**. Si consultas dos veces un producto inexistente, ambas respuestas pueden tener type=about:blank y status=404, pero nuestra implementación genera un instance diferente para cada una. No es obligatorio que instance sea la ruta de la petición. En esta demo no es un endpoint nuevo ni una URL para descargar el error.

#### ¿Qué hace URI.create en el código?

La clase **java.net.URI pertenece a Java**, mientras que **org.springframework.http.ProblemDetail pertenece a Spring**. En el método problem de GlobalExceptionHandler se utilizan juntas:

```java
body.setType(URI.create("about:blank"));
body.setInstance(URI.create("urn:uuid:" + UUID.randomUUID()));
```

URI.create convierte el texto en un objeto URI y comprueba su sintaxis. No abre el navegador, no hace una petición HTTP y no comprueba que el recurso exista. UUID.randomUUID() genera el identificador; setInstance lo asigna al cuerpo de error. Al serializar la respuesta, el cliente recibe las URI como cadenas de texto en el JSON.

**Comprueba lo aprendido:** ¿puedes pegar el instance de nuestra respuesta en el navegador para consultar el error? No: identifica la ocurrencia, pero no hemos creado una ruta para consultarla. En los fallos inesperados 500, el manejador registra esa misma referencia en los logs para ayudar a localizar el detalle técnico.

ProblemDetail.forStatusAndDetail(...) crea el cuerpo con estado y detalle; setType fija explícitamente about:blank y setTitle y setInstance completan sus datos. En el helper usamos una expresión switch de Java para seleccionar el título según el estado.

Fuente técnica: [respuestas de error en Spring MVC](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html).

## 3. Validación por campo y errores de entrada (10 minutos)

Al terminar este paso distinguirás un fallo de validación del DTO de una petición que Spring no puede convertir, y sabrás localizar los mensajes de cada campo.

### MethodArgumentNotValidException

Cuando @Valid detecta restricciones incumplidas en ProductRequest, Spring MVC produce esta excepción antes de ejecutar el método del controller. @Valid y las restricciones pertenecen a Jakarta Validation; Spring MVC integra su ejecución y Hibernate Validator implementa la validación.

getBindingResult().getFieldErrors() permite recorrer los errores asociados a campos. Cada error aporta el nombre del campo y su mensaje. No publicamos el valor rechazado ni los datos internos del validador.

**Origen:** esta clase pertenece a Spring (org.springframework.web.bind.MethodArgumentNotValidException). No creamos un archivo con ese nombre ni escribimos new MethodArgumentNotValidException en el servicio.

**Dónde se provoca en esta aplicación:** ProductRequest declara restricciones como @NotBlank y @DecimalMin; los parámetros de create y update en ProductController están marcados con @Valid @RequestBody. Spring construye el DTO, lo valida y lanza la excepción si incumple restricciones.

**Qué implementamos para controlarla:** GlobalExceptionHandler sobrescribe handleMethodArgumentNotValid con @Override. Recorre los errores, agrupa los mensajes por campo, construye ValidationProblemDetail y utiliza super.handleExceptionInternal para responder conservando estado y encabezados. Esta llamada a super evita pasar por nuestro tratamiento genérico y perder el mapa errors.

**Cómo comprobarlo:** enviar un JSON bien formado con name vacío y price negativo. Esperar 400 con errors.name y errors.price. El breakpoint del handler se activa antes de ejecutar el cuerpo del método create del controller.

### ValidationProblemDetail: extender el cuerpo estándar

**ValidationProblemDetail extiende ProblemDetail porque necesitamos conservar la estructura estándar del error y añadir los mensajes de validación de cada campo.** No necesitamos declarar de nuevo type, title, status, detail e instance.

Abre [ValidationProblemDetail.java](src/main/java/edu/jhcp/springboot/commerce/dto/ValidationProblemDetail.java) e identifica estas responsabilidades:

| Elemento | Procedencia y responsabilidad |
| --- | --- |
| ProblemDetail | Clase de Spring Framework, en org.springframework.http. Representa los campos del formato Problem Details de RFC 9457 |
| ValidationProblemDetail | Clase propia de Commerce API, en el paquete dto. Especializa esa representación para los fallos de validación |
| extends ProblemDetail | Herencia de Java: ValidationProblemDetail es también un ProblemDetail y reutiliza sus propiedades y métodos |
| errors | Propiedad adicional propia de la aplicación, que relaciona cada campo inválido con sus mensajes |

El estándar describe el formato de intercambio; **ProblemDetail es la clase Java que Spring proporciona para representarlo**. La herencia reutiliza esa representación, pero el manejador sigue siendo responsable de asignar valores adecuados y devolver un estado HTTP coherente con status.

#### ¿Qué hace el constructor?

Este fragmento ya está implementado en la clase:

```java
public ValidationProblemDetail(ProblemDetail problem, Map<String, List<String>> errors) {
    super(problem);
    this.errors = errors;
}
```

1. **problem:** recibe el cuerpo base que GlobalExceptionHandler ya preparó con estado 400, título, detalle, tipo e identificador de ocurrencia.
2. **super(problem):** llama al constructor de copia de ProblemDetail e inicializa la parte heredada con esos datos. No guarda un objeto anidado llamado problem en la respuesta ni vuelve a generar el UUID.
3. **this.errors = errors:** asigna los mensajes por campo a la propiedad adicional de nuestra clase.
4. **getErrors():** permite que la serialización incluya errors junto a los campos heredados, en el mismo objeto JSON. @Schema documenta esa propiedad en OpenAPI; no ejecuta la validación ni produce los mensajes.

**Esta clase no es una excepción y no valida el DTO.** Representa el cuerpo de respuesta. Spring MVC produce MethodArgumentNotValidException cuando falla la validación; handleMethodArgumentNotValid recoge sus mensajes y construye ValidationProblemDetail para enviarlos al cliente.

#### ¿Es obligatorio crear una subclase?

No. ProblemDetail ya permite añadir propiedades de extensión mediante setProperty. En esta demo elegimos una clase propia para declarar explícitamente el tipo de errors y facilitar su lectura y documentación en OpenAPI. Los errores 404 y 409 siguen utilizando ProblemDetail directamente porque no necesitan mensajes de validación por campo.

RFC 9457 admite miembros adicionales: errors es una extensión definida por nuestra API, no un campo estándar obligatorio. Extendemos el cuerpo sin reemplazar sus campos comunes. Consulta [RFC 9457, miembros de extensión](https://www.rfc-editor.org/rfc/rfc9457.html#section-3.2).

**Idea clave:** ProblemDetail aporta la estructura común del error; ValidationProblemDetail la reutiliza y añade qué campos debes corregir.

El tipo **Map<String, List<String>>** significa: cada nombre de campo se asocia a una lista de mensajes. Un mismo campo puede fallar más de una restricción.

En el handler, LinkedHashMap conserva el orden de inserción y ArrayList acumula los mensajes. computeIfAbsent crea la lista si el campo aún no está en el mapa; luego add incorpora el mensaje. No hay que asumir un orden fijo de los errores del validador.

Ejemplo de POST con nombre vacío y precio negativo:

```json
{
  "type": "about:blank",
  "title": "Petición inválida",
  "status": 400,
  "detail": "Revisa los campos indicados en errors.",
  "instance": "urn:uuid:9c208b79-065d-4a0a-bf36-291a6e33bd0f",
  "errors": {
    "name": ["El nombre es obligatorio"],
    "price": ["El precio no puede ser negativo"]
  }
}
```

El UUID es ilustrativo; cada respuesta recibe uno nuevo. errors es una extensión de nuestra aplicación, no un campo obligatorio de RFC 9457. Solo lo agregamos cuando hay errores de validación por campo; un JSON mal formado no permite validar esos campos y no lo incluye.

### Errores que ocurren antes de la lógica de negocio

| Tipo reconocido | Cuándo ocurre | Tratamiento |
| --- | --- | --- |
| HttpMessageNotReadableException | JSON incompleto, sintaxis inválida o tipo de dato incompatible en el cuerpo | 400 con mensaje seguro sobre el JSON |
| TypeMismatchException | ID o query que no puede convertirse al tipo Java esperado | 400 con explicación del tipo inválido |
| MissingServletRequestParameterException | Falta maxPrice obligatorio | 400 indicando que falta un parámetro |
| HttpRequestMethodNotSupportedException | Se usa PATCH, que no implementamos | La clase base conserva 405 y Allow |
| HttpMediaTypeNotSupportedException | Se envía text/plain donde se necesita JSON | La clase base conserva 415 |

instanceof permite reconocer el tipo concreto de la excepción dentro del tratamiento común. Los mensajes técnicos de Spring no se copian directamente al cliente: pueden contener nombres de clases, valores recibidos u otros detalles internos.

### Origen e implementación del control de cada error MVC

Las excepciones de esta sección **ya existen en Spring**. No debes crear sus clases. Lo que personalizamos es su respuesta dentro de GlobalExceptionHandler. ResponseEntityExceptionHandler identifica el error y conserva su estado; nuestro handleExceptionInternal adapta el cuerpo.

| Excepción y origen | Dónde se genera en el flujo | Qué implementamos | Cómo comprobarla |
| --- | --- | --- | --- |
| HttpMessageNotReadableException — org.springframework.http.converter | Al leer el body antes de construir correctamente ProductRequest | Una rama instanceof en handleExceptionInternal devuelve un detalle seguro sobre JSON inválido y mantiene 400 | POST con Content-Type application/json y cuerpo incompleto, por ejemplo `{"name":` |
| TypeMismatchException — org.springframework.beans; en parámetros MVC puede llegar como MethodArgumentTypeMismatchException, una subclase | Al convertir un @PathVariable o @RequestParam al tipo Java | Una rama instanceof TypeMismatchException devuelve un detalle de tipo inválido y mantiene 400 | GET /api/products/abc o /api/products/by-price?maxPrice=texto |
| MissingServletRequestParameterException — org.springframework.web.bind | Al resolver un @RequestParam obligatorio que no llegó | Una rama instanceof devuelve un detalle de parámetro ausente y mantiene 400 | GET /api/products/by-price sin maxPrice |
| HttpRequestMethodNotSupportedException — org.springframework.web | Al resolver una ruta existente con un método no permitido | Se reutiliza el despacho de la clase base; el case 405 del switch personaliza el texto y se conservan los headers | PATCH /api/products/1: 405 y encabezado Allow; no se ejecuta una actualización |
| HttpMediaTypeNotSupportedException — org.springframework.web | Al buscar cómo leer un body cuyo Content-Type no tiene un convertidor adecuado | Se reutiliza la clase base; el case 415 del switch explica que se envíe JSON | POST /api/products con Content-Type text/plain y cuerpo de texto: 415 |

Para observar la diferencia entre los dos primeros casos: un JSON mal formado no permite construir el DTO; un ID como abc no se puede convertir a Long. Ninguno requiere lanzar una excepción propia en ProductService.

### Otros errores cubiertos por la clase base

El handler también prepara respuestas seguras para otros errores MVC mediante el estado recibido. Estos casos reutilizan el soporte de Spring; no implican que hayamos creado una excepción o un método @ExceptionHandler para cada uno.

- **NoResourceFoundException / NoHandlerFoundException:** pertenecen a Spring MVC y representan recursos estáticos o rutas no encontrados, según cómo se resuelva la petición. Llegan al tratamiento heredado de 404 y al case 404 de handleExceptionInternal. Son distintos de ResourceNotFoundException: esa excepción propia significa que falta un registro de negocio dentro de una ruta válida. Para explorar la diferencia, compara una ruta inexistente con /api/products/ID_NUMÉRICO_INEXISTENTE.
- **HttpMediaTypeNotAcceptableException:** pertenece a Spring y se relaciona con un formato de respuesta solicitado mediante Accept que la aplicación no puede producir. El case 406 selecciona un mensaje seguro. No es lo mismo que 415: Accept pide el formato de salida y Content-Type describe el cuerpo enviado. La representación final depende de la negociación de contenido; no asumas que un cliente que rechaza JSON recibirá siempre un cuerpo JSON.
- **HttpMessageNotWritableException:** pertenece a org.springframework.http.converter y puede ocurrir al escribir una respuesta. La clase base lo trata como un error del servidor; nuestro código prepara un mensaje seguro y registra el fallo si el estado es 5xx. Si la respuesta ya fue enviada o el cliente se desconectó, no se puede garantizar reemplazarla por otro cuerpo.

Los casos principales 400/404/405/409/415 y el respaldo de 500 tienen pruebas específicas en la demo. Los ejemplos adicionales anteriores explican el alcance heredado; no se añaden rutas artificiales ni se afirma haber probado todos los posibles errores de Spring.

### IllegalStateException y el respaldo para fallos inesperados

**Origen:** IllegalStateException y Exception pertenecen a Java (java.lang). No se crearon como clases del proyecto. Exception es el tipo general que recibe handleUnexpected; IllegalStateException es el tipo concreto usado para simular un fallo.

**Dónde se crea el fallo de ejemplo:** en [GlobalExceptionHandlerTest.java](src/test/java/edu/jhcp/springboot/commerce/GlobalExceptionHandlerTest.java), el método hidesUnexpectedFailureAndAssignsAnOccurrenceReference configura el servicio simulado con thenThrow(new IllegalStateException(...)). La excepción no se lanza desde un endpoint especial ni se incorpora como una regla del CRUD.

**Qué se implementó:** @ExceptionHandler(Exception.class) en handleUnexpected prepara un ProblemDetail con estado 500 y detalle genérico. Registra la excepción completa en el log junto con instance; no usa exception.getMessage() como mensaje público. Los errores de MVC con tratamiento específico siguen el recorrido de la clase base, no se convierten indiscriminadamente en 500.

**Cómo comprobarlo:** ejecuta esa prueba y revisa que el detalle técnico aparezca en el log pero no en el JSON. La prueba valida status=500, instance y ausencia del mensaje interno.

En [ProductCrudMySqlIT.java](src/test/java/edu/jhcp/springboot/commerce/ProductCrudMySqlIT.java) también se lanza IllegalStateException dentro de rollsBackEvenAfterSqlWasSentToMySql. Allí su propósito es verificar rollback con TransactionTemplate: assertThrows captura la excepción en la prueba. Ese escenario no pasa por un controller y **no prueba una respuesta HTTP 500**.

### Cómo elegir el mecanismo de control

1. Si el problema pertenece al negocio y el proyecto necesita expresarlo, revisa cómo definimos una clase propia, la lanzamos desde el servicio y la asociamos a un @ExceptionHandler.
2. Si Spring ya detecta el problema HTTP, reutiliza su excepción. En esta demo se personaliza mediante @Override de los métodos de ResponseEntityExceptionHandler, sin duplicar su @ExceptionHandler.
3. Para un fallo inesperado del flujo MVC, utiliza el respaldo seguro y consulta los logs. No clasifiques cualquier fallo técnico como 400 o 409 para ocultarlo.

**Comprueba lo aprendido:** elige un caso y señala tres lugares: dónde se define el tipo, dónde se crea o lanza el objeto y dónde se decide la respuesta. Si la clase viene de Spring o Java, explica que su definición está en la dependencia o el JDK, no en una clase creada por ti.

### Fallos inesperados y logs

Logger y LoggerFactory pertenecen a SLF4J, la API de logging disponible con Spring Boot. El campo static final log comparte una referencia de logger para esta clase; no es una anotación.

log.error("Fallo inesperado. instance={}", body.getInstance(), exception) registra el identificador y la excepción con su stack trace en el servidor. **Stack trace** es la secuencia de llamadas que ayuda a localizar el fallo. El marcador {} inserta el identificador en el mensaje.

El cliente solo recibe «No se pudo completar la operación. Intenta nuevamente.» y la referencia instance. Esa referencia permite relacionar el reporte del usuario con la entrada del log. No se registra deliberadamente el cuerpo de la petición ni credenciales; los logs técnicos deben tratarse como información interna.

El 500 se demuestra mediante Mockito en una prueba: when(...).thenThrow(...) simula que el servicio falla. MockMvc procesa la petición y comprueba la respuesta del handler sin MySQL. No añadimos una ruta pública de fallo.

## Procedencia de las anotaciones y clases

| Elemento | Origen | Qué hace aquí |
| --- | --- | --- |
| RuntimeException, throw, extends, super, instanceof, switch, @Override | Java | Representación, propagación, herencia y control del flujo |
| @RestControllerAdvice, @ExceptionHandler | Spring MVC, org.springframework.web.bind.annotation | Manejo central de excepciones HTTP |
| ResponseEntityExceptionHandler | Spring MVC | Reutilizar el manejo de errores del framework |
| ProblemDetail, HttpStatus, HttpStatusCode, ResponseEntity | Spring, org.springframework.http | Representar cuerpos, estados y respuestas HTTP |
| @Transactional | Spring, org.springframework.transaction.annotation | Mantener la transacción de servicio y su rollback |
| @Valid, @NotBlank, @NotNull, @Size, @DecimalMin, @Digits, @Positive | Jakarta Validation | Validar los datos de entrada, como en sesión 05 |
| @ApiResponse, @Content, @Schema | Swagger Core, io.swagger.v3.oas.annotations | Describir el nuevo contrato OpenAPI |
| Logger y LoggerFactory | SLF4J | Registrar el fallo técnico en el servidor |
| @Test, @BeforeEach, @AfterEach | JUnit Jupiter | Declarar pruebas y preparación/limpieza |
| @SpringBootTest, @Autowired, @Value | Spring Boot Test y Spring | Arrancar la integración e inyectar dependencias y puerto de prueba |

springdoc genera la documentación; Swagger UI la visualiza. Ninguna anotación de Swagger captura excepciones ni asigna por sí sola el estado HTTP.

## Documentación, configuración y frontend

### Qué cambia en los controllers y OpenAPI

Los controllers siguen delegando en el servicio; no se agrega try/catch. En @ApiResponse usamos @Content(mediaType="application/problem+json", ...) y @Schema(implementation=ProblemDetail.class). El atributo implementation señala la clase Java que describe el cuerpo.

Para el 400 de POST y PUT usamos ValidationProblemDetail: documenta los campos estándar y errors, que es opcional porque no todos los errores 400 son de validación. Para DELETE agregamos 409 y explicamos la desactivación previa.

El 500 está documentado a nivel de cada controller. El 409 solo pertenece a DELETE; no se anuncia como una respuesta de todas las operaciones. Se mantienen @Tag, @Operation, @Parameter y las respuestas de éxito de sesión 06.

### Qué significa cada propiedad de application.properties

**Configuración para Spring Boot 4.1.2:** application.properties utiliza spring.web.error.include-*. Estas claves reemplazan a las antiguas server.error.include-* desde Boot 4.0. Las conservamos con sus valores predeterminados para dejar explícito qué información omite el mecanismo de respaldo. **Son opcionales para esta práctica y no son un requisito para que funcione GlobalExceptionHandler.**

```properties
springdoc.paths-to-match=/api/**
springdoc.swagger-ui.path=/swagger-ui.html
# Documentación de respuestas: no modifica la ejecución del advice.
springdoc.override-with-generic-response=false
# Protección del mecanismo de error de respaldo de Spring Boot 4.
spring.web.error.include-message=never
spring.web.error.include-binding-errors=never
spring.web.error.include-stacktrace=never
spring.web.error.include-exception=false
```

- **paths-to-match:** incluye en el contrato las operaciones bajo /api/; no bloquea otras rutas. La tienda sigue en /.
- **swagger-ui.path:** conserva el punto de entrada a Swagger UI, que puede redirigir a /swagger-ui/index.html.
- **override-with-generic-response=false:** evita que springdoc añada automáticamente respuestas del advice a todas las operaciones. Documentamos los errores aplicables explícitamente en los controllers.

#### springdoc.override-with-generic-response=false: controlar la documentación

Esta propiedad pertenece a **springdoc-openapi**, no al manejo de excepciones de Spring MVC. Con true, springdoc incorpora automáticamente respuestas del @ControllerAdvice a las respuestas generadas en OpenAPI. Con false desactivamos esa incorporación y describimos los errores donde corresponden mediante @ApiResponse y @ApiResponses.

Por ejemplo, el conflicto 409 de nuestra regla de negocio se documenta en DELETE de productos, no en todos los GET. **false no desactiva @RestControllerAdvice, no impide capturar excepciones y no cambia los estados que devuelve la API.** Cambia el contrato generado que presenta Swagger UI. Referencia: [propiedades de springdoc](https://springdoc.org/properties.html).

#### ¿Qué significa fallback y qué protegen las propiedades de Boot?

**Fallback** significa mecanismo de respaldo. Spring Boot dispone de un tratamiento de errores, normalmente mediante /error, para las peticiones que llegan a ese mecanismo. No es una segunda ejecución obligatoria después de nuestro advice: si GlobalExceptionHandler resuelve la excepción y devuelve una respuesta, esa respuesta ya está definida.

Las siguientes propiedades pertenecen a **Spring Boot** y controlan información incluida por su mecanismo de respaldo:

| Propiedad para Boot 4.1 | Efecto del valor configurado |
| --- | --- |
| spring.web.error.include-message=never | No incluir el atributo message con el mensaje del error |
| spring.web.error.include-binding-errors=never | No incluir el atributo errors con los errores de enlace o validación que recoge el respaldo |
| spring.web.error.include-stacktrace=never | No incluir trace, la traza técnica de llamadas y lugares donde ocurrió el fallo |
| spring.web.error.include-exception=false | No incluir exception, el nombre de la clase de excepción |

**never** es una opción de inclusión que significa «nunca»; **false** es un valor booleano que desactiva la inclusión del nombre de la excepción. Estos valores coinciden con los valores predeterminados documentados para Boot 4.1; escribirlos explícitamente comunica la intención. Las claves antiguas no deben usarse como garantía de que esa configuración se está aplicando. Referencia: [propiedades de Spring Boot 4.1](https://docs.spring.io/spring-boot/4.1/appendix/application-properties/index.html).

**¿Qué pasa si las eliminas?** Sin otra configuración que cambie esos valores, Boot conserva los mismos valores predeterminados y el advice sigue funcionando. Esta demo no declara DevTools. Otros perfiles, variables de entorno o herramientas de desarrollo pueden alterar la configuración efectiva, por lo que no se debe generalizar ese resultado a cualquier proyecto. Para aprender el manejo de excepciones, concéntrate primero en el advice y sus métodos; este bloque solo hace explícita la configuración del respaldo.

#### ¿Por qué seguimos enviando detail y errors en nuestro JSON?

Estas propiedades **no eliminan los campos que construimos en GlobalExceptionHandler**. Nuestro detail contiene un mensaje elegido por la aplicación; errors en ValidationProblemDetail contiene únicamente los mensajes por campo seleccionados por el manejador. No son atributos añadidos por el respaldo de Boot.

Tampoco desactivan los logs: log.error puede registrar el detalle técnico del fallo en el servidor mientras el cliente recibe un mensaje seguro y su referencia instance. El código del advice debe seguir evitando publicar SQL, trazas o mensajes técnicos sin filtrar.

**Comprueba lo aprendido:** envía un POST con nombre vacío y precio negativo. Debes recibir 400 con detail y errors porque los construye nuestro manejador. Revisa también en Swagger UI que DELETE documenta el 409. Estas comprobaciones verifican el advice y la documentación; no demuestran por sí solas el funcionamiento del respaldo /error.

No habilitamos spring.mvc.problemdetails.enabled: hemos registrado nuestro propio manejador que extiende ResponseEntityExceptionHandler. Evitamos configurar un segundo manejador automático para el mismo propósito.

Se conservan ddl-auto=validate, spring.sql.init.mode=never y open-in-view=false. Las variables estándar SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME y SPRING_DATASOURCE_PASSWORD permiten sobrescribir las propiedades de conexión sin editar el archivo. Un archivo .env no se carga automáticamente.

### Qué cambia en app.js

La función api revisa response.ok. Si la petición falló, intenta leer el JSON con response.json() y utiliza detail. Si existe errors, Object.entries recorre el mapa de campos y concatena sus mensajes. Para un 500 añade instance como referencia.

El try/catch de esa lectura evita perder el mensaje de respaldo si el servidor o un proxy devuelve HTML o un cuerpo vacío. El error se lanza con new Error(message) y los manejadores del formulario o diálogo lo presentan usando textContent, sin interpretarlo como HTML.

La confirmación de borrado recuerda desmarcar Disponible usando Editar. El backend sigue siendo quien hace cumplir la regla, aunque envíes DELETE directamente. El frontend no desactiva automáticamente el producto: debes realizar ese cambio y comprobar su resultado.

### Dónde muestra el frontend cada error

| Acción | Código que recibe el fallo | Elemento de index.html | Comportamiento |
| --- | --- | --- | --- |
| Crear o editar | catch del evento submit de product-form | form-error | Muestra el detalle y mensajes por campo; mantiene abierto el formulario |
| Eliminar | catch del evento click de confirm-delete | delete-error | Muestra el conflicto o fallo y mantiene abierto el diálogo |
| Cargar productos o abrir el editor | loadProducts / openEditor, mediante notice | notice | Muestra un aviso general; si falla el catálogo indica que no está disponible |
| Fallo de conexión | failure al recibir TypeError | El espacio de error de la acción correspondiente | Explica que no hay conexión con la API |

El bloque finally ejecuta setBusy(false) tanto si la petición tiene éxito como si falla. Esto vuelve a habilitar los botones; no borra el mensaje ni convierte el error en éxito. En un DELETE rechazado se conserva el ID pendiente para que el usuario pueda cancelar o volver a intentar.

**fetch no lanza automáticamente una excepción por recibir 400, 404, 409 o 500.** Devuelve una Response; por eso api comprueba response.ok, lee el problema y lanza new Error(message). Si falla la conexión, fetch sí rechaza su promesa y se llega al catch sin una respuesta HTTP. [Referencia de Fetch](https://developer.mozilla.org/en-US/docs/Web/API/Fetch_API/Using_Fetch).

async/await permite esperar la respuesta sin tratarla como un resultado inmediato. response.json() también es asíncrono. Un 204 no tiene cuerpo: por eso api retorna null y no intenta convertirlo a JSON.

## Seguir una petición en el código, Network y Console

En este paso aprenderás a relacionar una acción de la tienda con la petición HTTP y el código que la procesa. Puedes continuar estas comprobaciones en casa. **Network y Console son paneles distintos** de las herramientas del navegador: Network muestra el intercambio HTTP; Console permite inspeccionar variables, ejecutar JavaScript y ver mensajes del navegador.

### 1. Preparar la observación en el navegador

1. Ejecutar la demo 07 y abrir la tienda en http://localhost:8080/, no el HTML mediante file://.
2. Abrir las herramientas de desarrollo con F12 o Ctrl+Shift+I en Chrome/Edge.
3. Seleccionar **Network / Red** antes de realizar la acción. Activar **Preserve log / Conservar registro** si se desea mantener el historial al navegar.
4. Seleccionar el filtro **Fetch/XHR** y filtrar por products para concentrarse en las peticiones del catálogo.
5. Limpiar el listado para distinguir la siguiente acción y crear un producto propio con Disponible marcado.

Al seleccionar una petición, revisar:

| Sección | Qué observar en nuestra demo |
| --- | --- |
| Headers | URL, método, estado y Content-Type de la respuesta |
| Payload | JSON enviado en POST/PUT; DELETE normalmente no lleva cuerpo |
| Response | Cuerpo recibido, incluido ProblemDetail |
| Preview | Representación navegable del cuerpo cuando está disponible |
| Initiator | Origen JavaScript de la petición |
| Timing | Duración de la petición, útil al pausar el servidor con el depurador |

Los nombres pueden variar con el idioma del navegador. [Referencia de Network en Chrome DevTools](https://developer.chrome.com/docs/devtools/network).

### 2. Provoca y corrige un 409 desde la tienda

1. Crear un producto propio disponible y localizar su POST: **201**, body con el producto y encabezado Location. Guardar el ID real.
2. Pulsar Eliminar en esa tarjeta y confirmar.
3. En Network, seleccionar **DELETE /api/products/ID**: debe devolver **409** y Content-Type application/problem+json.
4. Abrir Response: leer status, detail e instance. El detalle explica que primero debe cambiarse available a false.
5. Comparar detail con el texto rojo del diálogo. Se mantiene abierto y los botones vuelven a estar disponibles.
6. Pulsar Conservar, abrir Editar, desmarcar Disponible y guardar. En el PUT comprobar que Payload incluye los cuatro campos y available=false; esperar **200**.
7. Volver a eliminar. Ahora DELETE devuelve **204**, sin cuerpo; el diálogo se cierra y se consulta de nuevo el listado.

**Comprueba tu comprensión:** ¿el 409 significa que falló el programa? En este caso el programa funcionó como fue diseñado: detectó un conflicto y explicó cómo resolverlo.

### 3. Seguir el mismo caso en JavaScript y Java

En **Sources / Fuentes**, abrir /js/app.js y colocar puntos de interrupción en:

1. La llamada await api del evento confirm-delete: revisar pendingDelete y el método DELETE.
2. if (!response.ok) dentro de api: después de recibir la respuesta, inspeccionar response.status y response.ok.
3. La línea que construye message después de response.json(): inspeccionar problem.detail y problem.instance.
4. El catch que asigna delete-error.textContent: observar error.message.
5. El finally: comprobar que se ejecuta setBusy(false).

En IntelliJ ejecutar DemoApplication en **Debug** y colocar puntos de interrupción en:

1. ProductController.delete: recibe el ID de la URL.
2. ProductService.delete: observar product.isAvailable() y el throw.
3. GlobalExceptionHandler.handleConflict: revisar la excepción y el ProblemDetail que se construye.

Repetir DELETE sobre otro producto propio disponible. Si Java está detenido en un breakpoint, Network puede mostrar la petición como **pending**: el navegador espera la respuesta. Continuar la ejecución en IntelliJ para observar el 409 en JavaScript. No interpretar esa espera como una caída de la API.

```text
Click en Eliminar
  → evento confirm-delete
  → api → fetch DELETE
  → ProductController → ProductService
  → throw BusinessConflictException
  → GlobalExceptionHandler → HTTP 409 + ProblemDetail
  → response.ok es false → leer JSON → throw new Error(message)
  → catch → delete-error.textContent
  → finally → habilitar botones
```

En Console, mientras el depurador JavaScript está detenido dentro de api, inspeccionar response.status o problem cuando ya esté asignado. No llamar de nuevo a response.json(): el cuerpo ya se ha consumido. Inspeccionar la variable problem o el panel Network.

### 4. Distinguir la validación del formulario de un 400 del backend

El HTML usa required, min, max y step, y JavaScript comprueba reportValidity y el nombre. Por eso un formulario inválido puede mostrar una advertencia **sin enviar ninguna petición**: Network no tendrá un nuevo POST/PUT. Esa es validación local.

Para demostrar el backend sin desactivar la validación del formulario, ejecutar este ejemplo didáctico en **Console de la tienda**, después de leerlo. Envía datos inválidos; el resultado esperado es 400 y no crea un producto:

```javascript
await api('/api/products', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
        name: '',
        price: -1,
        available: true,
        categoryId: 1
    })
}).catch(error => {
    console.error(error.message);
    notice(error.message, true);
});
```

Este ejemplo utiliza la misma función api del frontend, pero su catch muestra el error en el aviso general porque no se ejecutó el submit del formulario. En el flujo normal de guardar, el mensaje aparece en form-error.

Comprobar en Network:

- **Payload:** name vacío y price negativo.
- **Status:** 400.
- **Response:** errors.name y errors.price, con sus listas de mensajes.

En IntelliJ, el breakpoint en handleMethodArgumentNotValid se activa; el cuerpo del método create del controller no se ejecuta. Esto demuestra que Spring valida antes de entrar a la lógica del controller.

### 5. Qué observar en Console y qué no esperar

La aplicación no imprime automáticamente cada JSON con console.log. Sus errores están capturados para mostrarlos en pantalla. El navegador puede señalar una petición HTTP fallida en Console aunque el frontend ya la haya manejado correctamente; eso no equivale a una excepción JavaScript sin capturar.

El console.error del ejemplo anterior es explícito y didáctico. Para observar el caso normal sin modificar app.js, usar breakpoints y variables locales. Los logs y stack traces Java pertenecen a la consola de IntelliJ, no a Console del navegador.

Para un **404**, después de borrar tu producto, ejecutar desde Console, sustituyendo el ID de ejemplo por el que acabas de eliminar:

```javascript
await api('/api/products/ID_ELIMINADO')
    .catch(error => {
        console.error(error.message);
        notice(error.message, true);
    });
```

Es obligatorio reemplazar ID_ELIMINADO por un número: dejar ese texto produce 400 por conversión, no 404.

Para un **fallo de conexión**, mantener la página abierta, detener Spring Boot y pulsar Aplicar filtro. Network mostrará una petición fallida sin un 500 enviado por la API, y la página mostrará el aviso de conexión. Volver a arrancar la aplicación y reintentar.

Para el **500**, ejecutar la prueba de fallo simulado del README. No confundir detener Spring Boot con provocar un 500: sin servidor no hay respuesta HTTP. La prueba verifica la respuesta y la referencia instance; no crea una petición observable en Network de esta pestaña.

### Comprueba lo aprendido

Para cada caso, registrar: acción → URL/método → datos enviados → estado → cuerpo recibido → mensaje visible → método Java que detectó o trató el problema. Identificar si el fallo ocurrió en el formulario, al comunicarse con el servidor o dentro del backend.

## Pruebas en Swagger UI y la tienda (10 minutos)

1. GET /api/categories: elegir una categoría real.
2. POST /api/products con un producto propio:

```json
{
  "name": "Producto de práctica S07",
  "price": 90.50,
  "available": true,
  "categoryId": 1
}
```

3. Esperar 201 y copiar el ID real de la respuesta o Location.
4. DELETE con ese ID: esperar **409** y leer detail. GET debe demostrar que el producto sigue existiendo.
5. PUT con el mismo ID y los cuatro campos, cambiando available a false: esperar 200.
6. DELETE nuevamente: esperar **204 sin cuerpo**. GET posterior: **404 con ProblemDetail**.
7. POST con name vacío y price=-1: esperar **400 con errors.name y errors.price**.
8. Probar GET /api/products/abc y GET /api/products/by-price sin maxPrice: esperar 400 sin errores de validación por campo.
9. Repetir el conflicto desde la tienda. El diálogo debe mostrar el detalle del servidor; cancelar, editar, desactivar, guardar y borrar.

No borrar ni modificar datos semilla para la demostración; trabajar con IDs propios. Los filtros mantienen su comportamiento anterior: maxPrice negativo todavía devuelve 200 y []; su cambio se propone como lab.

La [colección Postman](commerce-s07.postman_collection.json) incluye el ciclo y el conflicto antes de desactivar. Ejecutarla en orden. Usar [Postman de escritorio](https://www.postman.com/downloads/) o [Desktop Agent](https://www.postman.com/downloads/postman-agent/) con Postman web para acceder a localhost; Cloud Agent no accede al equipo local.

## Depuración → Mejora (5 minutos)

Colocar breakpoints en ProductService.delete, handleConflict y handleMethodArgumentNotValid:

- DELETE disponible entra al servicio, lanza la excepción y llega a handleConflict; no pasa por repository.delete.
- POST inválido llega al handler de validación antes de entrar al método create del controller.
- Para el fallo inesperado, ejecutar GlobalExceptionHandlerTest en Debug y observar handleUnexpected. Buscar instance en el log y compararlo con el JSON seguro.

| Síntoma | Hipótesis y corrección |
| --- | --- |
| El handler no se ejecuta | Revisar @RestControllerAdvice y que su paquete esté bajo DemoApplication |
| Spring informa handlers ambiguos | No duplicar @ExceptionHandler para errores que ya atiende la clase base; usar @Override |
| Se devuelve 500 ante cualquier error | Revisar que las excepciones específicas y estados MVC conserven su tratamiento |
| El JSON inválido no tiene errors | Es esperado: no se pudo construir y validar el DTO |
| Un campo tiene varios mensajes | Es esperado: errors contiene una lista por campo |
| Swagger muestra 409 donde no corresponde | Revisar anotaciones de cada operación y override-with-generic-response |
| DELETE sigue fallando después de editar | Comprobar en GET que available quedó realmente en false |

Mejora: redactar mensajes que indiquen una acción posible, sin exponer detalles técnicos. Continuar en los [laboratorios](../labs/README.md).

## Tiempo y alcance de la práctica

| Bloque | Minutos |
| --- | ---: |
| Problema, análisis y diseño | 5 |
| Excepciones y regla de negocio | 10 |
| Manejador y ProblemDetail | 15 |
| Validación por campo y errores de entrada | 10 |
| Pruebas en Swagger UI y frontend | 10 |
| Depuración y mejora | 5 |
| Margen para labs | 5 |
| **Total máximo** | **60** |

Estudia la documentación y el frontend mientras recorres las clases y ejecutas las pruebas. Puedes volver a este README para repasar los conceptos después de la práctica. Si la demo ocupa todo el bloque, continúa los labs en casa.

## Ejecución y verificaciones reproducibles

Desde demo, con Maven 3 y JDK 21 en PATH:

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://localhost:3306/commerce_s03'
$env:SPRING_DATASOURCE_USERNAME = 'tu_usuario'
$env:SPRING_DATASOURCE_PASSWORD = 'tu_clave_local'
mvn spring-boot:run
```

En Bash:

```bash
export SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3306/commerce_s03'
export SPRING_DATASOURCE_USERNAME='tu_usuario'
export SPRING_DATASOURCE_PASSWORD='tu_clave_local'
mvn spring-boot:run
```

| Comando | Propósito |
| --- | --- |
| mvn verify | Validación y manejo de errores con MockMvc, sin base, y empaquetado |
| mvn -Pmysql-it verify | Añadir CRUD, rollback, conservación de datos y contrato OpenAPI con MySQL real |

Las pruebas de integración requieren scripts y variables. Usan puerto aleatorio para no depender de 8080 y limpian solo sus propios IDs. No editar el catálogo simultáneamente. La prueba de 500 simula el fallo y puede imprimir un stack trace esperado en el log; debe terminar aprobada y sin ese detalle en la respuesta HTTP.

Stop en IntelliJ o Ctrl+C detiene la aplicación; los datos permanecen en MySQL. No se añaden autenticación, autorización, paginación ni soluciones de laboratorios.

### Resultado de la verificación de esta demo

La verificación descrita a continuación se realizó originalmente con commerce_s07, antes de reutilizar commerce_s03. Los esquemas de ambas sesiones se compararon y coinciden salvo el nombre de la base. No se repitieron las pruebas contra la base compartida durante este ajuste; sus datos actuales pueden diferir de los datos semilla que esperan algunas pruebas.

Se ejecutó **mvn -o -B -ntp -Pmysql-it verify** con JDK 21 y Maven Bundled: **BUILD SUCCESS**, con **27 pruebas aprobadas** (12 aisladas y 15 de integración contra MySQL real). Incluye errores 400/404/409/500, estados MVC, CRUD, rollback, conservación de datos y contrato OpenAPI.

Se verificó la sintaxis de app.js con node --check y se ejecutaron seis escenarios de consumo HTTP con respuestas simuladas: validación por campo, conflicto, fallo interno con referencia, cuerpo no JSON, 204 vacío y éxito JSON. Esta comprobación no equivale a una revisión visual en navegador, que no se realizó. Al finalizar permanecieron las tres categorías y los seis productos semilla.

En la revisión posterior del frontend se ejecutaron además ocho escenarios con DOM y fetch simulados: 400 en formulario, 409 y 404 en borrado, 500 con referencia, cuerpo no JSON, fallo de conexión, DELETE 204 y validación local que impide enviar. Se comprobó el destino del mensaje, la conservación del diálogo ante error y la recuperación de los botones. No se modificó el frontend ni se realizó una revisión visual en navegador en esta revisión; los pasos de DevTools anteriores son la guía para reproducirla en clase.
