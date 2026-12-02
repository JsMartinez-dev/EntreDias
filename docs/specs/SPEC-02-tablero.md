# SPEC-02 — Organización temporal y tablero mensual

**Versión 0.2 · Requisitos funcionales levantados (21 respuestas) · Implementación local del MVP.**

## Objetivo y alcance
Crear años manualmente, inicializar doce tableros mensuales con layout fijo y permitir documentar cualquier época. Actor: usuaria autenticada. Dependencias: SPEC-00 y 01; multimedia real depende de 03, diario de 04 y demás contenidos de 05–08. Este spec implementa navegación, estructura, metadatos, páginas personalizadas y contratos de integración; no duplica la lógica de los módulos futuros.

## Registro de respuestas y reglas funcionales

| ID | Pregunta / decisión confirmada |
|---|---|
| RF-02-01 | Crear año manualmente; generar doce meses de manera automática y atómica. |
| RF-02-02 | Permitir años y meses pasados. |
| RF-02-03 | Permitir años y meses futuros. |
| RF-02-04 | Año como agrupador; no tablero anual editable. Vista de navegación con doce meses y sus vistas previas/resúmenes disponibles. Retrospectiva anual se define después. |
| RF-02-05 | Primer acceso sin años: bienvenida con botón «Iniciar un recuerdo», selector de año y navegación a vista anual tras creación. Accesos siguientes: mes actual o último trabajado. |
| RF-02-06 | Mostrar todas las secciones predeterminadas listadas abajo. |
| RF-02-07 | Abrir cada apartado en página independiente con flecha de regreso al tablero de origen. |
| RF-02-08 | Layout fijo, tamaños y distribución según diseño Google Stitch suministrado por los usuarios cuando esté disponible. No arrastrar ni redimensionar. |
| RF-02-09 | No ocultar secciones predeterminadas. |
| RF-02-10 | Crear secciones personalizadas por mes. |
| RF-02-11 | Cada tablero nace con estructura predefinida vacía; no duplicación manual de tableros en MVP. |
| RF-02-12 | Guardado automático estilo Notion. |
| RF-02-13 | Editar cualquier mes de cualquier año sin restricción temporal. |
| RF-02-14 | Sin estado de cierre del mes; resumen mediante botón independiente. IA y vídeo como evolución futura. |
| RF-02-15 | Papelera con recuperación de elementos eliminados recientemente. |
| RF-02-16 | Secciones personalizadas como páginas de contenido libre, usando editor por bloques. |
| RF-02-17 | Botones de secciones personalizadas debajo de las predeterminadas. |
| RF-02-18 | Eliminar tablero mensual completo y pequeñas secciones del tablero. |
| RF-02-19 | Retención de papelera de siete días. |
| RF-02-20 | Resumen mensual automático sin IA a partir del contenido del mes; integración con SPEC-08. |
| RF-02-21 | Conservar cambios locales cuando se pierde conexión y sincronizarlos al volver. |

## Estructura predeterminada
Portada editable; título; descripción; frase representativa; playlist; fotografías destacadas; escritos recientes; recuerdos destacados; objetivos e intenciones; favoritos; aprendizajes; resumen mensual; botón de añadir contenido rápido. Botones personalizados al final. Cada bloque vacío muestra estado inicial y acción correspondiente cuando el módulo esté disponible. El diseño de referencia está disponible en referencias/.

## Casos de uso y aceptación

Todos los casos de usuario requieren sesión válida y propiedad del recurso, salvo las operaciones locales durante desconexión de una sesión previamente iniciada. Los errores no deben borrar contenido ni revelar datos ajenos.

### CU-02-01 — Bienvenida
- Precondición: No existen años activos.
- Flujo principal: Abrir la aplicación; pulsar Iniciar un recuerdo; elegir año.
- Criterio de aceptación: Se muestra la bienvenida sin crear datos hasta confirmar.
- Alternativas: Cancelar vuelve a bienvenida.
- Estado: implementado en la aplicación local.

### CU-02-02 — Crear año
- Precondición: Año no registrado.
- Flujo principal: Confirmar año; backend crea año y doce meses en una transacción; abrir vista anual.
- Criterio de aceptación: Hay exactamente doce meses únicos con plantilla vacía; pasado y futuro admitidos.
- Alternativas: Duplicado: recuperar año existente o informar conflicto; fallo revierte todo.
- Estado: implementado en la aplicación local.

### CU-02-03 — Consultar años
- Precondición: Existe al menos un año.
- Flujo principal: Expandir o contraer años en menú lateral.
- Criterio de aceptación: Solo aparecen años propios y meses correspondientes.
- Alternativas: Sin años: bienvenida.
- Estado: implementado en la aplicación local.

