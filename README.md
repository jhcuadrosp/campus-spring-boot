# campus-spring-boot

Curso Básico de Spring Boot.

Repositorio educativo universitario de **10 sesiones**, dirigido a estudiantes con conocimientos básicos de Java y POO. El caso transversal es **Commerce API**, una aplicación de comercio electrónico cuyo catálogo evoluciona de forma progresiva.

## Estado actual

Las sesiones 01, 02, 03, 04, 05, 06, 07, 08 y 09 tienen demos Maven independientes y laboratorios documentados para practicar sobre la demo de cada sesión. Las demás sesiones están planificadas. El material público no incluye soluciones de laboratorios ni un pom.xml agregador en la raíz.

## Herramientas previstas

Java 21, Spring Boot **4.1.2**, Maven e IntelliJ IDEA Community o Ultimate. JUnit Jupiter **6.0.3**, administrado por Boot. Se mantiene el stack real de la sesión 01. En IntelliJ utilizar **Bundled (Maven 3)**; groupId edu.jhcp.springboot y paquete edu.jhcp.springboot.commerce.

La sesión 06 incorpora springdoc-openapi **3.2.1** para generar OpenAPI y Swagger UI. Su [guía de demo](sessions/06-openapi-swagger/demo/README.md#ruta-docente-qué-abrir-y-en-qué-orden) explica el recorrido por clases y anotaciones.

La sesión 07 incorpora manejo global con ProblemDetail y mensajes por campo. Su [guía paso a paso](sessions/07-excepciones/demo/README.md#recorrido-de-aprendizaje-archivos-y-resultados) explica qué aprenderás al revisar e implementar excepciones, anotaciones y pruebas. En esta sesión, eliminar un producto requiere desactivarlo previamente.

## Recorrido

| Sesión | Tema |
| --- | --- |
| 01 | [Introducción a Spring Boot](sessions/01-introduccion-spring-boot/README.md) |
| 02 | [Manejo de dependencias y Java Beans](sessions/02-dependencias-java-beans/README.md) |
| 03 | [Introducción a JPA](sessions/03-introduccion-jpa/README.md) |
| 04 | [Gestión de bases de datos mediante JPA](sessions/04-gestion-bases-datos-jpa/README.md) |
| 05 | [Diseño de API REST en Spring Boot](sessions/05-api-rest/README.md) |
| 06 | [Documentación de APIs mediante OpenAPI y Swagger UI](sessions/06-openapi-swagger/README.md) |
| 07 | [Manejo y gestión de excepciones](sessions/07-excepciones/README.md) |
| 08 | [Introducción a Spring Security y JWT](sessions/08-security-jwt/README.md) |
| 09 | [Políticas de acceso y CORS](sessions/09-acceso-cors/README.md) |
| 10 | [Fundamentos de despliegue mediante Apache Tomcat](sessions/10-despliegue-tomcat/README.md) |

## Cómo utilizar este repositorio

1. Revisar las herramientas previstas y el enfoque pedagógico de este README.
2. Consultar el [mapa del curso](#evolución-de-commerce-api) y la [arquitectura progresiva](#arquitectura-progresiva-de-commerce-api).
3. Abrir el README de la sesión y sus índices demo/ y labs/.
4. Al implementar actividades, seguir las [normas de laboratorios](#normas-de-laboratorios) y las [plantillas documentales](README.md#plantillas-documentales).

Abre la raíz para navegar el curso e importa por separado el pom.xml de la demo que deseas ejecutar con JDK 21. Las demos no dependen del build de otras sesiones.

## Enfoque

**Problema → Análisis → Diseño → Implementación → Pruebas → Depuración → Mejora.**

Cada sesión incluye una demostración guiada y práctica. La progresión respeta el nivel del estudiante: arranque y beans antes de persistencia; persistencia antes de REST; documentación y errores antes de seguridad; despliegue al final.

## Contribución

Conservar material inicial y soluciones separados, usar datos ficticios y documentar verificaciones reales. No crear commits automáticamente.

## Evolución de Commerce API

Estado: sesiones 01, 02, 03, 04, 05, 06, 07, 08 y 09 implementadas en sus demos; las demás capacidades están planificadas.
Caso transversal: un comercio necesita gestionar y publicar su catálogo, proteger su modificación y ejecutar la aplicación localmente.

| Sesión | Incremento de Commerce API | Evidencia de aprendizaje |
| --- | --- | --- |
| [01](sessions/01-introduccion-spring-boot/README.md) | Ejecutar el arranque de Commerce API y reconocer su configuración básica. | La aplicación arranca y el estudiante explica los logs y corrige un error de ejecución. |
| [02](sessions/02-dependencias-java-beans/README.md) | Separar la bienvenida en WelcomeService y comparar las formas de inyección. | Explica IoC, ApplicationContext y DI; verifica delegación y respuesta HTTP. |
| [03](sessions/03-introduccion-jpa/README.md) | Mapear productos y categorías en MySQL y consultarlos mediante GET. | Lista, detalle por ID y filtro por categoría; distingue 404 de una lista vacía. |
| [04](sessions/04-gestion-bases-datos-jpa/README.md) | Profundizar en relaciones, CRUD y operaciones transaccionales. | Las escrituras respetan las relaciones y una operación fallida no deja cambios parciales. |
| [05](sessions/05-api-rest/README.md) | Exponer el catálogo mediante un contrato HTTP comprensible. | Los casos válidos respetan el contrato y las entradas inválidas se rechazan; no se exponen entidades directamente. |
| [06](sessions/06-openapi-swagger/README.md) | Hacer verificable y explorable el contrato del catálogo. | La especificación describe rutas, cuerpos y estados realmente implementados. |
| [07](sessions/07-excepciones/README.md) | Ofrecer errores consistentes sin revelar detalles internos. | Pruebas verifican 400, 404 y 409 según el caso y ausencia de stack traces en las respuestas. |
| [08](sessions/08-security-jwt/README.md) | Login JWT, tienda pública y administración autenticada de productos y categorías. | Un token inválido, ausente o expirado recibe 401; se mantienen los errores de validación y negocio. |
| [09](sessions/09-acceso-cors/README.md) | Aplicar permisos por rol y permitir únicamente orígenes explícitos. | Se distinguen 401 y 403; las pruebas cubren roles y preflight sin confundir CORS con autenticación. |
| [10](sessions/10-despliegue-tomcat/README.md) | Empaquetar y ejecutar Commerce API en un Tomcat externo compatible. | Un tercero reproduce el despliegue, ejecuta una prueba de humo y explica cómo detenerlo. |

### Continuidad sin acoplamiento

Cada sesión parte conceptualmente de la anterior, pero su futura demo será autosuficiente. Al preparar una nueva instantánea se copiará solamente la base necesaria, se documentará su procedencia y se validará de forma independiente. Un laboratorio nunca dependerá del build de otra sesión.

Los criterios de cada fila orientan las pruebas; las demos de las sesiones 01, 02, 03, 04, 05, 06, 07, 08 y 09 están implementadas. El catálogo es el alcance obligatorio; pedidos, pagos y logística pueden discutirse como extensiones posteriores al curso.

Cada README de sesión concreta objetivos, límites, actividades y comprobaciones acordes con el nivel de aprendizaje.

## Arquitectura progresiva de Commerce API

### Principio

Monorepo con demos independientes y progresión conceptual compartida. Commerce API es el mismo caso empresarial, no un único binario compartido entre sesiones. Cada instantánea incorpora únicamente conocimientos ya enseñados. No existen servicios distribuidos ni módulos Maven compartidos.

### Evolución

| Sesiones | Flujo y responsabilidades | Paquetes que podrán aparecer |
| --- | --- | --- |
| 01 | arranque → WelcomeController → JSON de bienvenida | paquete base |
| 02 | WelcomeController → WelcomeService mediante DI | controller, service |
| 03 | GET → controller → service → repository → MySQL; Product referencia Category | entity, repository, controller, service |
| 04 | JSON → ProductRequest → servicio transaccional → repositorios de Product y Category | dto de entrada, controller, service, entity, repository |
| 05 | HTTP → controller → service → repository → base de datos | controller, dto |
| 06 | contrato OpenAPI describe la frontera HTTP existente | config con metadatos; anotaciones en controller y dto |
| 07 | excepciones de negocio → manejador global → ProblemDetail | exception |
| 08 | validación JWT → autenticación → controller | security |
| 09 | autenticación → autorización por rol → controller; CORS en frontera web | security y configuración CORS |
| 10 | Tomcat externo → aplicación WAR → mismo flujo de negocio | adaptación de arranque, sin reescribir dominio |

Los paquetes son decisiones futuras, no directorios vacíos que deban crearse ahora. Al pasar a JPA se explica la diferencia entre un objeto en memoria y una entidad con identidad persistente.

### Modelo acotado

Product representa identificador, nombre, precio y disponibilidad básica; Category agrupa productos desde sesión 03. Introducir cada atributo cuando tenga un criterio observable. La relación inicial es unidireccional desde Product a Category mediante ManyToOne; sesión 04 profundiza en relaciones y escrituras. No modelar pedidos, pagos o inventarios distribuidos para enseñar CRUD.

El servicio coordina reglas y transacciones desde sesión 04; el repositorio resuelve acceso a datos. El controlador traduce HTTP sin asumir reglas de negocio. En sesión 04, ProductRequest separa el JSON de entrada de la entidad; sesión 05 profundiza en DTO de salida y contrato HTTP. No añadir interfaces duplicadas, repositorios genéricos propios ni arquitectura hexagonal obligatoria.

### Decisiones de ejecución

Sesión 01: creación desde IntelliJ con Spring Initializr y Spring Web, arranque, logs y endpoint básico de bienvenida. Sesión 02: servicio administrado e inyección de dependencias. Sesión 03: MySQL real, scripts manuales de esquema y datos sintéticos, validación del esquema y consultas GET por ID o categoría. No se usa H2 ni se insertan datos al arrancar. Sesión 04 implementa CRUD de productos, DTO de entrada y transacciones con MySQL en commerce_s04; incluye una guía y colección Postman. La configuración de conexión utiliza variables de entorno.

Sesiones 05–09: servidor embebido y API local. OpenAPI se mantiene alineado con respuestas y errores; en 08 se añade el esquema de autenticación y en 09 los permisos. No implementar un servidor de identidad completo: documentar el emisor didáctico y validar firma, expiración y claims pertinentes mediante bibliotecas mantenidas.

Sesión 10: comparar JAR ejecutable con WAR para Tomcat externo 11.0 compatible con Jakarta Servlet 6.1. Documentar adaptación del inicializador, alcance provided del contenedor, context path, variables, puerto, logs, arranque y parada cuando se implemente. No mezclar Tomcat 9/javax con esta base. El despliegue obligatorio es local.

### Verificación y límites

Cada instantánea deberá ejecutarse y probarse sin otras sesiones. Priorizar pruebas unitarias para reglas, integración acotada para persistencia y pruebas HTTP para contratos. En seguridad cubrir resultados permitidos y denegados; CORS no sustituye autenticación ni autorización. No desactivar CSRF sin explicar el modelo de credenciales y su riesgo.

Las herramientas previstas y la versión de Boot se describen al inicio de este README. Esta arquitectura no pretende ser una plataforma de producción.

## Normas de laboratorios

### Diseño

Cada sesión tiene un bloque práctico total de 60 minutos. La demo tiene prioridad y debe incluir ejecución, pruebas y depuración dentro de ese límite. El tiempo que sobre se utiliza para avanzar en los laboratorios; no existe un tiempo mínimo garantizado para resolverlos en clase ni se exige completarlos en ese bloque. Dividirlos en tareas pequeñas con puntos de reanudación; cualquier entrega posterior tendrá su propio plazo explícito. Partir del problema empresarial, explicitar conceptos disponibles y no exigir contenidos futuros.

Usar [la plantilla de laboratorio](README.md#plantilla-de-laboratorio). Incluir criterios observables, datos ficticios, resultados esperados, casos válidos y de fallo y una guía de depuración. Evitar instrucciones que revelen toda la solución.

### Material inicial y solución

En sesiones 01, 02, 03, 04, 05, 06, 07, 08 y 09 se trabaja sobre la demo existente; el material público no contiene proyectos separados de inicio ni soluciones. Para otras sesiones, cuando se autorice implementar un laboratorio, labs/lab-NN-tema/README.md será el enunciado. starter/ contendrá un proyecto independiente, compilable, con trabajo pendiente claramente delimitado y sin implementaciones resueltas. Si se entregan pruebas inicialmente fallidas, declarar cuáles y por qué.

solution/ será otro proyecto independiente, creado únicamente por solicitud explícita; contendrá la solución de referencia, pruebas y explicación de decisiones. No dependerá de starter/ ni de demos. Un prefijo de carpeta no controla acceso: si la solución debe permanecer reservada al docente, no publicarla en el repositorio visible a estudiantes hasta el momento indicado.

La sesión 01 incluye cinco enunciados; las sesiones 02 a 09 contienen tres cada una.

### Trabajo y evidencia

1. Formular el problema y analizar entradas, salidas y restricciones.
2. Proponer un diseño mínimo antes de programar.
3. Implementar y ejecutar las comprobaciones acordes con la sesión.
4. Registrar al menos un fallo: síntoma, hipótesis, causa, corrección y repetición de la prueba.
5. Explicar una mejora y su costo; no incorporar contenido avanzado por obligación.

Entrega futura: código en el starter asignado, breve registro de decisiones, comandos ejecutados y resultados reproducibles. No entregar target/, configuración del IDE, secretos o bases con datos personales. Las capturas pueden complementar, pero no reemplazar instrucciones ni resultados textuales.

### Evaluación orientativa

| Criterio | Peso |
| --- | ---: |
| Cumplimiento funcional y criterios de aceptación | 40 % |
| Pruebas y evidencia reproducible | 25 % |
| Claridad del diseño y código | 20 % |
| Depuración y explicación de mejora | 15 % |

La sesión 01 evalúa ejecución y comprobaciones manuales; no exige JUnit antes de enseñarlo. Los casos de error crecen con el temario. Ajustar la rúbrica al enunciado antes de impartir la sesión, conservando el total de 100 %.

### Revisión docente

Comprobar que el material inicial no contiene la solución, las rutas son válidas, el tiempo es realista, los criterios son verificables y todas las herramientas se han explicado. Ejecutar el proyecto desde su propio directorio cuando exista; documentar cualquier requisito externo y su limpieza.

## Distribución del tiempo

El bloque práctico ocupa **60 minutos en total**: la demo guiada, incluidas sus pruebas y depuración, debe caber en ese tiempo. Si termina antes, los estudiantes pueden avanzar en los labs durante los minutos restantes. No se garantiza completar los labs en clase.

## Estructura del monorepo

El repositorio público contiene:

```text
campus-spring-boot/
├── README.md
├── .gitignore
├── .editorconfig
└── sessions/
    └── NN-tema/
        ├── README.md
        ├── demo/
        │   └── README.md
        └── labs/
            └── README.md
```

La estructura de sesión se repite para los diez temas del recorrido. Cada demo aloja un proyecto Maven independiente cuando se implementa; los labs de las sesiones 01, 02, 03, 04, 05, 06, 07, 08 y 09 amplían la demo correspondiente. Las sesiones 03, 04, 05, 06 y 07 añaden database/schema.sql y database/data.sql junto a demo/ y labs/. Las demos 04, 05, 06, 07 y 08 incluyen una colección Postman importable y una página web en static/.
## Plantillas documentales

### Plantilla de demo

Indicar título, sesión, objetivo, prerrequisitos y duración máxima de 60 minutos. Desarrollar Problema → Análisis → Diseño → Implementación → Pruebas → Depuración → Mejora. Incluir instrucciones de ejecución, configuración, resultados esperados, un fallo diagnosticable y cómo detener la aplicación. El tiempo sobrante se dedica a labs.

### Plantilla de laboratorio

Indicar título, objetivo, conocimientos previos, material inicial y criterios de aceptación. Dividir el trabajo en tareas reanudables con casos de prueba, pistas de depuración y una mejora final. Separar starter y solución de referencia. El avance en clase usa únicamente el tiempo sobrante de la demo; cualquier entrega posterior debe tener plazo explícito. Aplicar la rúbrica de las normas de laboratorios.

## Sesión 08: login y administración

La [demo 08](sessions/08-security-jwt/demo/README.md) explica desde las dependencias hasta el envío de Bearer en cada operación protegida. La tienda es pública y el panel permite administrar productos y categorías después del login. Reutiliza commerce_s03 sin nuevas tablas; no incorpora roles ni CORS todavía. Incluye una nueva colección Postman y tres laboratorios complementarios. Las claves y credenciales se configuran localmente.


La [demo 09](sessions/09-acceso-cors/demo/README.md) separa la tienda en Live Server del backend y permite comparar los permisos CUSTOMER y ADMIN y observar CORS en Network.
