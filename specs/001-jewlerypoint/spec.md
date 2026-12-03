# Especificación Funcional y Técnica — Sprints 1, 2 y 3 (`001-jewlerypoint`) · v1.1

## 1. Metadatos y alcance

- **Proyecto:** JewleryPoint (Joyería y Taller Orfebre Aurelia S.A.S.)
- **Versión de especificación:** `v1.1`
- **Sprints cubiertos:**
  - **Sprint 1:** Base de seguridad, auditoría UTC, registro SKU y consulta de catálogo.
  - **Sprint 2:** Landing Page pública, Custodia/Traslados, Órdenes de Taller y Citas sincronizadas con el SDK oficial de Google Calendar API para Java (`com.jewlerypoint.app.integration`).
  - **Sprint 3:** Certificación 1:1 de tasación inmutable, Control de Merma de Metales Preciosos (`CR-001`) y Consulta de Auditoría en modo solo lectura.
- **Paquete raíz:** `com.jewlerypoint.app`
- **Constitución arquitectónica:** [constitution.md](../../constitution.md)
- **Guía operativa de agentes:** [AGENTS.md](../../AGENTS.md)
- **Documentos complementarios del Sprint 3:** [CR-001 delta-spec](../../changes/CR-001/delta-spec.md) · [Matriz de Trazabilidad](../../docs/trazabilidad.md) · [Bitácora de IA](../../docs/ia/bitacora.md)
- **Roles únicos autorizados:** `ADMINISTRADOR`, `ASESOR_COMERCIAL`, `MAESTRO_ORFEBRE`, `CUSTODIO_BOVEDA`, `AUDITOR_TASADOR`

---

## 2. Requisitos Funcionales (Sintaxis EARS) y Criterios de Aceptación

### `REQ-JWL-001` — Auditoría obligatoria en UTC (Ubicuo)

> **Enunciado EARS:** El sistema deberá registrar en la tabla de auditoría el correo del usuario, su rol, la fecha-hora UTC y la acción realizada cada vez que se cree, modifique o traslade una joya, orden o certificado.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Creación de joya, orden o certificado registrada en auditoría**
   - **Given** un usuario autenticado con sesión HTTP activa y rol autorizado (por ejemplo `CUSTODIO_BOVEDA` o `ADMINISTRADOR`)
   - **When** crea exitosamente una nueva joya, una orden de trabajo o un certificado en el módulo MVC correspondiente
   - **Then** el sistema persiste la entidad en MySQL y, en el mismo flujo transaccional o inmediatamente tras confirmar el guardado, inserta un registro en la tabla de auditoría con:
     - el correo exacto del usuario en sesión,
     - su rol exacto (uno de los 5 roles permitidos),
     - la marca temporal en zona **UTC**, y
     - la descripción clara de la acción realizada (creación + identificador/referencia de la entidad).

2. **Escenario: Modificación o traslado registrado en auditoría**
   - **Given** una joya, orden o certificado existente en `jewlerypoint_db` y un usuario autenticado con permisos para editarlo o trasladarlo
   - **When** el usuario guarda una modificación sobre la entidad o ejecuta un traslado de custodia/ubicación
   - **Then** el sistema actualiza el registro correspondiente e inserta una nueva fila en la tabla de auditoría con correo del usuario, rol, fecha-hora UTC y el detalle de la acción de modificación o traslado efectuada.

---

### `REQ-JWL-002` — Autenticación por sesión HTTP y redirección por rol (Evento)

> **Enunciado EARS:** Cuando un usuario envíe credenciales válidas en el formulario de acceso, el sistema deberá iniciar su sesión HTTP y redirigirlo al panel correspondiente a uno de los 5 roles autorizados (`ADMINISTRADOR`, `ASESOR_COMERCIAL`, `MAESTRO_ORFEBRE`, `CUSTODIO_BOVEDA`, `AUDITOR_TASADOR`).

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Inicio de sesión válido y redirección al panel del rol**
   - **Given** un usuario activo precargado o registrado en MySQL cuya contraseña está almacenada como hash BCrypt (`BCryptPasswordEncoder`) y cuyo rol pertenece a `{ADMINISTRADOR, ASESOR_COMERCIAL, MAESTRO_ORFEBRE, CUSTODIO_BOVEDA, AUDITOR_TASADOR}`
   - **When** el usuario envía su correo y contraseña válidos desde el formulario Thymeleaf de acceso (`POST`)
   - **Then** el sistema verifica la contraseña con `BCryptPasswordEncoder.matches(...)`, crea o actualiza la sesión HTTP (`HttpSession`) almacenando la identidad y rol del usuario, y responde con una redirección MVC (`redirect:...`) hacia el panel inicial correspondiente a su rol exacto.

