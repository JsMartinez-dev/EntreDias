# Entre días

> Un espacio privado para guardar lo que fui, disfrutar lo que soy y abrazar lo que seré.

**Estado:** planificación del MVP 1 · entrega parcial v0.2 (SPEC-00 a SPEC-02). Nombre provisional. Este repositorio documental todavía no contiene código ejecutable.

## Propósito
Diario digital personal inspirado en Notion. Cada mes reúne escritos, fotos, recuerdos, música, favoritos, aprendizajes, intenciones y una retrospectiva. La primera usuaria será Valentina; se prioriza privacidad, facilidad de uso y conservación de recuerdos por encima de métricas de productividad.

## Stack propuesto
| Área | Tecnología |
|---|---|
| Frontend | React, TypeScript, Vite, React Router |
| UI | Tailwind CSS, shadcn/ui, Lucide |
| Estado | TanStack Query, Zustand para audio; IndexedDB (Dexie) para cola local de cambios |
| Editor | BlockNote (editor de bloques elegido); validar licencia y APIs de extensiones |
| Audio | HTML5 Audio, Range Requests |
| Backend | Java 21, Spring Boot (versión mantenida compatible), Spring Security, Spring Data JPA |
| Persistencia | PostgreSQL (Neon), Flyway, JSONB para bloques del editor |
| Objetos | Cloudflare R2 privado, AWS SDK Java v2, URLs prefirmadas |
| Calidad | JUnit 5, Mockito, Testcontainers, Vitest, Playwright |
| Infraestructura | Docker, Docker Compose, GitHub Actions, GHCR |
| Hosting | Vercel frontend; Azure Container Apps Consumption backend; Render como alternativa |

React Grid Layout, dnd-kit, Motion y Recharts quedan disponibles para necesidades futuras; no son dependencias obligatorias del MVP. No se requiere MongoDB, Redis, Kafka ni microservicios.

## Arquitectura
Monolito modular con Clean Architecture donde aporte valor. Dependencias hacia dominio; adaptadores de infraestructura para persistencia y almacenamiento. API REST `/api/v1`, contratos OpenAPI antes de implementación.

```mermaid
flowchart LR
  UI[React / Vercel] -->|HTTPS REST| API[Spring Boot / Azure]
  API --> DB[(PostgreSQL / Neon)]
  API -->|S3 API| R2[(R2 privado)]
  UI -.->|URL prefirmada| R2
```

PostgreSQL conserva metadatos, referencias y documentos JSONB; R2 guarda binarios. Nunca guardar URL firmada como referencia permanente. Validar propiedad, tipo, tamaño y cuota; verificar subida antes de habilitar archivo. Eliminar objetos huérfanos mediante proceso controlado. Sesiones y CORS seguros, sin secretos en repositorio ni datos íntimos en logs. No se ofrece cifrado extremo a extremo en este alcance.

## Alcance MVP 1
Tablero mensual con estructura fija y título/portada editables, navegación temporal, diario por bloques, recuerdos fotográficos, playlists de archivos autorizados, favoritos, aprendizajes, objetivos mensuales y resumen mensual automático sin IA. Inicio guiado, vista anual de meses, secciones personalizadas de contenido libre, papelera de siete días y autosave con sincronización de cambios de texto tras reconexión. Soporte web responsive básico.

Fuera del MVP por defecto: tablero de arrastre libre, vídeos, cartas futuras, mapa emocional, vision board, resumen anual, IA, Spotify, notificaciones, PDF, colaboración, aplicación móvil nativa y modo offline integral. Cualquier incorporación se aprueba como cambio de alcance. Las copias y recuperación de datos sí son requisitos operativos iniciales.

