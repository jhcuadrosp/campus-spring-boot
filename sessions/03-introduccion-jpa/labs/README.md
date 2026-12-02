# Laboratorios — Sesión 03

Tres retos complementarios sobre la **misma demo de sesión 03**, sin otro proyecto ni nuevas entidades. Estos enunciados no incluyen soluciones. Trabajar en los minutos restantes del bloque práctico de 60 minutos y continuar en casa; el docente indicará el plazo.

## Punto de partida y diferencia con la clase

En clase se implementaron listado, detalle por ID, filtro por categoryId, JPQL de productos disponibles y SQL nativo de precio máximo. Los labs agregan **otras consultas**, aprovechando Product y Category.

| Lab | Capacidad nueva | Técnica |
| --- | --- | --- |
| 1 | Buscar productos por nombre exacto | Consulta derivada |
| 2 | Buscar productos por nombre de categoría | JPQL y navegación de la relación |
| 3 | Buscar productos dentro de un rango de precios | SQL nativo con dos parámetros |

Preparar la [demo](../demo/README.md) y sus scripts en commerce_s03. Conservar las categorías 1–3 y productos 1–6. Usar datos ficticios; no agregar POST, PUT, DELETE, DTO, seguridad, dependencias ni relaciones bidireccionales.

Los tres ejercicios amplían **ProductRepository, ProductService y ProductController**. No es necesario crear clases. Mantener DI por constructor y las rutas existentes. Seguir **Problema → Análisis → Diseño → Implementación → Pruebas → Depuración → Mejora**.

## Lab 1 — Buscar un producto por su nombre (básico, 15–20 minutos)

**Problema:** un vendedor conoce el nombre del artículo, pero no su ID.

**Análisis y diseño:** el nombre no es único; la respuesta debe ser una lista, aunque encuentre un solo registro.

**Tareas:**

1. En **ProductRepository**, declarar **findByNameOrderByIdAsc**, que reciba String name y devuelva List<Product>. Utilizar una consulta derivada, sin @Query.
2. En **ProductService**, crear **findProductsByName** para delegar esa búsqueda.
3. En **ProductController**, crear un método con **@GetMapping("/by-name")** y **@RequestParam("name")** obligatorio.
4. Exponer GET **/api/products/by-name?name=Teclado**. Retornar la lista del servicio, sin construir respuestas fijas.
5. Comparar el resultado con una consulta SQL escrita por ti en Workbench.
6. Añadir un comentario que explique por qué no se retorna un único Product.

| Petición GET | Resultado esperado con la semilla |
| --- | --- |
| /api/products/by-name?name=Teclado | 200; lista con ID 1 |
| /api/products/by-name?name=Mouse | 200; lista con ID 2 |
| /api/products/by-name?name=ProductoInexistente | 200; [] |
| /api/products/by-name | 400; falta el parámetro |

La comparación sigue las reglas de texto de MySQL; no se exige distinguir mayúsculas ni acentos. Un nombre inexistente no provoca 404 porque se busca en una colección.

**Depuración:** revisar que el nombre del método corresponda a la propiedad Java name. **Mejora:** explicar qué devolvería la API si hubiera dos productos con el mismo nombre, sin modificar la semilla.

## Lab 2 — Consultar por nombre de categoría (intermedio, 20–30 minutos)

**Problema:** el encargado quiere ver los productos de Audio sin conocer el ID de esa categoría.

**Análisis y diseño:** Product tiene una propiedad category que referencia Category; esta última tiene name. Diferenciar navegar esa relación en JPQL de usar category_id en SQL.

**Tareas:**

1. En **ProductRepository**, declarar **findProductsByCategoryName**, con parámetro String categoryName y retorno List<Product>.
2. Anotarlo con **@Query** para escribir una consulta **JPQL** que seleccione productos cuyo nombre de categoría coincida con el recibido. Ordenar por ID del producto.
3. Utilizar un parámetro nombrado y **@Param("categoryName")**. Escribir la consulta tú mismo usando la entidad Product y la ruta de atributos category.name.
4. Agregar **findProductsByCategoryName** en el servicio y delegar al repositorio.
5. Crear en el controller un GET **/api/products/by-category-name?name=Audio**, con **@RequestParam("name")**.
6. Comprobar que cada resultado incluya su categoría y contrastarlo con un JOIN escrito por ti en Workbench.