2. **Escenario: Credenciales inválidas o usuario inactivo**
   - **Given** un visitante en el formulario de acceso MVC
   - **When** envía un correo inexistente o una contraseña que no coincide con el hash BCrypt almacenado
   - **Then** el sistema **no** inicia sesión HTTP para ningún usuario, vuelve a renderizar la vista Thymeleaf de acceso e informa un mensaje genérico de credenciales inválidas sin revelar qué campo falló.

---

### `REQ-JWL-003` — Rechazo HTTP 403 y auditoría ante acceso directo no autorizado (No deseado)

> **Enunciado EARS:** Si un usuario intenta acceder mediante URL directa a una ruta MVC no permitida para su rol, entonces el sistema deberá rechazar la petición con estado HTTP 403 y registrar el intento en auditoría.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Usuario autenticado intenta acceder por URL directa a ruta restringida a otro rol**
   - **Given** un usuario con sesión HTTP activa cuyo rol es, por ejemplo, `ASESOR_COMERCIAL` o `MAESTRO_ORFEBRE`
   - **When** solicita mediante URL directa una ruta MVC reservada exclusivamente a otro rol (por ejemplo una ruta de `ADMINISTRADOR` o `CUSTODIO_BOVEDA`)
   - **Then** el interceptor/controlador MVC rechaza la petición devolviendo el código de estado **HTTP `403`** junto con una vista Thymeleaf de acceso denegado, y registra el intento en la tabla de auditoría indicando el correo del usuario, su rol, la fecha-hora **UTC** y la acción/ruta MVC bloqueada.

2. **Escenario: Visitante sin sesión activa intenta acceder por URL directa a una ruta protegida**
   - **Given** una petición HTTP sin sesión autenticada válida en `HttpSession`
   - **When** intenta acceder mediante URL directa a cualquier ruta MVC protegida
   - **Then** el sistema bloquea la ejecución del recurso protegido y redirige al formulario de acceso.

---

### `REQ-JWL-004` — Validación de `codigo_sku` único al registrar joya (No deseado)

> **Enunciado EARS:** Si el Custodio de Bóveda o Administrador intenta registrar una joya con un `codigo_sku` ya existente en la base de datos, entonces el sistema deberá rechazar el guardado e informar que el código SKU está duplicado.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Intento de registro con `codigo_sku` duplicado**
   - **Given** una joya ya persistida en MySQL con `codigo_sku = "JWL-0001"` y un usuario autenticado con rol `CUSTODIO_BOVEDA` o `ADMINISTRADOR`
   - **When** el usuario envía el formulario de registro de nueva joya ingresando `codigo_sku = "JWL-0001"`
   - **Then** el sistema rechaza el guardado sin insertar registros duplicados ni alterar la joya existente, y vuelve a mostrar el formulario Thymeleaf informando explícitamente que el código SKU está duplicado.

2. **Escenario: Registro exitoso con `codigo_sku` único**
   - **Given** un usuario autenticado con rol `CUSTODIO_BOVEDA` o `ADMINISTRADOR` y un `codigo_sku` no existente en la base de datos
   - **When** envía el formulario de registro de joya con todos los campos obligatorios válidos
   - **Then** el sistema persiste la joya en MySQL, registra la acción de creación en auditoría conforme a `REQ-JWL-001` y confirma el registro en la interfaz Thymeleaf.

---

### `REQ-JWL-014` — Consulta y filtrado del catálogo de joyas bajo 400 ms (Ubicuo)

> **Enunciado EARS:** El sistema deberá permitir consultar y filtrar en entorno local el catálogo de joyas por categoría, tipo de metal, estado y ubicación de custodia en menos de 400 ms.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Filtrado del catálogo con criterios combinados en entorno local**
   - **Given** el catálogo de joyas almacenado en MySQL local (`jewlerypoint_db`) y un usuario autenticado con acceso al módulo de catálogo
   - **When** ejecuta una consulta aplicando cualquier combinación de los filtros: `categoría`, `tipo de metal`, `estado` y `ubicación de custodia`
   - **Then** la consulta ejecutada mediante DAO con `@PersistenceContext EntityManager` o `JpaRepository` retorna únicamente las joyas coincidentes y renderiza la vista Thymeleaf en un tiempo total de respuesta en entorno local **inferior a `400 ms`**.