## Especificaciones y orden de trabajo
- [Fundamentos técnicos — SPEC-00](specs/SPEC-00-fundamentos.md) · Dependencias: Ninguna.
- [Autenticación y privacidad — SPEC-01](specs/SPEC-01-autenticacion.md) · Dependencias: 00.
- [Organización temporal y tablero — SPEC-02](specs/SPEC-02-tablero.md) · Dependencias: 01.
- Gestión multimedia — SPEC-03 (pendiente de entrevista; archivo no incluido) · Dependencias: 01, 02.
- Diario y recuerdos — SPEC-04 (pendiente de entrevista; archivo no incluido) · Dependencias: 02, 03.
- Música y playlists — SPEC-05 (pendiente de entrevista; archivo no incluido) · Dependencias: 02, 03.
- Favoritos y aprendizajes — SPEC-06 (pendiente de entrevista; archivo no incluido) · Dependencias: 02, 03.
- Objetivos e intenciones — SPEC-07 (pendiente de entrevista; archivo no incluido) · Dependencias: 02.
- Resumen mensual — SPEC-08 (pendiente de entrevista; archivo no incluido) · Dependencias: 02, 04, 05, 06, 07.

## Flujo de desarrollo orientado a Specs
1. Leer preguntas con la usuaria y registrar respuestas y decisiones en cada spec.
2. Separar imprescindible de deseable; aprobar casos de uso y criterios de aceptación.
3. Definir contratos API, migraciones y escenarios Given/When/Then antes de implementar.
4. Crear rama `feature/spec-XX-descripcion`; trabajar por CU y usar pruebas primero cuando corresponda.
5. Implementar una vertical funcional (backend, frontend, integración), abrir PR hacia develop y ejecutar CI.
6. Demostrar a la usuaria, corregir y marcar caso aceptado. Solo cerrar spec cuando todos sus CU aprobados estén verificados.
7. Liberar MVP tras validación de todos los specs y prueba de recuperación.

Ejemplo de commit: `feat(spec04): CU-04-01 crear entrada de diario`. No confundir completar código con aceptación funcional.

## Convenciones preliminares de API
Recursos en plural; JSON camelCase; UUID; fechas ISO 8601; mes representado por año y número 1–12; zona horaria de usuario (inicialmente America/Bogota). Errores uniformes con Problem Details (RFC 9457) y código estable; 401 no autenticado, 404 para recurso privado ajeno/no existente, 409 conflicto, 422 validación semántica. Paginación en listados extensos. Definir idempotencia de operaciones reintentables y control de concurrencia en edición. No son contratos definitivos.

## Estructura objetivo
```text
frontend/             # futuro código React
backend/              # futuro código Spring Boot por módulos
infrastructure/       # futuro Docker y despliegue
.github/workflows/    # futura CI/CD
specs/                # especificaciones funcionales
docs/                # decisiones y seguimiento
```

## Despliegue y costes
Objetivo de coste bajo o cero para uso personal, no garantía. Vercel, Neon, R2 y Azure Consumption son opciones propuestas; confirmar cuotas, elegibilidad, región y cargos antes del alta. Configurar alertas de presupuesto (no son un límite duro), escalado a cero y límites de subida; vigilar logs, registros de contenedor y tráfico. Evitar ACR de pago si GHCR cumple las necesidades. Documentación oficial: [Neon](https://neon.com/pricing), [R2](https://developers.cloudflare.com/r2/pricing/), [Azure](https://azure.microsoft.com/pricing/details/container-apps/), [Vercel](https://vercel.com/pricing).

## Validación de lanzamiento
- Acceso privado y aislamiento comprobado con dos usuarios de prueba.
- Crear año con doce meses, escribir con foto, escuchar audio navegando, guardar favorito/aprendizaje, evaluar meta y consultar resumen.
- Recargar y acceder desde otro dispositivo sin perder contenido.
- Probar fallos de red, URL vencida, cuota y borrado referenciado.
- Restaurar copia de prueba; documentar operación y consentimiento para demos.

## Entrega parcial
SPEC-02 recoge las 21 respuestas; SPEC-00 y SPEC-01 conservan su estado de borrador. Los módulos posteriores no están incluidos. El diseño de Google Stitch no fue adjuntado: se usará como referencia obligatoria cuando esté disponible. La retrospectiva anual queda por definir en SPEC-08; no se compromete en MVP 1.

## Documentos adicionales
- [Guía de entrevistas](docs/entrevista.md)
- [Seguimiento del MVP](docs/seguimiento.md)
- [Registro de decisiones](docs/decisiones.md)

No se incluyen credenciales, datos personales reales ni código implementado.
