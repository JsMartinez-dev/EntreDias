# API del diario

Prefijo `/api/v1`. El cliente usa la cookie de sesión y el encabezado `X-Entre-Dias: journal` para las escrituras. El encabezado `X-Journal-Owner` vincula una pestaña a su cuenta. Las fechas de contenido usan YYYY-MM-DD y corresponden al mes abierto. La versión inicial para una nueva ficha es 0. Un PUT correcto devuelve el nuevo número de versión.

| Método | Ruta | Resultado |
|---|---|---|
| GET | /health | Disponibilidad de la base |
| POST | /register | Alta con name, email y password. Devuelve id y llave de recuperación |
| POST | /login | Sesión privada con email y password |
| POST | /recover | Nueva contraseña con llave de un uso y rotación de llave |
| GET / POST | /me · /logout | Identidad actual y cierre de sesión |
| GET / POST | /years · /years/{year} | Años propios o creación atómica de doce meses |
| GET | /years/{year} | Vista anual |
| GET / PUT / DELETE | /boards/{year}/{month} | Leer, editar metadatos o enviar a papelera |
| PUT | /boards/{year}/{month}/items/{uuid} | Crear o editar ficha con kind, content y version |
| DELETE | /items/{uuid} | Enviar ficha a papelera |
| GET | /trash | Recursos recuperables |
| POST | /trash/items/{uuid} · /trash/boards/{year}/{month} | Recuperar recurso |
| POST / GET | /media · /media/{uuid} | Subida multipart con campo file o lectura privada con rango |

Las fichas usan entry, memory, photo, track, favorite, learning, goal o page. El título y notas son texto, blocks contiene el documento BlockNote, image y url apuntan a medios de la misma cuenta. Se devuelve 401 si falta la sesión válida, 403 para códigos inválidos, 404 para recursos inaccesibles, 409 para colisiones de versión, 413 para límites de volumen, 415 para el tipo de archivo y 422 para contenido inválido.


La definición para herramientas está en [OpenAPI 3.1](openapi.json).

La portada del mes utiliza `GET /boards/{year}/{month}?overview=true`. Para fichas de escritos y páginas devuelve solo el título. El documento mensual de «Mi diario» se guarda en `content.blocks` del tablero y se lee con la ruta completa. La reflexión se guarda como `content.reflectionText` con un máximo de 500 caracteres.

`DELETE /boards/{year}/{month}/content?version=...` elimina definitivamente el contenido del tablero y sus fichas activas y en papelera. El mes mantiene su identificador y permanece activo. Cada vaciado incrementa `resetVersion`, que acompaña las ediciones del mes para rechazar borradores anteriores al vaciado.

Las respuestas de error de aplicación usan `application/problem+json` con `status`, `title` y `code`. Los códigos de dominio son INVALID_INPUT, UNAUTHENTICATED, FORBIDDEN, NOT_FOUND, CONFLICT, TOO_LARGE, UNSUPPORTED_MEDIA, RATE_LIMITED y STORAGE_UNAVAILABLE. Los errores de protocolo manejados por MVC llevan el código HTTP seguido de un guion bajo y el estado numérico. En las ediciones se exige una versión no negativa. Las altas de ficha admiten el mismo UUID en diarios distintos.

La cookie JSESSIONID identifica una sesión compartida en PostgreSQL. La recuperación invalida las sesiones previas mediante la época de la cuenta. La lectura multimedia local admite 200 y 206. La lectura remota devuelve 307 con una URL temporal y comprueba primero la propiedad.
