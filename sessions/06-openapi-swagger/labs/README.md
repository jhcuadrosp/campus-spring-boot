# Laboratorios — Sesión 06

Tres actividades sobre la [demo de esta sesión](../demo/README.md), sin proyectos adicionales ni soluciones incluidas. Java 21, Boot 4.1.2, Maven Bundled (Maven 3), MySQL commerce_s06 y springdoc 3.2.1. Configurar y arrancar siguiendo el README de la demo.

Aprendimos a diferenciar OpenAPI de Swagger UI, describir operaciones con anotaciones, documentar DTO y comprobar respuestas reales. Ahora aplicaremos esas herramientas a nuestro trabajo previo y a casos que no recorrimos paso a paso en clase.

Tiempo: avanzar solo durante el sobrante del bloque práctico de **60 minutos** y continuar en casa. Las estimaciones de cada lab son independientes; no se exige completarlos en clase.

## Lab 1 — Publicar el contrato de tus categorías

**Estimación: 25–35 minutos, después de integrar el trabajo previo.**

Problema: el equipo que administra categorías necesita conocer el CRUD desarrollado por ti en los labs anteriores, incluido el campo descripción.

**Prerrequisito:** tu CRUD de categorías de sesión 04 y su adaptación a DTO/validación de sesión 05. Esta demo solo incluye GET de categorías; no contiene esa solución. Si aún no lo terminaste, continúa con los labs 2 y 3 y retoma este después.

### Análisis y diseño

- Identificar qué rutas tienes realmente implementadas, qué reciben y qué retornan.
- Revisar las reglas de description y el rechazo de eliminación de una categoría con productos.
- Decidir qué corresponde a documentación de operación y qué a campos del DTO.

### Tareas

1. Incorporar tu trabajo a una copia de trabajo de la demo 06, conservando sus anotaciones y configuración. Usar commerce_s06; adaptar manualmente el esquema para description según tu implementación, sin borrar datos.
2. En CategoryController, completar @Operation de tus métodos de creación, detalle, actualización y borrado. Usar el grupo @Tag existente.
3. Describir los IDs con @Parameter y las respuestas con @ApiResponse. Incluir el 409 solamente si tu servicio ya rechaza eliminar categorías con productos.
4. Documentar CategoryRequest y el campo description de CategoryResponse con @Schema: propósito, ejemplo y condiciones coherentes con tus validaciones.
5. Si tu creación devuelve Location, documentarlo con @Header y comprobar el valor real.
6. Ejecutar un ciclo con una categoría propia sin productos: crear, consultar, editar y eliminar.

### Pruebas y aceptación

| Caso | Resultado esperado |
| --- | --- |
| Crear categoría válida | 201 y DTO con los campos documentados |
| Actualizar descripción | 200; la nueva descripción se conserva al consultar |
| Nombre inválido | 400 según tus restricciones |
| Eliminar categoría propia sin productos | 204 vacío |
| Eliminar categoría con productos | 409; conserva categoría y productos |

**Depuración:** si Swagger muestra una propiedad que no llega en el JSON, revisar DTO de salida y conversión del servicio antes de culpar a la interfaz. Si aún no existe una operación, no documentarla como disponible.

**Mejora y entrega:** explicar una diferencia entre CategoryRequest y CategoryResponse y adjuntar evidencias de un éxito y un fallo. La prueba docente OpenApiMySqlIT refleja la demo base (ocho operaciones y CategoryResponse de dos campos); ajustar las expectativas que cambien al incorporar tu CRUD y description, conservando las demás comprobaciones.

## Lab 2 — Explicar los límites de los filtros al equipo de frontend

**Estimación: 20–25 minutos. No requiere el lab 1.**

Problema: el frontend necesita saber si precio máximo incluye el límite y si ese filtro también exige disponibilidad. No vamos a crear otro endpoint: vamos a demostrar y comunicar su comportamiento.

### Análisis y diseño

