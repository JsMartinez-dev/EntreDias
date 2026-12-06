# Plan de implementación

El alcance de producto sigue SPEC-00 a SPEC-08. Orden de trabajo y criterios de cierre para el árbol auditado el 5 de diciembre de 2026.

| Orden | Módulo y subtareas | Depende de | Regla y criterio de aceptación | Estado actual |
|---|---|---|---|---|
| 1 | Configuración e identidad. Separar sesión, repositorio, hashing, alta, login y recuperación. Corregir credenciales en Compose e IDE. | V1–V3 | Correo único sin distinción de mayúsculas, bcrypt hasta 72 bytes, rotación de llave y revocación por época. La cuenta A nunca autoriza operaciones como B. | Implementada y verificada con dos cuentas y dos réplicas. |
| 2 | Calendario y contenido. Separar casos de uso, reglas de fecha, versión, tipo y referencias, controladores y adaptadores. | 1 | Crear un año con doce meses en un commit. Conservar las rutas, el JSON, la edición parcial y las ocho clases de ficha. Rechazar referencias ajenas y escritura obsoleta. | Implementada y verificada en el flujo integrado. |
| 3 | Papelera. Separar borrar, listar, restaurar y purgar. Bloquear padres antes de cambiar hijos y añadir índices mediante Flyway. | 2 | La ficha pertenece al mes activo. Restaurar antes de siete días conserva los hijos. Purga y restauración concurrentes dejan un resultado coherente. | Verificada, incluida la purga concurrente durante una restauración. |
| 4 | Multimedia. Separar firmas, cuota, lectura, almacenamiento y limpieza. Revalidar referencias bajo bloqueo y tratar fallos entre R2 y SQL. | 1–3 | Límite de 10 MiB por imagen, 25 MiB por audio y 512 MiB por cuenta. Lectura local parcial o redirección privada por cinco minutos. Conservar recursos referenciados incluso en papelera. | Verificada en PostgreSQL y en S3 local con el SDK real. En Cloudflare R2 se confirmó acceso al bucket mediante `HeadBucket`. Las operaciones con objetos reales siguen pendientes de ensayo. |
| 5 | Contrato y cliente. Uniformar errores y completar OpenAPI. Corregir confirmación de autosave al fallar IndexedDB. | 1–4 | React recibe los mismos campos en éxito y códigos HTTP estables. Una edición solo aparece guardada tras confirmación. | Implementada. Contrato descrito, rechazo de versión ausente comprobado y fallo de IndexedDB cubierto en navegador. |
| 6 | Aceptación local. Hacer independiente la prueba con dos cuentas. Compilar Java y React, migrar PostgreSQL aislado y ejecutar flujos del navegador y API. | 1–5 | Año, escritura, foto, audio Range, conflicto, papelera, resumen, reconexión y recuperación de cuenta funcionan con datos ficticios. | Verificada localmente. CI configurada para repetir las pruebas Java sobre PostgreSQL. |
| 7 | Operación y escala. Ensayar copia/restauración local y R2, medir consultas y cuota, decidir sesiones distribuidas y límite por proxy; validar experiencia con la usuaria. | 6 | Misma cuenta tras cambiar de réplica, restauración comprobada de datos y objetos, objetivos de carga acordados y aceptación funcional registrada. | Verificados dos procesos, copia local, contenedor HTTPS, proxy, trabajo de mantenimiento y carga sintética. Pendientes el calendario del alojamiento, la restauración entre buckets de Cloudflare y la aceptación personal. |

## Dependencias de código y verificación

Las operaciones REST reciben al propietario desde la sesión. Los servicios dependen de interfaces internas. Los adaptadores mantienen los bloqueos SQL y la transacción abarca lectura de referencias y escritura. Los mappers conservan las claves públicas como `deleted_at` y las URL relativas de medios. Las migraciones ya aplicadas conservan su checksum. El cliente sigue utilizando `/api/v1` en el mismo origen.

