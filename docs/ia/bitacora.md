# Bitácora de Uso Asistido de IA bajo Spec-Driven Development (`SDD`)

## 1. Propósito y principios de gobernanza

Este registro documenta de forma transparente cómo se utilizó la asistencia de Inteligencia Artificial durante los **Sprints 1, 2 y 3** del proyecto **JewleryPoint** (Joyería y Taller Orfebre Aurelia S.A.S.), bajo las reglas de [constitution.md](../../constitution.md) y [AGENTS.md](../../AGENTS.md).

### Principio de los Cuatro Ojos (*Four-Eyes Principle*)

Todo artefacto generado o modificado con asistencia de IA fue sometido al control de **cuatro ojos** (autoría asistida por IA + revisión, ejecución y aprobación explícita del desarrollador responsable):

1. **La especificación precede al código:** Ninguna clase Java ni plantilla Thymeleaf se generó sin un requisito previo en sintaxis EARS y criterios `Given / When / Then` en [spec.md](../../specs/001-jewlerypoint/spec.md).
2. **Validación arquitectónica humana y automatizada:** Tras cada bloque de código, se revisó el cumplimiento estricto de las restricciones constitucionales (Java 25 puro sin Lombok, ausencia total de `@Service` y `@RestController`, persistencia exclusiva en MySQL 3FN, uso de `BCryptPasswordEncoder` sin filtros por defecto de Spring Security).
3. **Verificación en entorno real:** El desarrollador ejecutó y validó el proyecto localmente con Spring Tool Suite, XAMPP (MySQL), pruebas de interfaz y configuración externa (credenciales de Google Cloud / Google Calendar).

---

## 2. Registro cronológico por Sprint

### Sprint 1 — Constitución SDD, Persistencia 3FN, Seguridad por Sesión y Catálogo
- **Artefactos producidos con asistencia de IA:**
  - Documentos fundacionales [constitution.md](../../constitution.md), [AGENTS.md](../../AGENTS.md) y [spec.md](../../specs/001-jewlerypoint/spec.md) (`REQ-JWL-001` a `REQ-JWL-004`, `REQ-JWL-014` y `NFR-JWL-001` a `NFR-JWL-004`).
  - Configuración inicial en [pom.xml](../../pom.xml) (`spring-security-crypto` sin `lombok` ni `h2`) y [application.properties](../../src/main/resources/application.properties) para MySQL en XAMPP.
  - Capa de dominio en Java puro (`RolUsuario` y 9 entidades JPA en `com.jewlerypoint.app.model`), 9 interfaces `JpaRepository`, `JewleryDao` con `@PersistenceContext EntityManager` y `DataInitializer` con contraseñas cifradas vía BCrypt.
  - Seguridad RBAC por sesión (`RolInterceptor`, `WebMvcConfig`) y controladores MVC (`AuthController`, `AdminUsuarioController`, `ClienteController`, `JoyaController`).
  - Capa visual editorial en Bootstrap 5.3 + Thymeleaf (`jewlerypoint.css`, `fragments/layout.html`, `login.html`, `acceso-denegado.html`, `dashboard.html`, `admin/usuarios.html`, `clientes/lista.html`, `joyas/lista.html`).
- **Revisión humana (Cuatro Ojos) y hallazgos corregidos:**
  - Confirmación explícita del motor único **MySQL (XAMPP)** y del paquete raíz `com.jewlerypoint.app` acorde a `JewleryPointApplication.java`.
  - Ajuste de `JAVA_HOME` hacia `JDK 25` (`25.0.5.0.3`) tras detectar que el entorno por defecto apuntaba a JDK 21.
  - Verificación mediante auditoría estática de `0` ocurrencias de `@Service`, `@RestController`, `lombok`, `javax.*`, `HttpServlet` y clases azules `*-primary`.

