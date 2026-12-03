# Constitución Arquitectónica de JewleryPoint

## 1. Propósito y enfoque Spec-Driven Development (SDD)

**JewleryPoint** es una aplicación web monolítica orientada a la gestión integral de joyería, órdenes de trabajo, custodia en bóveda, tasación y auditoría operativa.

El desarrollo del proyecto se rige estrictamente por **Spec-Driven Development (SDD)**:

1. Ninguna funcionalidad nueva se implementa sin una especificación previa aprobada dentro de `specs/<feature>/spec.md`.
2. Todo requisito funcional debe redactarse en **sintaxis EARS** (*Easy Approach to Requirements Syntax*) y contar con criterios de aceptación verificables en formato **Given / When / Then**.
3. Todo artefacto de código (entidades, DTOs, repositorios, DAOs, controladores, configuraciones y plantillas) debe mantener trazabilidad directa hacia un identificador de requisito (`REQ-JWL-XXX` o `NFR-JWL-XXX`) y cumplir íntegramente esta constitución.
4. Las reglas de este documento son **inviolables** durante todos los sprints del proyecto.

---

## 2. Stack tecnológico autorizado (exclusivo)

Solo se permite el uso de las siguientes tecnologías y dependencias:

| Capa / Aspecto | Tecnología autorizada | Notas de cumplimiento |
| :--- | :--- | :--- |
| Lenguaje | **Java 25 LTS** (lineamiento Java 21/25 LTS) | Configurado en `pom.xml` con `<java.version>25</java.version>`. |
| Framework web | **Spring Boot 4.1.2** (`spring-boot-starter-webmvc`) | Exclusivamente controladores Spring MVC (`@Controller`). |
| Motor de vistas | **Thymeleaf** (`spring-boot-starter-thymeleaf`) | Vistas server-side renderizadas desde `src/main/resources/templates`. |
| UI / Estilos | **Bootstrap 5.3** | Maquetación y componentes responsivos en vistas Thymeleaf. |
| Validación | **Jakarta Bean Validation** (`spring-boot-starter-validation`) | Validación declarativa en DTOs/formularios y entidades JPA. |
| Criptografía | **Spring Security Crypto** (`org.springframework.security:spring-security-crypto`) | Uso exclusivo de `BCryptPasswordEncoder`. **No** se habilita `spring-boot-starter-security` ni sus filtros por defecto; la autenticación y autorización se gestionan con sesión HTTP (`HttpSession`) e interceptores/controladores MVC. |
| Persistencia | **Spring Data JPA / Hibernate** (`spring-boot-starter-data-jpa`) + DAOs con `@PersistenceContext EntityManager` | Acceso a datos mediante interfaces `JpaRepository` y clases DAO (`@Repository`). |
| Base de datos | **MySQL local (XAMPP)** (`com.mysql:mysql-connector-j`) | Base de datos única del proyecto (`jewlerypoint_db`) con precarga de datos inicial. |
| Integraciones (Sprint 2) | **SDK oficial de Google Calendar API para Java** | Se incorporará en el Sprint 2 dentro del paquete `com.jewlerypoint.app.integration`. |

---

## 3. Reglas arquitectónicas inviolables (Prohibiciones estrictas)

Cualquier violación a las siguientes reglas invalida el cambio y debe rechazarse o corregirse de inmediato:

1. **PROHIBIDO crear capa Service:**
   - No existe ni debe crearse el paquete `com.jewlerypoint.app.service` (ni ningún subpaquete llamado `service`).
   - Está terminantemente prohibido usar la anotación `@Service` o clases intermedias de servicio.
2. **Inyección directa por constructor en controladores:**
   - Los controladores `@Controller` deben inyectar **directamente por constructor** las interfaces `JpaRepository` y las clases DAO (`@Repository` que usan `@PersistenceContext EntityManager`).
3. **PROHIBIDO crear API REST:**
   - Está prohibido usar `@RestController`, `@ResponseBody` para exponer endpoints JSON propios o diseñar APIs REST internas.
   - Todas las interacciones de usuario responden con vistas Thymeleaf o redirecciones MVC estándar (`redirect:/...`).
4. **PROHIBIDO usar bases de datos o librerías excluidas:**
   - **PROHIBIDO** usar **MongoDB**.
   - **PROHIBIDO** usar **H2 Database** (ni siquiera en ámbito `test` o desarrollo).
   - **PROHIBIDO** usar **PostgreSQL** en este proyecto (la base de datos definida es únicamente MySQL local en XAMPP).
5. **PROHIBIDO usar Project Lombok:**
   - No se permite agregar `lombok` en `pom.xml` ni utilizar anotaciones como `@Data`, `@Getter`, `@Setter`, `@Builder`, `@AllArgsConstructor`, `@NoArgsConstructor` o `@Slf4j`.