Ejecutar `mvn -f backend/pom.xml clean package` con Java 25 o compatible, `npm run build` en frontend y `npm test` con TEST_URL apuntando exclusivamente a la instancia aislada. Registrar resultados, limitaciones y subtareas abiertas antes de cerrar cada fila.

## Evidencia de la primera refactorización

| Verificación | Resultado y alcance |
|---|---|
| Backend y migraciones | Java 25, Spring Boot 4.2.0 y PostgreSQL 17.6. Maven empaquetó el JAR. Cuatro pruebas JUnit ejecutadas sin omisiones con JOURNAL_DB_TESTS=true. La actualización desde V3 conservó el UUID, la versión y el contenido de una ficha, y los bytes de un medio anterior. |
| Concurrencia y mantenimiento | Dos editores con la misma versión producen un éxito y un conflicto. Un medio recuperable sobrevive a la limpieza, un huérfano caducado se elimina y un mes purgado conserva su identidad temporal. Una subida remota interrumpida queda invisible. Un fallo de borrado deja una operación reintentable, ensayada con almacenamiento simulado. |
| Identidad y cliente | Dos procesos Java comparten la sesión en PostgreSQL. Tras cerrar sesión en uno, el otro rechaza la cookie anterior. Playwright cubre registro, recuperación de un uso, pertenencia de medios, conflicto de versión, papelera, pérdida de conexión, error de IndexedDB y cierre de sesión entre pestañas. |
| Contratos | 16 rutas de OpenAPI con referencias internas resueltas. El frontend conserva los cuerpos y métodos existentes. El modo API y el modo web se sirven desde la misma aplicación con configuración de recursos distinta. |
| Arquitectura | Dominio y aplicación compilan sin importar Spring, JPA, Jackson, AWS ni los adaptadores externos. Los casos de uso se agrupan por identidad, diario y medios. JDBC conserva operaciones PostgreSQL atómicas y la entidad JPA de cuenta se transforma en un modelo interno. |
| Cadena de suministro | OSV devolvió cero coincidencias para los 117 artefactos Maven de runtime consultados tras la actualización. npm audit --omit=dev devolvió cero avisos para el lockfile final. La auditoría corresponde al 5 de diciembre de 2026. |
| Operación | Copia y restauración de datos ficticios en otra base del clúster de pruebas, con comparación de recuentos y huellas de fichas y binarios. Compose superó la validación de configuración. El motor Linux de Docker Desktop estaba detenido y la imagen queda pendiente de ejecución. |

## Siguiente fase de implementación y aceptación

En el último ensayo de copia se recuperaron 13 cuentas ficticias, 144 tableros, 44 fichas y 12 medios. Se compararon las huellas de documentos y binarios y se comprobó que la base restaurada tenía cero sesiones. El último build de React pasó las dos pruebas Playwright. La cookie emitida en loopback tenía el nombre JSESSIONID y los atributos HttpOnly y SameSite=Strict. Secure requiere HTTPS_ONLY=true en el despliegue.

### Entrega Vala