2. **Escenario: Filtrado sin coincidencias**
   - **Given** el catálogo de joyas en MySQL local y una combinación de filtros sin registros coincidentes
   - **When** el usuario ejecuta la búsqueda en el catálogo MVC
   - **Then** el sistema responde en **menos de `400 ms`** mostrando la tabla vacía junto con un mensaje claro indicando que no se encontraron joyas para los filtros seleccionados.

---

### `REQ-JWL-005` — Traslado de joyas entre ubicaciones de custodia y auditoría (Evento — Sprint 2)

> **Enunciado EARS:** Cuando el Custodio de Bóveda registre un traslado de una joya entre Bóveda, Taller o Vitrina, el sistema deberá actualizar su ubicación actual y guardar el registro en `auditoria_eventos`.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Traslado válido entre Bóveda, Taller y Vitrina**
   - **Given** un usuario autenticado con rol `CUSTODIO_BOVEDA` (o `ADMINISTRADOR`) y una joya existente en MySQL que cumple las reglas de estado para la ubicación destino
   - **When** selecciona una nueva ubicación de custodia (`UbicacionCustodia` de tipo Bóveda, Taller o Vitrina) y confirma el traslado en el formulario MVC
   - **Then** el sistema actualiza la ubicación (`ubicacion_id`) y estado correspondiente de la joya en `joyas`, y persiste una fila en `auditoria_eventos` con el correo del usuario, su rol, la fecha-hora **UTC**, la acción de traslado y el detalle del origen y destino.

2. **Escenario: Acceso restringido al traslado de custodia**
   - **Given** un usuario autenticado con rol distinto a `CUSTODIO_BOVEDA` y `ADMINISTRADOR`
   - **When** intenta ejecutar la ruta MVC de traslado de una joya
   - **Then** el sistema rechaza la operación con **HTTP `403`**, no altera la ubicación de la joya y registra el intento en `auditoria_eventos`.

---

### `REQ-JWL-006` — Bloqueo de traslado a `EN_VITRINA` sin certificado de tasación (No deseado — Sprint 2)

> **Enunciado EARS:** Si se intenta trasladar a `EN_VITRINA` una joya que esté en `EN_TALLER` o `LISTA_TASACION` sin contar con un certificado de tasación aprobado, entonces el sistema deberá impedir el traslado y mostrar el motivo de bloqueo.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Intento de traslado a `EN_VITRINA` sin certificado de tasación**
   - **Given** una joya cuyo estado actual es `EN_TALLER` (o que tiene asociada una orden en estado `LISTA_TASACION`) y que no posee un registro en `certificados_tasacion`
   - **When** el `CUSTODIO_BOVEDA` intenta trasladar la joya hacia una ubicación de vitrina / estado `EN_VITRINA`
   - **Then** el sistema impide el cambio de ubicación y estado en MySQL, mantiene la joya en su ubicación anterior y muestra en la vista Thymeleaf un mensaje explícito indicando que requiere un certificado de tasación aprobado antes de pasar a vitrina.

2. **Escenario: Traslado permitido a `EN_VITRINA` con certificado emitido**
   - **Given** una joya que cuenta con un `CertificadoTasacion` aprobado asociado en `certificados_tasacion`
   - **When** el `CUSTODIO_BOVEDA` registra el traslado hacia `EN_VITRINA`
   - **Then** el sistema actualiza la ubicación y estado a `EN_VITRINA` y registra el traslado en `auditoria_eventos`.

---

### `REQ-JWL-007` — Creación de orden de taller con código único y estado `PENDIENTE` (Evento — Sprint 2)

> **Enunciado EARS:** Cuando el Asesor Comercial cree una orden de taller asociada a un cliente, una joya y un Maestro Orfebre, el sistema deberá generar un `codigo_orden` único y establecer su estado en `PENDIENTE`.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Registro exitoso de nueva orden de taller**
   - **Given** un usuario autenticado con rol `ASESOR_COMERCIAL` (o `ADMINISTRADOR`), un cliente registrado, una joya existente y un usuario activo con rol `MAESTRO_ORFEBRE`
   - **When** envía el formulario MVC de creación de orden de taller con tipo (`FABRICACION`, `REPARACION` o `ENGARCE`), descripción del trabajo, peso de metal asignado y fecha de entrega estimada válidos
   - **Then** el sistema genera automáticamente un `codigo_orden` único, persiste la `OrdenTaller` en MySQL con estado inicial `PENDIENTE`, la asocia al cliente, joya y orfebre seleccionados, y registra la creación en `auditoria_eventos` (`REQ-JWL-001`).