### CU-02-04 — Consultar vista anual
- Precondición: Año propio.
- Flujo principal: Seleccionar año; visualizar doce meses con vistas previas y abrir uno.
- Criterio de aceptación: No existe tablero anual editable; meses eliminados se representan sin contenido activo.
- Alternativas: Sin resumen: estado vacío.
- Estado: implementado en la aplicación local.

### CU-02-05 — Consultar tablero
- Precondición: Mes activo propio.
- Flujo principal: Seleccionar mes; cargar metadatos y bloques predeterminados.
- Criterio de aceptación: Se muestran todas las secciones fijas incluso vacías.
- Alternativas: Mes en papelera: no mostrar contenido activo.
- Estado: implementado en la aplicación local.

### CU-02-06 — Editar tablero
- Precondición: Mes activo.
- Flujo principal: Editar título, descripción, frase o portada.
- Criterio de aceptación: Datos persisten tras recarga; portada solo referencia archivo propio disponible (SPEC-03).
- Alternativas: Error: conservar edición pendiente.
- Estado: implementado en la aplicación local.

### CU-02-07 — Navegar a apartado
- Precondición: Tablero abierto.
- Flujo principal: Pulsar acceso; abrir página independiente; volver con flecha.
- Criterio de aceptación: Se conserva año y mes; regreso al tablero de origen.
- Alternativas: Apartado aún no implementado: estado explícito sin simular datos.
- Estado: implementado en la aplicación local.

### CU-02-08 — Crear sección personalizada
- Precondición: Tablero activo.
- Flujo principal: Introducir nombre; crear página de bloques; mostrar botón al final.
- Criterio de aceptación: Solo aparece en su mes; editor libre admite texto, listas e imágenes cuando SPEC-03 esté listo.
- Alternativas: Nombre vacío: validación.
- Estado: implementado en la aplicación local.

### CU-02-09 — Editar sección personalizada
- Precondición: Sección propia activa.
- Flujo principal: Cambiar nombre o editar contenido BlockNote.
- Criterio de aceptación: Cambios persisten y se reflejan en botón y página.
- Alternativas: Conflicto: preservar borrador.
- Estado: implementado en la aplicación local.

### CU-02-10 — Eliminar sección personalizada
- Precondición: Sección propia activa.
- Flujo principal: Confirmar eliminación; mover a papelera.
- Criterio de aceptación: Desaparece del tablero; recuperable siete días.
- Alternativas: Cancelar no modifica datos.
- Estado: implementado en la aplicación local.

### CU-02-11 — Guardar automáticamente
- Precondición: Edición válida.
- Flujo principal: Registrar cambios en IndexedDB; aplicar debounce y enviar cambios versionados.
- Criterio de aceptación: Estado guardando/guardado/pendiente/error; nunca indicar guardado remoto antes de confirmación.
- Alternativas: Desconexión: mantener cola durable local; reintentar al reconectar.
- Estado: implementado en la aplicación local.

### CU-02-12 — Recuperar ubicación
- Precondición: Acceso posterior.
- Flujo principal: Consultar preferencia de último mes; verificar propiedad y existencia.
- Criterio de aceptación: Abre ubicación válida según política de fallback propuesta.
- Alternativas: Si eliminado: buscar mes actual activo o vista anual.
- Estado: implementado en la aplicación local.

### CU-02-13 — Eliminar tablero o contenido
- Precondición: Recurso propio activo.
- Flujo principal: Confirmar borrado; marcar tablero completo o contenido individual como eliminado.
- Criterio de aceptación: Contenido deja de aparecer en vistas activas; papelera muestra fecha límite.
- Alternativas: Bloques fijos conservan su estructura; eliminación de su contenido, no ocultación.
- Estado: implementado en la aplicación local.

### CU-02-14 — Restaurar elemento
- Precondición: Elemento propio eliminado hace menos de siete días.
- Flujo principal: Seleccionar papelera; restaurar; recargar contexto original.
- Criterio de aceptación: Contenido y referencias vuelven sin duplicar el mes.
- Alternativas: Expirado: no restaurable; padre eliminado: restaurarlo primero.
- Estado: implementado en la aplicación local.

### CU-02-15 — Sincronizar cambios pendientes
- Precondición: Cola local y conexión recuperada.
- Flujo principal: Revalidar sesión; enviar cambios por recurso en orden; actualizar versión.
- Criterio de aceptación: Cambios sobreviven recarga del navegador y se sincronizan sin duplicados.
- Alternativas: 409: conservar versión local y remota; no sobrescribir silenciosamente.
- Estado: implementado en la aplicación local.

### CU-02-16 — Consultar resumen
- Precondición: Mes activo.
- Flujo principal: Pulsar resumen; abrir página de retrospectiva.
- Criterio de aceptación: Acceso conserva el contexto; contenido automático sin IA se implementa en SPEC-08.
- Alternativas: Sin contenido: estado vacío; sin cierre de mes.
- Estado: implementado en la aplicación local.