| Módulo | Cambio y criterio verificado | Estado |
|---|---|---|
| Marca y arranque | PNG original en acceso, navegación, apertura y favicon. Durante la recuperación de sesión y años se muestra solo el logo sobre fondo marfil, con salida por opacidad y reintento en caso de error. | Verificado en Edge a 390, 820 y 1440 px. |
| Edición mensual | Título, descripción, frase, portada, foto pegada y foto de reflexión tienen editores independientes. Los meses anteriores conservan su foto pegada. | Verificados la recarga, los dos destinos de foto y la conservación de un título modificado en otra sesión mediante una API simulada. |
| A02, papelera | Una restauración mantiene el bloqueo del mes mientras una segunda transacción ejecuta la purga. La entrada conserva todo su contenido. | Verificado en PostgreSQL |
| A04 y A12, almacenamiento | El SDK realizó carga, denegación de lectura anónima, Range, URL con duración de 300 s, copia a un segundo bucket privado y restauración con la misma clave. | Verificado en Moto (S3 local). En Cloudflare, `HeadBucket` firmado devolvió HTTP 200 con región `auto`. La consulta se limitó a los metadatos del bucket. |
| A06, proxy | Imagen Docker construida y ejecutada detrás de Nginx con TLS. Registro, cookie Secure/HttpOnly/SameSite=Strict, sesión y limitación por dirección del cliente verificadas. Una cabecera falsa tampoco alteró el limitador al conectar directamente al backend desde un origen sin confianza. | Verificado localmente. Configurar las direcciones del proxy real al desplegar. |
| A10, tablero y referencias | El tablero y el resumen piden una vista ligera; el editor sigue recibiendo el documento entero. Flyway V6 indexa los UUID de los documentos con GIN. La recolección conserva las referencias de fichas recuperables. | Verificado con datos previos y nuevos |
| A16, memoria de audio | El lector local salta al desplazamiento solicitado y trae porciones de hasta 128 KiB desde PostgreSQL. La infraestructura comprueba propietario, id y estado en cada lectura; MVC conserva Range y las respuestas multipart. | Verificado con rangos desde distintos desplazamientos |
| Retención | El mismo JAR admite `--maintenance`, realiza purga y recolección por lotes, y termina sin abrir HTTP. | Ejecución aislada con salida 0. Falta programarlo en el alojamiento y acordar la demora máxima. |
| Aceptación | Pruebas automatizadas de sesión, aislamiento, editor, reconexión, migración, concurrencia, navegación y apertura. | El uso con diarios reales y la aprobación de la experiencia corresponden a la usuaria. |

### Medición local

Cuatro cuentas sintéticas, cada una con 250 escritos de 2 KiB en un mes y un audio de 8 MiB. En la misma ejecución se calentó cada ruta y se lanzaron 32 solicitudes con ocho en paralelo. Los tiempos incluyen red local, autenticación, PostgreSQL y lectura por el cliente. Se usaron Java 25, heap máximo de 256 MiB y PostgreSQL 17 en Docker.

| Lectura | Bytes por respuesta | Mediana | Percentil 95 |
|---|---:|---:|---:|
| Mes completo | 535 786 | 286 ms | 415 ms |
| Portada del mismo mes | 21 536 | 94 ms | 182 ms |
| Rango de audio | 65 536 | 410 ms | 786 ms |

La portada transfirió un 96 % menos en esta muestra. Conservamos el contrato completo para los editores y los clientes anteriores. Repetir con la distribución de documentos y concurrencia del alojamiento antes de fijar un objetivo de servicio o paginar. En un ensayo separado de 64 rangos con ocho peticiones simultáneas, el heap usado observado pasó de 46 939 a 50 955 KiB y el máximo de memoria residente del proceso observado fue 189,5 MiB. Son muestras del proceso completo en este equipo.

### Próxima aceptación

Las seis pruebas Java pasaron con PostgreSQL y S3 local. Las siete pruebas Playwright pasaron en la verificación local. La prueba de reproducción también pasó con el adaptador S3 y una redirección firmada. Esta última abrió el mismo mes desde dos contextos de navegador independientes, comprobó avance y búsqueda del audio durante la navegación y verificó que cerrar una sesión conserva la otra.

1. Acordar un origen y un destino privados para el ensayo de escritura, copia y restauración en Cloudflare. El acceso de lectura al bucket facilitado ya está verificado. Comprobar también el rechazo de una URL vencida por el proveedor.
2. Aplicar el perfil de proxy y programar el trabajo de retención en la topología elegida. Verificar monitoreo, presupuesto y tiempo real de recuperación.
3. Probar la experiencia final en los dispositivos de uso habitual y acordar el volumen objetivo con la usuaria.

La actualización de Spring Boot sustituyó los módulos web, de sesión y de Flyway por sus starters y migró los dos adaptadores JSON a Jackson 3. La sesión sigue usando la cookie JSESSIONID y el esquema de PostgreSQL lo gestiona Flyway. [Guía de migración de Spring Boot](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide) · [Spring Session JDBC](https://docs.spring.io/spring-session/reference/configuration/jdbc.html)