| Petición GET | Resultado esperado con la semilla |
| --- | --- |
| /api/products/by-category-name?name=Audio | 200; IDs 3 y 4 |
| /api/products/by-category-name?name=Almacenamiento | 200; IDs 5 y 6 |
| /api/products/by-category-name?name=CategoriaInexistente | 200; [] |
| /api/products/by-category-name | 400 |

**Pistas:** @RequestParam obtiene name desde HTTP; @Param vincula categoryName dentro de la consulta. No tienen que llamarse igual entre capas, pero cada anotación debe coincidir con el nombre que utiliza en su propia capa. JPQL utiliza nombres Java, no products ni category_id.

**Depuración:** observar el SQL generado y comprobar que el filtro realmente se aplica a la categoría. **Mejora:** explicar por qué este ejercicio no requiere agregar una colección de productos dentro de Category.

## Lab 3 — Catálogo dentro de un presupuesto (intermedio, 25–30 minutos)

**Problema:** un comprador desea artículos cuyo precio esté entre un mínimo y un máximo.

**Análisis y diseño:** el filtro incluye ambos extremos y considera todos los productos, disponibles o no. Se devuelve una lista ordenada por ID.

**Tareas:**

1. En **ProductRepository**, declarar **findProductsInPriceRange** con dos argumentos BigDecimal: minPrice y maxPrice; retorno List<Product>.
2. Anotar el método con **@Query**, habilitar **nativeQuery=true** y escribir SQL que seleccione las columnas necesarias para reconstruir Product, incluida category_id.
3. Aplicar un límite inferior y uno superior inclusivos; vincular los argumentos con **@Param("minPrice")** y **@Param("maxPrice")**. No concatenar valores en SQL.
4. Agregar el método correspondiente en el servicio.
5. Exponer **GET /api/products/by-price-range?minPrice=40&maxPrice=100**, con dos **@RequestParam** obligatorios de tipo BigDecimal.
6. Comparar las respuestas con SQL en Workbench y verificar que los endpoints de clase sigan funcionando.

| Petición GET | Resultado esperado con la semilla |
| --- | --- |
| /api/products/by-price-range?minPrice=40&maxPrice=100 | 200; IDs 1 y 2 |
| /api/products/by-price-range?minPrice=89.90&maxPrice=89.90 | 200; ID 1, límites inclusivos |
| /api/products/by-price-range?minPrice=500&maxPrice=600 | 200; [] |
| /api/products/by-price-range?minPrice=100&maxPrice=40 | 200; [], ningún precio satisface ambas condiciones |
| /api/products/by-price-range?minPrice=abc&maxPrice=100 | 400; conversión inválida |
| /api/products/by-price-range?minPrice=40 | 400; falta maxPrice |

Para este nivel, no agregar validación de negocio del orden de los límites ni un manejador de errores. El caso invertido se resuelve por la condición de búsqueda. Usar punto decimal y no enviar body.

**Depuración:** si se excluyen los extremos, revisar los operadores de comparación; si falla el mapeo, revisar las columnas seleccionadas. **Mejora:** explicar la diferencia entre esta consulta nativa y la JPQL del lab 2.

## Entrega

Entregar cambios de los tres labs en la demo y un registro breve con: predicción, método y URL, estado HTTP, datos observados, SQL de contraste y un fallo diagnosticado con su corrección. No se exigen pruebas automatizadas nuevas. No incluir credenciales, target/ ni archivos de IDE.

Aplicar la [rúbrica del curso](../../../README.md#evaluación-orientativa): cumplimiento 40 %, pruebas y evidencia 25 %, claridad 20 % y depuración/mejora 15 %. Anotar el último paso completado para reanudar en casa.
