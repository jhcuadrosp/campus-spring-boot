# Laboratorios 09 — Roles y orígenes

Trabaja sobre el [backend y frontend de la demo](../demo/README.md). Crea una categoría propia y conserva su ID para la limpieza. Empieza en el tiempo que sobre del bloque práctico de 60 minutos y continúa en casa. Entrega una tabla con petición, identidad u origen, resultado esperado, resultado observado y explicación. Omite contraseñas y tokens en las capturas.

### 1. ¿Quién puede cambiar el nombre? · 15 minutos

Una categoría tiene un nombre incorrecto. Créala como ADMIN, predice el resultado de editarla con cada cuenta y usa el mismo PUT para comparar. Tras el intento de CUSTOMER, consulta el recurso por GET y registra el nombre almacenado. Después repite como ADMIN y vuelve a consultar. Explica por qué un 403 deja el registro intacto. Entrega los dos estados y las dos lecturas. Elimina tu categoría vacía al terminar.

### 2. Un segundo equipo de frontend · 20 minutos

Amplía la lista de orígenes permitidos para aceptar también el puerto 5501 sin perder 5500. Antes de editar, intenta el login desde 5501 y registra el preflight. Localiza la configuración en el backend, introduce el segundo origen explícito, reinicia y repite desde ambos puertos. Comprueba desde un tercer puerto que el navegador sigue rechazando el acceso. Entrega los encabezados relevantes y distingue el puerto de Live Server del puerto de la API. Restaura los valores de clase.

### 3. Diagnosticar una sesión · 20 minutos

Mejora los avisos del cliente HTTP de la tienda. Una sesión vencida debe invitar a iniciar sesión, una denegación de permisos debe conservar la sesión y un fallo sin respuesta accesible debe sugerir comprobar conexión y origen. Usa Network para distinguir un 403 con ProblemDetail de un preflight rechazado. Para provocar el 403 utiliza un JWT CUSTOMER en una escritura desde el frontend de práctica. Comprueba que el catálogo sigue accesible. Entrega un ejemplo reproducible por caso y explica por qué JavaScript por sí solo no siempre puede distinguir CORS de una caída de red.