---

### `REQ-JWL-008` — Avance de estado y registro de peso final por el Maestro Orfebre (Estado — Sprint 2)

> **Enunciado EARS:** Mientras una orden de taller esté en `PENDIENTE` o `EN_PROCESO`, el sistema deberá permitir al Maestro Orfebre avanzar su estado (`EN_PROCESO` o `LISTA_TASACION`) y registrar el peso final en gramos.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Avance de orden de `PENDIENTE` a `EN_PROCESO` o de `EN_PROCESO` a `LISTA_TASACION`**
   - **Given** una `OrdenTaller` en estado `PENDIENTE` o `EN_PROCESO` y un usuario autenticado con rol `MAESTRO_ORFEBRE` (o `ADMINISTRADOR`)
   - **When** actualiza el estado hacia `EN_PROCESO` o `LISTA_TASACION` e ingresa el `peso_final_gramos` válido cuando corresponda
   - **Then** el sistema persiste el nuevo estado y el peso final en `ordenes_taller`, y registra el cambio en `auditoria_eventos` en UTC.

2. **Escenario: Orden ya en `LISTA_TASACION` o `FINALIZADA`**
   - **Given** una `OrdenTaller` cuyo estado actual ya es `LISTA_TASACION` o `FINALIZADA`
   - **When** el `MAESTRO_ORFEBRE` intenta volver a avanzar o modificar su peso desde el flujo de ejecución de taller
   - **Then** el sistema rechaza la transición de estado, conserva la orden intacta e informa en la interfaz Thymeleaf que la orden ya concluyó la etapa de taller.

---

### `REQ-JWL-009` — Agendamiento de cita y sincronización con Google Calendar API (Evento — Sprint 2)

> **Enunciado EARS:** Cuando el Asesor Comercial programe una cita de valoración, diseño o entrega, el sistema deberá crear el evento mediante el SDK oficial de Google Calendar API y guardar el `google_event_id` en MySQL.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Creación de cita sin solapamiento y sincronización en Google Calendar**
   - **Given** un usuario autenticado con rol `ASESOR_COMERCIAL` (o `ADMINISTRADOR`), un cliente existente y un rango horario (`fechaInicio` < `fechaFin`) libre de conflictos
   - **When** programa una cita de tipo `VALORACION`, `DISENO_MEDIDA` o `ENTREGA` (con orden de taller opcional)
   - **Then** el sistema invoca el cliente del SDK oficial de Google Calendar API en `com.jewlerypoint.app.integration`, crea el evento en el calendario configurado, persiste la `CitaCalendario` en MySQL con estado `AGENDADA` y el `google_event_id` devuelto por Google, y registra la acción en `auditoria_eventos`.

---

### `REQ-JWL-010` — Rechazo de cita ante solapamiento horario antes de invocar Google Calendar (No deseado — Sprint 2)

> **Enunciado EARS:** Si el horario seleccionado para una cita se solapa con otra cita `AGENDADA` del mismo Asesor Comercial o cliente, entonces el sistema deberá rechazar la reserva antes de invocar Google Calendar.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Solapamiento horario con cita `AGENDADA` del mismo asesor o cliente**
   - **Given** una cita existente en `citas_calendario` con estado `AGENDADA` cuyo intervalo `[fechaInicio, fechaFin]` se cruza con el nuevo horario solicitado para el mismo `asesor_id` o el mismo `cliente_id`
   - **When** el `ASESOR_COMERCIAL` envía el formulario de programación de cita
   - **Then** el sistema detecta el cruce horario en MySQL **antes** de realizar cualquier llamada al SDK de Google Calendar API, rechaza el guardado de la cita e informa claramente el conflicto de horario en la vista Thymeleaf.

---

### `REQ-JWL-011` — Emisión de certificado de tasación único (1:1), retorno a bóveda e inmutabilidad (Evento — Sprint 3)

