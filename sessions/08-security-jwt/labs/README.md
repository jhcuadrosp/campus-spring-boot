# Laboratorios — Sesión 08: practicar autenticación JWT

Trabaja sobre la demo de esta sesión, sin crear otro proyecto ni modificar sesiones anteriores. Ya estudiaste login, Bearer, identidad, expiración, ProblemDetail y consumo desde JavaScript. Los tres labs no incluyen soluciones. El CRUD de categorías ya está implementado; no se pide repetirlo.

Avanza en el tiempo sobrante del bloque práctico de 60 minutos y continúa en casa. Las estimaciones siguientes son de trabajo individual, no bloques adicionales de clase.

## Lab 1 — Información de la sesión (básico, 20 minutos)

**Problema:** la persona autenticada quiere reconocer con qué cuenta y emisor está trabajando.

1. Localiza UserResponse y el endpoint `/api/auth/me`.
2. Amplía el DTO para incluir el emisor y la fecha de expiración del JWT validado. Decide y documenta cómo representarás esa fecha.
3. Consulta los claims desde la autenticación validada por Spring; investiga `@AuthenticationPrincipal Jwt` y explica su procedencia. No decodifiques un token sin verificar en el controller.
4. Conserva username. No devuelvas el token completo, contraseñas ni la clave de firma.
5. Documenta los nuevos campos en OpenAPI.

| Caso | Resultado esperado |
| --- | --- |
| Token válido | 200 con username, emisor y expiración coherentes con el token |
| Sin token | 401; no se obtiene identidad |
| Token alterado | 401; no se aceptan los claims modificados |

**Pista:** la autenticación ya contiene un principal JWT. Diferencia sus claims de los datos recibidos originalmente en LoginRequest.

**Entrega:** archivos cambiados, respuesta de ejemplo con datos ficticios y explicación de por qué no basta leer el payload sin validar la firma.

## Lab 2 — Caducidad y corrección del fallo (básico, 20 minutos)

**Problema:** una sesión que funcionaba deja de permitir operaciones después de un tiempo.

1. Configura localmente `COMMERCE_JWT_TTL_SECONDS=30` y reinicia la demo. No cambies el valor compartido del repositorio.
2. Inicia sesión y consulta `/api/auth/me` antes de expirar.
3. Conserva ese token localmente para la prueba; espera hasta superar su expiración y repite la consulta.
4. Inicia sesión otra vez y compara `iat`, `exp` e `expiresIn`. Describe sus unidades.
5. Restaura el valor de 900 segundos y reinicia. Explica por qué cambiar la duración configurada no modifica un token ya emitido.

| Caso | Resultado esperado |
| --- | --- |
| Token recién emitido | 200 |
| Mismo token después de expirar | 401 |
| Nuevo login y nuevo token | 200 |

**Depuración:** registra hora de emisión, momento de cada petición, status y detail. La demo usa margen de reloj cero. No incluyas tokens completos en la entrega.

**Mejora:** explica qué debe hacer el frontend ante 401 y por qué no debe repetir indefinidamente la misma petición.

## Lab 3 — Aviso anticipado de expiración (intermedio, 30 minutos)

**Problema:** el panel informa la expiración al intentar una operación. Añade un aviso anticipado para que el usuario comprenda la duración de su sesión.

1. Lee `expiresIn` de la respuesta de login y muestra el tiempo restante en el panel.
2. Actualiza el aviso sin recargar la página. Al llegar a cero, limpia la sesión local y muestra un mensaje comprensible.
3. Al cerrar sesión o iniciar otra, cancela el temporizador anterior para evitar avisos duplicados.
4. Mantén el manejo de 401 del backend: el reloj del navegador sirve para la experiencia de usuario, no sustituye a JwtDecoder.
5. No guardes el token en localStorage ni agregues refresh tokens.

| Caso | Resultado esperado |
| --- | --- |
| Login válido | Aviso con duración decreciente |
| Cerrar sesión y volver a entrar | Solo un temporizador activo |
| Token rechazado antes de la cuenta atrás | Se respeta el 401 y se limpia la sesión |
| Recargar la página | Se requiere login, como en la demo |

**Pistas:** separa la gestión del temporizador de las peticiones; revisa `setInterval` y `clearInterval`. Prueba con duración local corta.

**Entrega común:** breve descripción del problema, archivos modificados, evidencia de un caso válido y uno fallido, causa y corrección de un fallo y una mejora razonada. No publiques credenciales, claves ni tokens reales. Aplica las [normas del curso](../../../README.md#normas-de-laboratorios).
