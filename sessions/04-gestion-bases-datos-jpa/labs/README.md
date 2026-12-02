# Laboratorios — Sesión 04

Tres ejercicios sobre la **misma demo de sesión 04**, sin crear otro proyecto. Se proporcionan pasos y criterios, sin soluciones. Usar el tiempo que sobre del bloque práctico de 60 minutos y continuar en casa. El docente indicará fecha de entrega.

## Repaso y preparación

ProductRequest transporta datos del JSON; Product representa una entidad persistente. @RequestBody recibe la entrada, el servicio comprueba los datos y la categoría, y @Transactional delimita la escritura. POST crea, PUT reemplaza los campos editables y DELETE elimina por ID.

Preparar la [demo](../demo/README.md), commerce_s04 y Postman. Usar datos ficticios y productos creados por ti; conservar los registros semilla. No agregar dependencias, DTO de salida, PATCH, seguridad ni nuevas entidades.

Seguir **Problema → Análisis → Diseño → Implementación → Pruebas → Depuración → Mejora** en cada ejercicio.

## Lab 1 — Publicar y retirar un producto (básico, 15–20 minutos)

**Problema:** un encargado debe registrar un accesorio y comprobar todo su ciclo de vida.

**Análisis:** elegir una categoría existente y cuatro datos válidos. Identificar qué valor genera MySQL y por qué no va en ProductRequest.

**Tareas:**

1. Consultar GET /api/categories y escoger una categoría.
2. Preparar un POST con name, price, available y categoryId; registrar estado, ID y Location.
3. Consultar ese ID mediante GET y contrastarlo con SQL en Workbench.
4. Enviar PUT con los cuatro campos, cambiando nombre y precio; comprobar que conserva su ID.
5. Eliminarlo con DELETE sin body y comprobar que un GET posterior devuelve 404.
6. Anotar cuándo intervienen controller, DTO, servicio, repositorio y entidad.

**Criterios:** POST 201, GET y PUT 200, DELETE 204 y GET posterior 404. La categoría permanece.

**Depuración:** si falla una petición, revisar método, URL, Content-Type y campos antes de cambiar Java. **Mejora:** documentar cómo evitar crear duplicados al repetir POST.

## Lab 2 — Actualización incompleta y categoría inválida (básico, 20 minutos)

**Problema:** una petición incorrecta no debe modificar parcialmente el catálogo.

**Diseño:** crear un producto propio, guardar su estado inicial y predecir el resultado de cada petición. No es necesario crear otra clase.

**Tareas:**

1. Enviar PUT con solo price; explicar por qué este contrato requiere los demás campos.
2. Enviar PUT completo con categoría positiva inexistente.
3. Repetir con available omitido y luego con available=false.
4. Después de cada rechazo, consultar el producto y comparar sus cuatro datos con el estado anterior.
5. Identificar en ProductService la comprobación responsable y colocar un breakpoint.
6. Corregir la petición y limpiar al finalizar únicamente tu producto.

| Caso | Resultado esperado |
| --- | --- |
| PUT solo con price | 400; fila sin cambios |
| Categoría inexistente | 404; fila sin cambios |
| available omitido | 400 |
| Cuerpo completo con available=false y categoría válida | 200; disponibilidad false |

**Depuración:** distinguir un rechazo anterior a la escritura de un rollback posterior a enviar SQL. **Mejora:** explicar por qué Boolean en el DTO permite detectar campos omitidos.

## Lab 3 — Regla de precio y comprobación transaccional (intermedio, 25–30 minutos)

**Problema:** la tienda decide que sus productos deben tener un precio estrictamente mayor que cero.

**Análisis y diseño:** localizar validateRequest en ProductService. La demo acepta cero; este lab cambia esa regla tanto para POST como para PUT. No modificar ProductRequest para convertirlo en entidad.

**Tareas:**

1. Ajustar la comprobación de precio en **validateRequest**, conservando máximo y número de decimales. No duplicar la regla en el controller.
2. Mantener el rechazo con **ResponseStatusException** y estado **400**. No agregar un manejador global.
3. Probar POST con cero, negativo y positivo.
4. Crear un producto propio con precio positivo. Probar PUT completo con precio cero y comprobar que no cambia su valor anterior.
5. Añadir en **ProductServiceTest** un método con **@Test**, siguiendo las pruebas existentes, que compruebe el rechazo de precio cero. No se requiere una nueva biblioteca.
6. Ejecutar la prueba docente **rollsBackEvenAfterSqlWasSentToMySql** y explicar sus cinco pasos con tus palabras; no copiar TransactionTemplate al código del servicio.
7. Eliminar tu producto de práctica y registrar los resultados de Maven.

**Criterios:** cero y negativo devuelven 400; precio positivo válido permite 201/200; PUT rechazado conserva datos; prueba de rollback pasa y no deja su producto. La regla se aplica desde el servicio y las demás rutas funcionan.

**Pistas:** comparar BigDecimal sin convertirlo a double. No confundir una prueba unitaria con Mockito con una transacción real. **Mejora:** explicar qué aportaría un DTO de salida en una sesión posterior.

## Entrega

Entregar cambios del lab 3 y un registro de los tres ejercicios: petición y body, estado, respuesta, consulta de verificación, síntoma de un fallo, causa, corrección y repetición. Documentar los IDs propios usados y su limpieza. No entregar credenciales, archivos del IDE ni target/.

Aplicar la [rúbrica del curso](../../../README.md#evaluación-orientativa): funcionalidad 40 %, comprobaciones 25 %, claridad 20 % y depuración/mejora 15 %. No hay un plazo implícito por terminar la clase; acordarlo con el docente.