> **Enunciado EARS:** Cuando el Auditor/Tasador emita un certificado de tasación para una joya en estado `LISTA_TASACION`, el sistema deberá crear el registro único (`1:1`), cambiar el estado de la joya a `EN_BOVEDA` (y cerrar la orden de taller asociada a `FINALIZADA`) y bloquear modificaciones posteriores al certificado.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Emisión exitosa de certificado de tasación sobre joya en `LISTA_TASACION`**
   - **Given** un usuario autenticado con rol `AUDITOR_TASADOR` (o `ADMINISTRADOR`), una joya existente en estado `LISTA_TASACION` sin certificado previo y su `OrdenTaller` asociada en estado `LISTA_TASACION`
   - **When** envía el formulario MVC de tasación con número de certificado único, pureza verificada, piedra principal (opcional), peso final en gramos (`>= 0.01`) y observaciones
   - **Then** el sistema persiste el registro único `CertificadoTasacion` vinculado `1:1` a la joya en `certificados_tasacion`, actualiza el estado de la joya a `EN_BOVEDA`, actualiza la orden de taller asociada a `FINALIZADA` y registra la emisión en `auditoria_eventos` en UTC (`REQ-JWL-001`).

2. **Escenario: Bloqueo de modificaciones posteriores sobre certificado emitido**
   - **Given** un `CertificadoTasacion` ya emitido y persistido en `certificados_tasacion`
   - **When** cualquier usuario intenta editar o sobrescribir sus valores mediante ruta MVC o formulario
   - **Then** el sistema impide la alteración del certificado emitido, conserva sus datos íntegros e informa que los certificados de tasación son inmutables tras su emisión.

---

### `REQ-JWL-012` — Bloqueo de segundo certificado de tasación para la misma joya (No deseado — Sprint 3)

> **Enunciado EARS:** Si se intenta emitir un segundo certificado de tasación para una joya que ya posee uno asignado, entonces el sistema deberá rechazar la operación respetando la restricción de cardinalidad `1:1`.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Intento de duplicar certificado sobre una joya ya certificada**
   - **Given** una joya que ya tiene un registro asociado en `certificados_tasacion` (`existsByJoyaId(joya.getId()) == true`)
   - **When** el `AUDITOR_TASADOR` o `ADMINISTRADOR` intenta emitir un segundo certificado para esa misma joya
   - **Then** el sistema rechaza la operación sin insertar un segundo registro ni violar la restricción única `joya_id` en MySQL, y muestra un mensaje claro indicando que la pieza ya cuenta con certificado de tasación único (`1:1`).

---

### `REQ-JWL-013` — Cálculo y alerta de merma en órdenes de fabricación (`CR-001`) (Opcional — Sprint 3)

> **Enunciado EARS:** Donde una orden de fabricación tenga un `peso_metal_asignado` superior a 0 gramos y `peso_final_gramos` registrado, el sistema deberá calcular el porcentaje de merma `((peso_metal_asignado - peso_final_gramos) / peso_metal_asignado) * 100` y alertar al Auditor/Tasador si supera el 5 % permitido.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Orden de fabricación con merma superior al 5 %**
   - **Given** una `OrdenTaller` de tipo `FABRICACION` con `peso_metal_asignado = 10.000 g` y `peso_final_gramos = 9.200 g` (merma calculada de `8.00 %`)
   - **When** el `AUDITOR_TASADOR` consulta la orden en el panel de tasación / control de taller
   - **Then** el sistema calcula la merma mediante `((10.000 - 9.200) / 10.000) * 100 = 8.00 %` y despliega una alerta visible indicando exceso sobre el umbral máximo permitido del `5 %`.

2. **Escenario: Orden de fabricación dentro del umbral permitido (`<= 5 %`)**
   - **Given** una `OrdenTaller` de tipo `FABRICACION` con `peso_metal_asignado = 10.000 g` y `peso_final_gramos = 9.700 g` (merma calculada de `3.00 %`)
   - **When** se evalúa la orden en la interfaz de tasación
   - **Then** el sistema muestra el porcentaje calculado (`3.00 %`) con indicador conforme y sin disparar alerta de exceso de merma.

3. **Escenario: Orden sin peso asignado positivo o sin peso final registrado**
   - **Given** una orden cuyo `peso_metal_asignado` es nulo o `<= 0`, o cuyo `peso_final_gramos` aún es nulo
   - **When** se renderiza el detalle de merma
   - **Then** el sistema evita la división por cero y muestra que el cálculo de merma no aplica o está pendiente de registro de peso.