## Decisiones técnicas propuestas (no equivalen a requisitos aprobados)
- PostgreSQL: `journal_years` (unique user_id, year), `monthly_boards` (unique year_id, month_number; CHECK 1–12), `custom_sections` (board_id, title, content JSONB, position), `user_preferences` (last_board_id), `version`, `deleted_at` y `purge_after` según recurso. Identidades UUID. Generación de año y meses en una transacción; protección ante solicitudes concurrentes.
- BlockNote en React: almacenar su JSON de bloques con versión de esquema; imágenes por mediaId estable y resolver URL temporal al renderizar. Validar esquema y propiedad en servidor. No guardar URLs firmadas permanentes ni HTML sin sanitizar.
- TanStack Query para estado remoto, Dexie/IndexedDB para borradores y cola persistente de mutaciones, Zustand para estado UI/audio. Debounce sugerido 700 ms; persistencia local antes de enviar; clave de mutación estable y versión base; reintentos con backoff. Conflictos mediante 409 y revisión manual, no last-write-wins silencioso. No sincronizar bajo otro usuario; proteger y limpiar borradores al cerrar sesión solo después de resolver pendientes. El modo offline integral y subida offline de archivos no están comprometidos.
- Papelera: soft delete, expiración exacta siete días desde borrado (UTC), conservar referencias multimedia hasta purga; tarea programada independiente del escalado a cero, idempotente. Borrado físico de objetos solo si no existen referencias activas o recuperables. No prometer eliminación de copias de seguridad en el mismo plazo.
- Propuesta para conciliar doce meses con borrado: conservar identidad del mes como tombstone mientras está en papelera, impedir recreación duplicada y regenerar plantilla vacía tras purga; restaurar contenido previo si no expiró. Validar esta política con usuarios antes de implementar.
- Propuesta de inicio posterior: último mes activo visitado; si no existe, mes actual si está creado; de lo contrario vista del último año activo o bienvenida. Confirmar prioridad con usuarios.
- Secciones predeterminadas no pueden desaparecer: al borrar contenido se mantiene el componente vacío. Secciones personalizadas sí se eliminan. Confirmar alcance exacto de «pequeñas secciones». Borrado de año completo no aprobado.

## Contratos REST candidatos (no definitivos)
Base `/api/v1`; autenticación obligatoria; errores Problem Details; UUID; PATCH versionado (If-Match/ETag o versión explícita, elegir uno antes de implementar).

| Método y recurso | Finalidad |
|---|---|
| GET /years | Listar años propios |
| POST /years | Crear año y doce meses (`year`) |
| GET /years/{yearId} | Vista anual y meses |
| GET /months/{monthId} | Tablero mensual |
| PATCH /months/{monthId} | Metadatos editables |
| DELETE /months/{monthId} | Mover tablero a papelera |
| GET /months/{monthId}/sections | Listar secciones personalizadas |
| POST /months/{monthId}/sections | Crear sección |
| GET /sections/{sectionId} | Consultar página |
| PATCH /sections/{sectionId} | Actualizar nombre y bloques |
| DELETE /sections/{sectionId} | Mover sección a papelera |
| GET /me/preferences | Consultar última ubicación |
| PATCH /me/preferences | Registrar última ubicación |
| GET /trash | Listar papelera propia |
| POST /trash/{itemId}/restorations | Restaurar elemento |

Los contratos de contenidos de módulos 03–08 se definen en sus specs. Definir DTO, idempotencia y códigos de error detallados en OpenAPI antes de programar.

## Pruebas mínimas
- Given año nuevo, when dos peticiones concurrentes lo crean, then un único año y doce meses, sin estado parcial.
- Given un año de otro usuario, when se consulta o modifica, then 404 sin datos ajenos.
- Given un tablero vacío, when se abre, then todos los bloques predeterminados están visibles y la página personalizada aparece al final tras crearla.
- Given una edición offline, when se recarga y vuelve la conexión con sesión válida, then se conserva y se sincroniza; si hay conflicto no se pierde ninguna versión.
- Given tablero eliminado, when se restaura antes del séptimo día, then contenido y referencias regresan; al expirar no se restaura.
- Given portada pendiente de carga, when falla la subida, then no se guarda referencia inválida.
- Given un apartado abierto, when se vuelve, then se recupera el tablero del mismo mes.
- Given un mes pasado o futuro, when se edita, then no se aplica bloqueo temporal.

## Cierre
- [x] Entrevista funcional de 21 preguntas completada.
- [x] Concretar la vuelta al último mes, la papelera y la recuperación de conflictos.
- [x] Incorporar el diseño Stitch como referencia visual.
- [x] Implementar contratos, migraciones y pruebas de recorrido.
- [ ] Recoger la validación personal de Valentina sobre el frontend local.
