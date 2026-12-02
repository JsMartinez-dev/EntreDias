# API del diario

Prefijo `/api/v1`. El cliente usa la cookie de sesión y el encabezado `X-Entre-Dias: journal` para las escrituras. El encabezado `X-Journal-Owner` vincula una pestaña a su cuenta. Las fechas de contenido usan YYYY-MM-DD y corresponden al mes abierto. La versión inicial para una nueva ficha es 0. Un PUT correcto devuelve el nuevo número de versión.

| Método | Ruta | Resultado |
|---|---|---|
| GET | /health | Disponibilidad de la base |
| POST | /register | Alta con email, password y code de invitación. Devuelve id y llave de recuperación |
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
