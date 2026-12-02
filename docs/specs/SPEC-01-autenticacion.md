# SPEC-01 — Autenticación y privacidad

> Estado: MVP local implementado · versión 1.0.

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
- Estado: implementado en el perfil local.

### CU-01-02 — Iniciar sesión
- Actor: Usuaria.
- Precondición: acceso a la aplicación y requisitos del flujo correspondiente.
- Flujo principal: Introducir credenciales y acceder al diario.
- Resultado y criterio de aceptación: Credenciales inválidas no revelan existencia de cuenta; limitación de intentos.
- Alternativa/error: mostrar error comprensible, conservar contenido existente y no revelar recursos ajenos.
- Estado: implementado en el perfil local.

### CU-01-03 — Cerrar sesión
- Actor: Usuaria.
- Precondición: acceso a la aplicación y requisitos del flujo correspondiente.
- Flujo principal: Cerrar sesión desde cualquier pantalla.
- Resultado y criterio de aceptación: La sesión queda invalidada según el mecanismo elegido; recursos privados dejan de estar accesibles.
- Alternativa/error: mostrar error comprensible, conservar contenido existente y no revelar recursos ajenos.
- Estado: implementado en el perfil local.

### CU-01-04 — Recuperar acceso
- Actor: Usuaria.
- Precondición: acceso a la aplicación y requisitos del flujo correspondiente.
- Flujo principal: Solicitar recuperación por el mecanismo acordado.
- Resultado y criterio de aceptación: El token, si aplica, es temporal y de un solo uso; no se revela información privada.
- Alternativa/error: mostrar error comprensible, conservar contenido existente y no revelar recursos ajenos.
- Estado: implementado en el perfil local.

## 4. Preguntas para validar con Valentina

**P-01-01. ¿Será exclusivamente para Valentina o habrá más cuentas privadas?**
- Valentina es la primera usuaria. Cada cuenta adicional requiere invitación y tiene su propio diario.

**P-01-02. ¿Prefieres correo y contraseña, Google o invitación?**
- Correo y contraseña tras consumir una invitación de un uso.

**P-01-03. ¿Cómo quieres recuperar acceso?**
- Llave privada de recuperación, rotada al utilizarla.

**P-01-04. ¿Quieres mantener sesión en dispositivos personales?**
- Cookie de sesión de navegador con caducidad tras ocho horas de inactividad.

**P-01-05. ¿Quién puede acceder a datos reales, incluyendo administradores?**
- La API restringe el acceso al propietario. Administrar el almacenamiento y las copias requiere acceso de confianza.

**P-01-06. ¿Quieres bloqueo adicional para escritos concretos? (propuesto para después)**
- El MVP utiliza el acceso de la cuenta para todos sus escritos.

## 5. Decisiones técnicas propuestas
Spring Security; autorización por propietario en cada recurso; cookies seguras o tokens según ADR; no prometer cifrado extremo a extremo sin implementarlo.

## 6. Verificación

Consulta el [seguimiento](../seguimiento.md), el [contrato REST](../contrato.md) y la [guía de operación](../operacion.md). La aceptación personal del flujo corresponde a Valentina.