6. **PROHIBIDO programar Servlets manuales:**
   - No se permite extender `HttpServlet` ni configurar `web.xml`. Toda gestión HTTP entra por Spring MVC (`@Controller`, `HandlerInterceptor`, `HttpSession`, etc.).
7. **Java puro obligatorio en modelos y DTOs:**
   - Toda entidad JPA (`@Entity`) y todo DTO o formulario MVC debe escribirse manualmente en **Java puro**: constructores explícitos (incluyendo el constructor sin argumentos requerido por JPA), métodos `get*` y `set*` estándar, y `equals`/`hashCode`/`toString` manuales cuando aplique.

---

## 4. Arquitectura de paquetes autorizada

La raíz de paquetes del proyecto es **`com.jewlerypoint.app`** (donde reside `JewleryPointApplication.java`).

| Paquete | Responsabilidad | Restricción |
| :--- | :--- | :--- |
| `com.jewlerypoint.app` | Clase principal `@SpringBootApplication` | Mantener `JewleryPointApplication`. |
| `com.jewlerypoint.app.model` | Entidades JPA (`@Entity`) y enumeraciones de dominio | Java puro; sin Lombok. |
| `com.jewlerypoint.app.dto` | Objetos de transferencia y formularios de vista MVC | Java puro; sin Lombok. |
| `com.jewlerypoint.app.repository` | Interfaces que extienden `JpaRepository` | Sin lógica de negocio en servicios. |
| `com.jewlerypoint.app.dao` | Clases `@Repository` con `@PersistenceContext EntityManager` | Consultas dinámicas, filtros complejos, proyecciones y auditoría cuando se requiera control explícito de JPA. |
| `com.jewlerypoint.app.controller` | Controladores Spring MVC (`@Controller`) | Inyectan `JpaRepository` y DAOs por constructor; nunca `@RestController`. |
| `com.jewlerypoint.app.config` | Configuración MVC (`WebMvcConfigurer`), interceptores de sesión/RBAC, bean `BCryptPasswordEncoder`, precarga inicial de datos | Sin `spring-boot-starter-security` completo. |
| `com.jewlerypoint.app.integration` | Clientes e integraciones externas | Reservado para el SDK oficial de Google Calendar API para Java en Sprint 2. |

**Paquetes explícitamente prohibidos:** `com.jewlerypoint.app.service`, `com.jewlerypoint.app.rest`, `com.jewlerypoint.app.api` o equivalentes.

---

## 5. Roles únicos del sistema

El catálogo de roles del sistema es **cerrado** y consta exactamente de los siguientes **5 roles**:

1. `ADMINISTRADOR`
2. `ASESOR_COMERCIAL`
3. `MAESTRO_ORFEBRE`
4. `CUSTODIO_BOVEDA`
5. `AUDITOR_TASADOR`

No deben crearse roles adicionales ni sinónimos fuera de estos cinco identificadores exactos.

---

## 6. Gobierno de seguridad, auditoría y rendimiento

1. **Almacenamiento de contraseñas:** Todas las contraseñas de usuario deben almacenarse exclusivamente como hash BCrypt generado mediante `BCryptPasswordEncoder` (`spring-security-crypto`).
2. **Control de acceso basado en rol (RBAC):**
   - La sesión autenticada se mantiene en `HttpSession` tras validar credenciales en el formulario MVC de acceso.
   - Todo acceso por URL directa a una ruta MVC sin sesión activa redirige al formulario de acceso.
   - Todo acceso por URL directa a una ruta MVC no permitida para el rol autenticado debe ser rechazado con **estado HTTP `403`**, renderizar la vista de acceso denegado correspondiente y **registrar el intento en la tabla de auditoría**.
3. **Auditoría obligatoria en UTC:**
   - Toda creación, modificación o traslado de una joya, orden o certificado —así como los intentos denegados por HTTP 403— debe quedar persistida en la tabla de auditoría registrando: correo del usuario, rol, fecha-hora en **UTC** y acción realizada.
4. **Rendimiento en entorno local:**
   - La consulta y filtrado del catálogo de joyas por categoría, tipo de metal, estado y ubicación de custodia en entorno local debe responder en **menos de 400 ms**.

---

## 7. Hoja de ruta de integraciones

- **Sprint 1:** Base arquitectónica, autenticación por sesión HTTP + BCrypt, RBAC sobre los 5 roles, auditoría UTC, registro de joyas con validación de `codigo_sku` único y consulta/filtrado del catálogo de joyas en MySQL local.
- **Sprint 2:** Integración con el **SDK oficial de Google Calendar API para Java** dentro de `com.jewlerypoint.app.integration`, respetando todas las reglas arquitectónicas de esta constitución (sin capa `Service` ni API REST).
