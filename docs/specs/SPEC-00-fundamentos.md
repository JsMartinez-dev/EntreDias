# SPEC-00 — Fundamentos técnicos

> Estado: BORRADOR · versión 0.1 · pendiente de validación conjunta.

## 1. Objetivo
Preparar una base reproducible y segura.

## 2. Dependencias
Ninguna

## 3. Casos de uso propuestos

### CU-00-01 — Inicializar repositorio
- Actor: Desarrollador.
- Precondición: repositorio o entorno disponible según la tarea.
- Flujo principal: Clonar el repositorio y arrancar frontend, API y PostgreSQL local siguiendo documentación.
- Resultado y criterio de aceptación: El health check responde; Flyway aplica migraciones desde cero; no hay secretos versionados.
- Alternativa/error: documentar fallo, corregir y repetir sin perder datos.
- Estado: pendiente.

### CU-00-02 — Configurar integración continua
- Actor: Desarrollador.
- Precondición: repositorio o entorno disponible según la tarea.
- Flujo principal: Abrir un PR y ejecutar build, lint y pruebas.
- Resultado y criterio de aceptación: Un fallo bloquea la integración; las pruebas no acceden a datos reales.
- Alternativa/error: documentar fallo, corregir y repetir sin perder datos.
- Estado: pendiente.

### CU-00-03 — Desplegar entorno inicial
- Actor: Desarrollador.
- Precondición: repositorio o entorno disponible según la tarea.
- Flujo principal: Construir imagen y desplegar frontend y API con secretos externos.
- Resultado y criterio de aceptación: HTTPS funciona; CORS restringido; existe procedimiento de rollback y presupuesto.
- Alternativa/error: documentar fallo, corregir y repetir sin perder datos.
- Estado: pendiente.

### CU-00-04 — Preparar recuperación
- Actor: Desarrollador.
- Precondición: repositorio o entorno disponible según la tarea.
- Flujo principal: Exportar y restaurar una copia de prueba de datos y objetos.
- Resultado y criterio de aceptación: La restauración recupera contenido y referencias; se documentan pasos y frecuencia.
- Alternativa/error: documentar fallo, corregir y repetir sin perder datos.
- Estado: pendiente.

## 4. Preguntas para validar con Valentina

**P-00-01. ¿El nombre Entre días es definitivo?**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

**P-00-02. ¿El presupuesto mensual máximo es cero o aceptan un pequeño coste?**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

**P-00-03. ¿Se usará un dominio propio?**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

**P-00-04. ¿Quién controlará las cuentas de infraestructura y las copias?**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

**P-00-05. ¿Qué pérdida de datos y tiempo de recuperación serían tolerables?**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

## 5. Decisiones técnicas propuestas
Docker Compose, PostgreSQL local, adaptador S3 con MinIO opcional; GitHub Actions; entornos separados; OpenAPI; logs sin contenido íntimo.

## 6. Contratos y pruebas por completar
- [ ] Definir reglas y excepciones por caso de uso.
- [ ] Definir modelo de datos y contratos OpenAPI si aplica.
- [ ] Preparar pruebas de aceptación y de autorización; incluir errores y estados vacíos.
- [ ] Implementar con pruebas; verificar en frontend y backend.
- [ ] Validar con la usuaria y registrar cambios de alcance.

## 7. Aprobación
- Responsable funcional: pendiente.
- Responsable técnico: pendiente.
- Fecha y versión aprobada: pendiente.