---

### `REQ-JWL-015` — Consulta filtrada de `auditoria_eventos` en modo solo lectura (Estado — Sprint 3)

> **Enunciado EARS:** Mientras el usuario autenticado tenga el rol `AUDITOR_TASADOR` (o `ADMINISTRADOR`), el sistema deberá habilitar filtros de consulta por usuario, entidad afectada, acción y rango de fechas sobre `auditoria_eventos` en modo estrictamente de solo lectura.

#### Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Consulta filtrada de auditoría en modo solo lectura**
   - **Given** un usuario autenticado con rol `AUDITOR_TASADOR` o `ADMINISTRADOR` y registros existentes en `auditoria_eventos`
   - **When** accede a la ruta MVC de auditoría y aplica cualquier combinación de filtros (`usuarioCorreo`, `entidadAfectada`, `accion`, `fechaDesde`, `fechaHasta`)
   - **Then** el sistema ejecuta la consulta parametrizada sobre `EntityManager` / repositorio, presenta los eventos ordenados cronológicamente con marca temporal UTC sin habilitar acciones de edición, creación manual ni eliminación sobre la tabla de auditoría.

2. **Escenario: Bloqueo HTTP 403 a roles sin permiso de auditoría**
   - **Given** un usuario autenticado con rol `ASESOR_COMERCIAL`, `MAESTRO_ORFEBRE` o `CUSTODIO_BOVEDA`
   - **When** intenta acceder por URL directa al módulo de auditoría
   - **Then** `RolInterceptor` bloquea la petición con **HTTP `403`** y registra el intento en `auditoria_eventos` (`REQ-JWL-003`).

---

## 3. Requisitos No Funcionales y Restricciones Arquitectónicas (`NFR-JWL-001` a `NFR-JWL-004`)

### `NFR-JWL-001` — Ausencia absoluta de capa Service e inyección directa en `@Controller`

> **Restricción:** El proyecto no deberá contener paquete `service` ni clases anotadas con `@Service`. Todo controlador `@Controller` deberá inyectar por constructor directamente interfaces `JpaRepository` y clases DAO (`@Repository` con `@PersistenceContext EntityManager`).

- **Criterio (`Given / When / Then`):**
  - **Given** el código fuente Java bajo `src/main/java/com/jewlerypoint/app`
  - **When** se inspecciona la estructura de paquetes, anotaciones y constructores de los controladores
  - **Then** no existen paquetes llamados `service` ni anotaciones `@Service`, y todos los `@Controller` reciben sus dependencias `JpaRepository` y DAO por constructor.

### `NFR-JWL-002` — Prohibición de API REST y Servlets manuales; MVC + Thymeleaf + Bootstrap 5.3

> **Restricción:** El proyecto no deberá exponer endpoints JSON propios ni utilizar `@RestController`, ni implementar Servlets manuales (`HttpServlet`, `web.xml`). Toda la interfaz de usuario se servirá mediante `@Controller`, Thymeleaf y Bootstrap 5.3.

- **Criterio (`Given / When / Then`):**
  - **Given** el módulo web en `src/main/java` y `src/main/resources`
  - **When** se revisan controladores, configuración web y plantillas HTML
  - **Then** todos los endpoints web están declarados en `@Controller` retornando vistas Thymeleaf (o redirecciones MVC) estilizadas con Bootstrap 5.3, sin `@RestController`, sin `HttpServlet` y sin `web.xml`.

### `NFR-JWL-003` — Persistencia exclusiva en MySQL local (sin MongoDB ni H2)

> **Restricción:** La persistencia deberá realizarse únicamente sobre MySQL local (XAMPP) usando Spring Data JPA / Hibernate con precarga de datos inicial, quedando prohibido el uso de MongoDB y H2 Database.

- **Criterio (`Given / When / Then`):**
  - **Given** `pom.xml` y `src/main/resources/application.properties`
  - **When** se validan dependencias y propiedades de conexión
  - **Then** existe únicamente el conector `com.mysql:mysql-connector-j` apuntando a `jdbc:mysql://localhost:3306/jewlerypoint_db`, y no existe ninguna dependencia ni configuración de `h2` ni `mongodb`.

### `NFR-JWL-004` — Java puro en modelos/DTOs y uso acotado de `spring-security-crypto`

