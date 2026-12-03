# AGENTS.md — Guía Operativa para Agentes en JewleryPoint

## 1. Lectura obligatoria antes de actuar

Antes de diseñar, modificar o generar cualquier archivo en este repositorio, todo agente debe leer y respetar en orden de precedencia:

1. [constitution.md](constitution.md) — Reglas arquitectónicas inviolables del proyecto.
2. [specs/001-jewlerypoint/spec.md](specs/001-jewlerypoint/spec.md) — Requisitos funcionales EARS, criterios `Given/When/Then` y restricciones no funcionales vigentes.

Si una solicitud entra en conflicto con `constitution.md`, **prevalece `constitution.md`** y debes informar el conflicto antes de escribir código que lo viole.

---

## 2. Perfil técnico del repositorio

- **Proyecto:** JewleryPoint (`com.jewlerypoint:JewleryPoint`)
- **Paquete raíz Java:** `com.jewlerypoint.app` (clase principal: `com.jewlerypoint.app.JewleryPointApplication`)
- **Subpaquetes autorizados:**
  - `com.jewlerypoint.app.model` (entidades JPA y enums de dominio)
  - `com.jewlerypoint.app.dto` (DTOs y objetos de formulario MVC)
  - `com.jewlerypoint.app.repository` (interfaces `JpaRepository`)
  - `com.jewlerypoint.app.dao` (clases `@Repository` con `@PersistenceContext EntityManager`)
  - `com.jewlerypoint.app.controller` (controladores `@Controller` MVC)
  - `com.jewlerypoint.app.config` (configuración MVC, interceptores RBAC, `BCryptPasswordEncoder`, precarga de datos)
  - `com.jewlerypoint.app.integration` (integraciones externas; en **Sprint 2**: SDK oficial de Google Calendar API para Java)
- **Framework y runtime:** Spring Boot `4.1.2`, Java `25`, `spring-boot-starter-webmvc`, Thymeleaf, Bootstrap 5.3, Spring Data JPA / Hibernate, Jakarta Bean Validation.
- **Criptografía:** `org.springframework.security:spring-security-crypto` (`BCryptPasswordEncoder` únicamente; **sin** `spring-boot-starter-security`).
- **Base de datos:** **MySQL local en XAMPP** (`jewlerypoint_db`, driver `com.mysql:mysql-connector-j`).
- **Roles únicos del sistema (5):** `ADMINISTRADOR`, `ASESOR_COMERCIAL`, `MAESTRO_ORFEBRE`, `CUSTODIO_BOVEDA`, `AUDITOR_TASADOR`.

---

## 3. Reglas operativas: HACER vs. NO HACER

### HACER (obligatorio)
- **Inyectar por constructor** interfaces `JpaRepository` y clases DAO (`@Repository` con `@PersistenceContext EntityManager`) directamente en los `@Controller`.
- **Escribir modelos (`@Entity`) y DTOs en Java puro**, con constructores explícitos (incluido el constructor vacío en entidades JPA) y getters/setters estándar escritos manualmente.
- **Renderizar vistas server-side con Thymeleaf y Bootstrap 5.3** desde controladores `@Controller` (`src/main/resources/templates/**`).
- **Validar formularios** con anotaciones Jakarta Validation (`@Valid`, `@NotBlank`, `@NotNull`, etc.) y `BindingResult`.
- **Usar `BCryptPasswordEncoder`** (proveniente de `spring-security-crypto`) para generar y verificar contraseñas.
- **Gestionar autenticación y RBAC mediante `HttpSession` e interceptores MVC** (`HandlerInterceptor` en `com.jewlerypoint.app.config`), devolviendo **HTTP 403** y registrando auditoría cuando un rol intente acceder por URL directa a una ruta no autorizada.
- **Registrar timestamps de auditoría en UTC** (`Instant.now()` / `OffsetDateTime.now(ZoneOffset.UTC)` / `LocalDateTime.now(ZoneOffset.UTC)` según el tipo de columna definido, siempre en UTC) junto con correo del usuario, rol y acción ejecutada.
- **Mantener precarga de datos inicial** compatible con MySQL local (idempotente para evitar duplicados al reiniciar con `spring.jpa.hibernate.ddl-auto=update`).

### NO HACER (estrictamente prohibido)
- **NO crear capa Service:** prohibido crear el paquete `service` y prohibido usar `@Service`.
- **NO crear API REST:** prohibido usar `@RestController`, `@ResponseBody` para devolver JSON de negocio o crear endpoints REST propios.
- **NO usar Lombok:** prohibido agregar `org.projectlombok:lombok` o usar `@Data`, `@Getter`, `@Setter`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`, etc.
- **NO usar H2 Database ni MongoDB:** prohibido incluir sus dependencias o configurarlas para pruebas/desarrollo.
- **NO usar PostgreSQL:** este proyecto usa únicamente MySQL en XAMPP.
- **NO usar Servlets manuales:** prohibido crear clases que extiendan `HttpServlet` o usar `web.xml`.
- **NO agregar `spring-boot-starter-security`:** rompería el flujo de sesión HTTP propio al activar la cadena de filtros por defecto de Spring Security.
- **NO inventar roles adicionales:** solo existen `ADMINISTRADOR`, `ASESOR_COMERCIAL`, `MAESTRO_ORFEBRE`, `CUSTODIO_BOVEDA` y `AUDITOR_TASADOR`.
- **NO implementar Google Calendar API en Sprint 1:** queda reservado exclusivamente para el Sprint 2 en `com.jewlerypoint.app.integration`.

---

## 4. Convenciones de implementación y vistas

- **Controladores MVC:** Anotados con `@Controller`. Las rutas protegidas validan rol mediante interceptor MVC centralizado y devuelven código de estado HTTP `403` ante accesos de rol no autorizado.
- **Consultas de catálogo y rendimiento (`< 400 ms`):** Para filtros combinados del catálogo de joyas (categoría, tipo de metal, estado y ubicación de custodia), implementar consultas parametrizadas en DAO con `@PersistenceContext EntityManager` o consultas JPA optimizadas evitando problemas N+1.
- **Manejo de SKU duplicado:** Validar unicidad de `codigo_sku` antes de persistir y capturar también cualquier violación de restricción única de MySQL para mostrar un mensaje claro en la vista Thymeleaf sin exponer trazas técnicas al usuario final.
- **Vistas Thymeleaf + Bootstrap 5.3:** Formularios enlazados con `th:object` y `th:field`, mensajes de error de validación con `th:errors` y alertas claras de éxito/error.

---

## 5. Checklist de verificación antes de finalizar cualquier tarea

Antes de reportar una tarea como completada, el agente debe comprobar:

1. ¿Existe cero presencia de `@Service` y de paquetes llamados `service` en `src/main/java` y `src/test/java`?
2. ¿Existe cero presencia de `@RestController`, `HttpServlet` y `web.xml`?
3. ¿Están todas las entidades y DTOs escritos en Java puro, sin ninguna anotación de Lombok?
4. ¿Inyectan todos los `@Controller` únicamente `JpaRepository` y/o DAOs (`@Repository` con `@PersistenceContext EntityManager`) por constructor?
5. ¿Están ausentes de `pom.xml` y del código las dependencias/referencias a `h2`, `lombok`, `mongodb`, `postgresql` y `spring-boot-starter-security`?
6. ¿Quedaron trazados todos los cambios contra los `REQ-JWL-*` y `NFR-JWL-*` aplicables en `specs/001-jewlerypoint/spec.md`?
7. ¿Las pruebas y compilación ejecutadas pasan con la configuración vigente?