### Sprint 2 — Landing Page Pública, Custodia, Taller Orfebre y Google Calendar API
- **Artefactos producidos con asistencia de IA:**
  - Actualización de [spec.md](../../specs/001-jewlerypoint/spec.md) (`REQ-JWL-005` a `REQ-JWL-010`) e incorporación de las 4 dependencias oficiales de Google Calendar API en [pom.xml](../../pom.xml).
  - Landing Page pública (`landing.html`), consultas `JOIN FETCH` en `JoyaRepository` y soporte de imágenes en `Joya` con respaldo local `joya-placeholder.svg` y actualización automática en `DataInitializer`.
  - Integración oficial `GoogleCalendarClient` (`@Component`), controladores `CustodiaController`, `OrdenTallerController` y `CitaController`, ampliación de reglas en `RolInterceptor` y vistas (`custodia/panel.html`, `taller/ordenes.html`, `citas/agenda.html`).
- **Revisión humana (Cuatro Ojos) y diagnósticos resueltos:**
  - **Diagnóstico de puerto ocupado en Windows:** Al probar el arranque local contra XAMPP MySQL se detectó que `server.port=8080` (y `8094`) estaban bloqueados dentro del intervalo de exclusión TCP de Windows (`8052 - 8151`), documentando las opciones de resolución al desarrollador.
  - **Corrección de credenciales Google Cloud:** Se detectó doble extensión en `google-credentials.json.json`; se renombró a `google-credentials.json`, se protegió en [.gitignore](../../.gitignore), se añadió el visor `<iframe>` en `citas/agenda.html` y se documentó al desarrollador compartir el calendario con la cuenta de servicio `jewlerypoint-calendar@jewlerypoint.iam.gserviceaccount.com`.
  - **Alineación de vistas:** Se verificó que `CustodiaController`, `OrdenTallerController` y `CitaController` retornaran exactamente `custodia/panel`, `taller/ordenes` y `citas/agenda` antes de compilar.

### Sprint 3 — Cierre Funcional, Control de Merma (`CR-001`) y Trazabilidad SDD
- **Artefactos producidos con asistencia de IA:**
  - Actualización de [spec.md](../../specs/001-jewlerypoint/spec.md) a versión `v1.1` con `REQ-JWL-011`, `REQ-JWL-012`, `REQ-JWL-013` (`CR-001`) y `REQ-JWL-015`.
  - Formalización de [delta-spec.md](../../changes/CR-001/delta-spec.md) con justificación de negocio, fórmula exacta de merma, umbral del `5 %` y protección ante valores nulos o cero.
  - Creación de la matriz completa en [trazabilidad.md](../trazabilidad.md) (`REQ-JWL-001`–`015`, `NFR-JWL-001`–`004` y `HU-01`–`HU-16`) y de esta bitácora de IA.
- **Revisión humana (Cuatro Ojos):**
  - Revisión de criterios de aceptación `Given / When / Then`, trazabilidad completa sin brechas de cobertura y consistencia con la arquitectura definida en `constitution.md` antes de implementar los controladores de tasación y auditoría del Sprint 3.

---

## 3. Controles permanentes de calidad y seguridad

| Control aplicado | Mecanismo de verificación | Resultado observado |
| :--- | :--- | :--- |
| Cumplimiento constitucional (`constitution.md`) | Revisión manual + búsqueda automatizada de anotaciones prohibidas | `0` `@Service`, `0` `@RestController`, `0` Lombok, `0` H2/MongoDB |
| Seguridad de secretos y credenciales | Exclusión en `.gitignore` y verificación de rutas | `google-credentials.json` excluido del control de versiones |
| Estabilidad de compilación | `mvnw.cmd -o test-compile` bajo Java 25 | Compilación verificada al cierre de cada iteración de código |
| Consistencia de requisitos | Revisión cruzada `spec.md` ↔ `trazabilidad.md` ↔ código fuente | Cobertura `REQ-JWL-001` a `REQ-JWL-015` y `NFR-JWL-001` a `NFR-JWL-004` |