- Consultar el catálogo y escoger un precio que exista, por ejemplo 89.90 con los datos semilla.
- Predecir qué sucede con maxPrice=89.90 y maxPrice=89.89.
- Distinguir filtros independientes de filtros combinados.

### Tareas

1. Usar Swagger UI para consultar ambos límites y registrar qué producto entra o sale.
2. Probar maxPrice=100: identificar un producto no disponible que aparezca. Comparar con /available.
3. Consultar categoryId=999999 y comprobar primero que no haya coincidencias. Comparar con GET por un ID de producto inexistente.
4. En tu copia de ProductController, mejorar las descripciones @Operation y @Parameter para incluir las conclusiones y elegir un ejemplo distinto al de la demo.
5. Añadir a tu README de entrega una tabla de peticiones y resultados reales. No cambiar consultas, validaciones o servicios para que coincidan con una predicción incorrecta.

### Pruebas y aceptación

| Caso | Resultado esperado con los datos semilla |
| --- | --- |
| maxPrice=89.90 | Incluye Teclado de 89.90 |
| maxPrice=89.89 | Excluye ese Teclado |
| maxPrice=100 | Puede incluir productos no disponibles, como Mouse |
| Categoría sin coincidencias | 200 y [] |
| Producto inexistente por ID | 404 |
| maxPrice=texto | 400 |

**Depuración:** si un dato semilla fue modificado en tu entorno, registrar sus valores actuales y elegir otro límite verificable; no vaciar ni restaurar tablas para forzar el ejemplo.

**Mejora y entrega:** texto documental que explique los filtros por sí solo, más evidencias de límite inclusivo, disponibilidad independiente y un error.

## Lab 3 — Auditar documentación y respuestas reales

**Estimación: 25–30 minutos. No requiere el lab 1.**

Problema: una documentación puede cargar correctamente y aun así afirmar algo falso.

### Análisis y diseño

Elegir dos afirmaciones de la demo: POST exige los cuatro campos, devuelve 201 y Location; PUT sustituye todos los campos; DELETE devuelve 204 sin cuerpo; category es un objeto de salida.

### Tareas

1. Consultar /v3/api-docs y localizar la operación, su respuesta y el esquema relacionado. Registrar las claves que sustentan las dos afirmaciones elegidas.
2. Ejecutar las peticiones correspondientes en Swagger UI y contrastar el resultado con el documento. Usar solo productos propios.
3. Provocar un fallo con un PUT incompleto y comprobar que no cambia el producto almacenado.
4. Introducir temporalmente una discrepancia documental en @Schema: por ejemplo describir categoryId como el nombre textual de la categoría. Reiniciar y mostrar por qué ese texto contradice el tipo y el comportamiento.
5. Corregir la descripción, reiniciar y repetir la verificación. No modificar el tipo Java ni la lógica del servicio.
6. Eliminar los productos propios creados durante el ejercicio.

### Pruebas y aceptación

| Caso | Evidencia |
| --- | --- |
| Afirmación de éxito | Petición, estado, cuerpo y/o encabezado real |
| PUT incompleto | 400 y consulta posterior sin cambios |
| Discrepancia temporal | Texto incorrecto, hipótesis y contraste con el tipo/cuerpo |
| Corrección | Documento actualizado y comprobación repetida |

**Depuración:** si el texto anterior permanece, comprobar qué demo está ejecutándose y reiniciar. **Mejora:** proponer una comprobación automática que detecte una de las discrepancias; implementarla es opcional.

## Entrega común

- Archivos modificados de tu copia de trabajo y README breve con decisiones.
- Peticiones reproducibles, datos usados, resultados esperados y resultados obtenidos.
- Un registro de depuración: síntoma, hipótesis, causa, corrección y repetición.
- No entregar target/, IDE, credenciales ni soluciones ajenas.

Aplicar las [normas y rúbrica del curso](../../../README.md#normas-de-laboratorios). El docente indicará el plazo de entrega. No se requieren seguridad, manejo global de errores ni nuevos modelos empresariales.
