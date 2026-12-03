# 💎 JewleryPoint — Gestión Integral de Alta Joyería, Custodia y Taller Orfebre

> Plataforma web monolítica desarrollada para **Joyería y Taller Orfebre Aurelia S.A.S.** bajo enfoque **Spec-Driven Development (SDD)**, diseñada para garantizar la trazabilidad completa de piezas de alto valor desde su ingreso a bóveda hasta su fabricación, tasación certificada y exhibición comercial.

![Java](https://img.shields.io/badge/Java-25%20LTS-1A1A1A?style=for-the-badge&logo=openjdk&logoColor=B08D57)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-1A1A1A?style=for-the-badge&logo=springboot&logoColor=B08D57)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-Bootstrap%205.3-1A1A1A?style=for-the-badge&logo=thymeleaf&logoColor=B08D57)
![MySQL](https://img.shields.io/badge/MySQL-XAMPP-1A1A1A?style=for-the-badge&logo=mysql&logoColor=B08D57)
![Google Calendar](https://img.shields.io/badge/Google%20Calendar-API%20v3-1A1A1A?style=for-the-badge&logo=googlecalendar&logoColor=B08D57)

<img width="1632" height="843" alt="image" src="https://github.com/user-attachments/assets/5535e5ae-d256-4e51-a84a-eebba7477744" />

<!-- ===================================================================== -->
<!-- 📸 ESPACIO PARA TU IMAGEN PRINCIPAL (BANNER / CAPTURA DEL SISTEMA)     -->
<!-- Cuando edites este README en GitHub, puedes arrastrar tu imagen aquí   -->
<!-- o descomentar la siguiente línea reemplazando la ruta:                 -->
<!-- ![Vista principal de JewleryPoint](docs/images/portada.png)            -->
<!-- ===================================================================== -->

---

## 🎯 ¿Con qué objetivo se construyó este proyecto?

En una joyería con taller propio, el control manual de piezas de oro, platino y gemas genera riesgos críticos: pérdida de trazabilidad entre bóveda, mesa de orfebrería y vitrina; paso a exhibición de piezas sin certificación técnica; falta de control sobre la merma de metal en fabricación; y cruces en la agenda de citas con clientes.

**JewleryPoint** nace con el objetivo de **digitalizar, auditar y blindar toda la operación diaria de una casa de alta joyería** en una aplicación web segura, sobria y trazable de extremo a extremo:

- **Custodia controlada:** impedir que ninguna pieza recién trabajada pase a vitrina comercial sin un certificado de tasación único (`1:1`).
- **Control de taller y merma (`CR-001`):** supervisar cada orden de fabricación, reparación o engarce comparando el peso de metal asignado frente al peso final, alertando automáticamente si la pérdida supera el **5 %**.
- **Agenda comercial sincronizada:** prevenir solapamientos de horario por asesor o cliente y sincronizar las citas en vivo con **Google Calendar API**.
- **Seguridad y auditoría inmutable en UTC:** separar responsabilidades mediante **5 roles estrictos (RBAC)** y registrar automáticamente en hora UTC cada operación crítica y cada intento de acceso no autorizado (`HTTP 403`).

---

## ✨ Módulos y funcionalidades implementadas

| Módulo | Ruta MVC | Descripción principal |
| :--- | :--- | :--- |
| **Vitrina Pública (Landing)** | `/` | Portada editorial de Aurelia S.A.S. con piezas destacadas, indicadores de confianza y acceso al portal corporativo. |
| **Autenticación y RBAC** | `/login`, `/dashboard` | Inicio de sesión con `HttpSession` + `BCryptPasswordEncoder` y validación estricta por rol en cada ruta MVC. |
| **Catálogo de Joyas** | `/joyas` | Registro con validación de `codigo_sku` único y filtrado combinado por categoría, metal, estado y ubicación (`< 400 ms`). |
| **Custodia y Traslados** | `/custodia` | Gestión de ubicaciones (`BOV-01`, `VIT-01`, `TAL-01`) y traslados con bloqueo automático si falta certificado (`REQ-JWL-006`). |
| **Órdenes de Taller** | `/taller` | Flujo `PENDIENTE → EN_PROCESO → LISTA_TASACION → FINALIZADA` con control de peso asignado y peso final en gramos. |
| **Agenda de Citas** | `/citas` | Detección previa de cruce horario, creación/cancelación sincronizada con Google Calendar API y calendario incrustado en vivo. |
| **Tasación Inmutable 1:1** | `/tasacion` | Emisión única de certificado por joya, retorno automático a bóveda (`BOV-01`) y panel de alertas de merma `> 5 %`. |
| **Bitácora de Auditoría** | `/auditoria` | Consulta en modo estrictamente solo lectura de eventos en UTC con filtros dinámicos por usuario, entidad, acción y fechas. |
| **Administración y KPIs** | `/admin/usuarios`, `/admin/categorias` | Gestión de usuarios/roles, categorías del catálogo y resumen ejecutivo consolidado. |

---

## 👥 Roles del sistema y cuentas de demostración

La precarga inicial (`DataInitializer`) crea automáticamente los 5 perfiles operativos (contraseña por defecto: `123456`):

| Rol | Correo de prueba | Alcance principal |
| :--- | :--- | :--- |
| `ADMINISTRADOR` | `admin@jewlerypoint.com` | Acceso total a usuarios, categorías, métricas, custodia, taller, citas, tasación y auditoría. |
| `ASESOR_COMERCIAL` | `asesor@jewlerypoint.com` | Gestión de clientes, radicación de órdenes de taller y agenda de citas en Google Calendar. |
| `MAESTRO_ORFEBRE` | `orfebre@jewlerypoint.com` | Consulta y actualización de sus órdenes asignadas en taller y registro de peso final. |
| `CUSTODIO_BOVEDA` | `custodio@jewlerypoint.com` | Registro de joyas con SKU único, gestión de ubicaciones y traslados de custodia. |
| `AUDITOR_TASADOR` | `auditor@jewlerypoint.com` | Emisión de certificados inmutables `1:1`, supervisión de alertas de merma y lectura de auditoría UTC. |

---

## 📸 Vistas del sistema

<!-- ===================================================================== -->
<!-- 📸 INSERTA AQUÍ TUS CAPTURAS DE PANTALLA                               -->
<!-- Puedes arrastrar imágenes directamente al editar este archivo en       -->
<!-- GitHub, o guardarlas en una carpeta (ej. docs/images/) y enlazarlas:   -->
<!--                                                                        -->
<!-- ### Landing Page y Catálogo                                            -->
<!-- ![Landing Page](docs/images/landing.png)                               -->
<!--                                                                        -->
<!-- ### Agenda con Google Calendar y Tasación 1:1                          -->
<!-- ![Agenda de Citas](docs/images/citas.png)                              -->
<!-- ===================================================================== -->

> *(Espacio reservado para añadir capturas de pantalla de la Vitrina Pública, Dashboard, Taller, Agenda Google Calendar y Tasación 1:1.)*

---

## 🏗️ Stack tecnológico y arquitectura

- **Lenguaje y Framework:** Java 25 LTS · Spring Boot 4.1.2 (`spring-boot-starter-webmvc`).
- **Capa Visual:** Thymeleaf + Bootstrap 5.3 + Bootstrap Icons con paleta editorial de alta joyería (carbón `#1A1A1A`, marfil `#FAF9F6`, dorado envejecido `#B08D57`).
- **Persistencia:** Spring Data JPA / Hibernate + DAO con `@PersistenceContext EntityManager` (`JewleryDao`) sobre **MySQL local (XAMPP)** en 3FN.
- **Seguridad:** `BCryptPasswordEncoder` (`spring-security-crypto`), `HttpSession` e interceptor MVC (`RolInterceptor`).
- **Integración Externa:** SDK oficial de **Google Calendar API para Java** (`com.jewlerypoint.app.integration.GoogleCalendarClient`) mediante cuenta de servicio.
- **Disciplina Arquitectónica:** Modelos y DTOs en Java puro (sin Lombok), arquitectura MVC directa sin capa `Service` ni endpoints REST propios.

### Documentación SDD del repositorio
- 📜 [Constitución Arquitectónica (`constitution.md`)](constitution.md)
- 📋 [Especificación EARS v1.1 (`specs/001-jewlerypoint/spec.md`)](specs/001-jewlerypoint/spec.md)
- 🔄 [Control de Cambios CR-001 — Merma > 5 % (`changes/CR-001/delta-spec.md`)](changes/CR-001/delta-spec.md)
- 🧭 [Matriz de Trazabilidad Completa (`docs/trazabilidad.md`)](docs/trazabilidad.md)

---

## 🚀 Ejecución en entorno local

1. **Requisitos previos:**
   - **JDK 25** configurado en `JAVA_HOME`.
   - **MySQL** en ejecución (por ejemplo, desde **XAMPP**, puerto `3306`, usuario `root` sin contraseña; la base `jewlerypoint_db` se crea automáticamente).
2. **Credenciales de Google Calendar *(opcional para sincronización real)*:**
   - Coloca el archivo JSON de tu cuenta de servicio en `src/main/resources/google-credentials.json` (ignorado en `.gitignore`) y comparte el calendario objetivo con el correo de la cuenta de servicio.
   - Si no se incluye el archivo, el sistema funciona automáticamente en modo respaldo local (`GCAL-LOCAL-...`).
3. **Compilar y ejecutar:**
   ```bash
   ./mvnw spring-boot:run
   ```
   *(En Windows: `mvnw.cmd spring-boot:run`)*
4. **Abrir en el navegador:**
   - Vitrina pública: `http://localhost:8080/`
   - Portal corporativo: `http://localhost:8080/login`
