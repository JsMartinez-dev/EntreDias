# SPEC-01 — Autenticación y privacidad

> Estado: BORRADOR · versión 0.1 · pendiente de validación conjunta.

## 1. Objetivo
Permitir acceso privado y aislamiento de datos.

## 2. Dependencias
00

## 3. Casos de uso propuestos

### CU-01-01 — Crear cuenta autorizada
- Actor: Usuaria.
- Precondición: acceso a la aplicación y requisitos del flujo correspondiente.
- Flujo principal: Recibir acceso por invitación o alta controlada; establecer credenciales.
- Resultado y criterio de aceptación: No existe registro público si no se aprueba; email único; contraseña nunca se almacena en claro.
- Alternativa/error: mostrar error comprensible, conservar contenido existente y no revelar recursos ajenos.
- Estado: pendiente.

### CU-01-02 — Iniciar sesión
- Actor: Usuaria.
- Precondición: acceso a la aplicación y requisitos del flujo correspondiente.
- Flujo principal: Introducir credenciales y acceder al diario.
- Resultado y criterio de aceptación: Credenciales inválidas no revelan existencia de cuenta; limitación de intentos.
- Alternativa/error: mostrar error comprensible, conservar contenido existente y no revelar recursos ajenos.
- Estado: pendiente.

### CU-01-03 — Cerrar sesión
- Actor: Usuaria.
- Precondición: acceso a la aplicación y requisitos del flujo correspondiente.
- Flujo principal: Cerrar sesión desde cualquier pantalla.
- Resultado y criterio de aceptación: La sesión queda invalidada según el mecanismo elegido; recursos privados dejan de estar accesibles.
- Alternativa/error: mostrar error comprensible, conservar contenido existente y no revelar recursos ajenos.
- Estado: pendiente.

### CU-01-04 — Recuperar acceso
- Actor: Usuaria.
- Precondición: acceso a la aplicación y requisitos del flujo correspondiente.
- Flujo principal: Solicitar recuperación por el mecanismo acordado.
- Resultado y criterio de aceptación: El token, si aplica, es temporal y de un solo uso; no se revela información privada.
- Alternativa/error: mostrar error comprensible, conservar contenido existente y no revelar recursos ajenos.
- Estado: pendiente.

## 4. Preguntas para validar con Valentina

**P-01-01. ¿Será exclusivamente para Valentina o habrá más cuentas privadas?**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

**P-01-02. ¿Prefieres correo y contraseña, Google o invitación?**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

**P-01-03. ¿Cómo quieres recuperar acceso?**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

**P-01-04. ¿Quieres mantener sesión en dispositivos personales?**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

**P-01-05. ¿Quién puede acceder a datos reales, incluyendo administradores?**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

**P-01-06. ¿Quieres bloqueo adicional para escritos concretos? (propuesto para después)**
- Respuesta: pendiente.
- Decisión / alcance: pendiente.

## 5. Decisiones técnicas propuestas
Spring Security; autorización por propietario en cada recurso; cookies seguras o tokens según ADR; no prometer cifrado extremo a extremo sin implementarlo.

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