> **Restricción:** Está prohibido usar Project Lombok (`@Data`, `@Getter`, `@Setter`, etc.). Todo modelo o DTO debe escribirse con constructores, getters y setters estándar de Java puro. Además, la seguridad criptográfica usará únicamente `org.springframework.security:spring-security-crypto` (`BCryptPasswordEncoder`) sin activar `spring-boot-starter-security`.

- **Criterio (`Given / When / Then`):**
  - **Given** `pom.xml` y las clases en `com.jewlerypoint.app.model` y `com.jewlerypoint.app.dto`
  - **When** se inspeccionan dependencias y definiciones de clase
  - **Then** `pom.xml` incluye `spring-security-crypto` sin `lombok` ni `spring-boot-starter-security`, y todas las entidades y DTOs declaran manualmente sus constructores, getters y setters en Java puro.

---

## 4. Matriz de Trazabilidad — Sprints 1, 2 y 3

| ID | Tipo / Categoría EARS | Roles involucrados | Capas / Paquetes destino (`com.jewlerypoint.app.*`) |
| :--- | :--- | :--- | :--- |
| `REQ-JWL-001` | Funcional — Ubicuo (Sprint 1) | Todos los 5 roles | `model`, `repository`, `controller` |
| `REQ-JWL-002` | Funcional — Evento (Sprint 1) | Todos los 5 roles | `model`, `repository`, `config`, `controller` |
| `REQ-JWL-003` | Funcional — No deseado (Sprint 1) | Todos los 5 roles | `config`, `repository`, `controller` |
| `REQ-JWL-004` | Funcional — No deseado (Sprint 1) | `CUSTODIO_BOVEDA`, `ADMINISTRADOR` | `model`, `repository`, `controller` |
| `REQ-JWL-005` | Funcional — Evento (Sprint 2) | `CUSTODIO_BOVEDA`, `ADMINISTRADOR` | `model`, `repository`, `controller` |
| `REQ-JWL-006` | Funcional — No deseado (Sprint 2) | `CUSTODIO_BOVEDA`, `ADMINISTRADOR` | `model`, `repository`, `controller` |
| `REQ-JWL-007` | Funcional — Evento (Sprint 2) | `ASESOR_COMERCIAL`, `ADMINISTRADOR`, `MAESTRO_ORFEBRE` | `model`, `repository`, `controller` |
| `REQ-JWL-008` | Funcional — Estado (Sprint 2) | `MAESTRO_ORFEBRE`, `ADMINISTRADOR` | `model`, `repository`, `controller` |
| `REQ-JWL-009` | Funcional — Evento (Sprint 2) | `ASESOR_COMERCIAL`, `ADMINISTRADOR` | `model`, `repository`, `integration`, `controller` |
| `REQ-JWL-010` | Funcional — No deseado (Sprint 2) | `ASESOR_COMERCIAL`, `ADMINISTRADOR` | `model`, `repository`, `integration`, `controller` |
| `REQ-JWL-011` | Funcional — Evento (Sprint 3) | `AUDITOR_TASADOR`, `ADMINISTRADOR` | `model`, `repository`, `controller` |
| `REQ-JWL-012` | Funcional — No deseado (Sprint 3) | `AUDITOR_TASADOR`, `ADMINISTRADOR` | `model`, `repository`, `controller` |
| `REQ-JWL-013` | Funcional — Opcional (`CR-001`, Sprint 3) | `AUDITOR_TASADOR`, `MAESTRO_ORFEBRE`, `ADMINISTRADOR` | `model`, `repository`, `controller` |
| `REQ-JWL-014` | Funcional — Ubicuo (Sprint 1) | Todos los 5 roles | `model`, `repository`, `controller` |
| `REQ-JWL-015` | Funcional — Estado (Sprint 3) | `AUDITOR_TASADOR`, `ADMINISTRADOR` | `model`, `repository`, `config`, `controller` |
| `NFR-JWL-001` | No funcional — Arquitectura | N/A | `controller`, `repository` (prohibido `service`) |
| `NFR-JWL-002` | No funcional — Interfaz Web | N/A | `controller`, `templates/**` (Thymeleaf + Bootstrap 5.3) |
| `NFR-JWL-003` | No funcional — Base de Datos | N/A | `pom.xml`, `application.properties`, `config` |
| `NFR-JWL-004` | No funcional — Código y Seguridad | N/A | `pom.xml`, `model`, `config` |
