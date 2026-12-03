# Solicitud de Cambio `CR-001` — Control de Merma de Metales Preciosos en Taller

## 1. Metadatos del cambio

- **Código de cambio:** `CR-001`
- **Proyecto:** JewleryPoint — Joyería y Taller Orfebre Aurelia S.A.S.
- **Fecha:** 2026-12-02
- **Sprint destino:** Sprint 3
- **Impacto en especificación:** Actualiza [spec.md](../../specs/001-jewlerypoint/spec.md) de `v1.0` a `v1.1` incorporando el requisito `REQ-JWL-013`.
- **Estado:** Aprobado para especificación e implementación en Sprint 3.

---

## 2. Justificación de negocio

Durante los procesos de fabricación artesanal de joyería en metales preciosos (oro amarillo 18K, oro blanco 18K, oro rosa y platino 950), existen pérdidas naturales mínimas por fundición, limado, pulido y acabado. Sin embargo, cuando la pérdida supera el margen técnico esperado en taller (**5 %**), representa un riesgo financiero, de control de inventario y de cumplimiento de calidad para Aurelia S.A.S.

Actualmente la entidad `OrdenTaller` (`ordenes_taller`) almacena `peso_metal_asignado` y `peso_final_gramos`, pero no existe un cálculo automático ni una alerta visible para el `AUDITOR_TASADOR` que evidencie desviaciones anómalas antes de certificar la pieza.

---

## 3. Regla de cálculo y umbral de alerta

### Fórmula oficial

Donde una `OrdenTaller` tenga `tipo = 'FABRICACION'`, `peso_metal_asignado > 0` y `peso_final_gramos != null`:

$$\text{Merma (\%)} = \left(\frac{\text{peso\_metal\_asignado} - \text{peso\_final\_gramos}}{\text{peso\_metal\_asignado}}\right) \times 100$$

### Umbral permitido y criterios de evaluación

| Condición | Interpretación operativa | Comportamiento del sistema |
| :--- | :--- | :--- |
| `peso_metal_asignado == null` o `<= 0` o `peso_final_gramos == null` | Datos incompletos o no aplica | No ejecuta división por cero; muestra `"N/A"` o `"Pendiente"`. |
| `0 % <= Merma <= 5.00 %` | Merma dentro del margen técnico | Muestra el porcentaje calculado (2 decimales) con indicador conforme. |
| `Merma > 5.00 %` | **Exceso de merma** | Muestra alerta visual destacada al `AUDITOR_TASADOR` y deja constancia en la revisión/auditoría. |
| `Merma < 0 %` (`peso_final_gramos > peso_metal_asignado`) | Ganancia de peso (adición de gemas o soldadura adicional) | Muestra variación negativa o `"0.00 % merma"` sin falso positivo de pérdida. |

### Ejemplos numéricos de verificación

1. **Caso con alerta (`> 5 %`):**
   - `peso_metal_asignado = 10.000 g`, `peso_final_gramos = 9.200 g`
   - $\frac{10.000 - 9.200}{10.000} \times 100 = 8.00\%$ → **Dispara alerta de merma excedida (`8.00 % > 5.00 %`)**.
2. **Caso conforme (`<= 5 %`):**
   - `peso_metal_asignado = 10.000 g`, `peso_final_gramos = 9.700 g`
   - $\frac{10.000 - 9.700}{10.000} \times 100 = 3.00\%$ → **Dentro del umbral permitido (`3.00 % <= 5.00 %`)**.

---

## 4. Impacto técnico y cumplimiento constitucional

De acuerdo con [constitution.md](../../constitution.md) y [AGENTS.md](../../AGENTS.md):

- **Sin cambios destructivos de esquema:** Se reutilizan las columnas existentes `tipo`, `peso_metal_asignado` y `peso_final_gramos` en `OrdenTaller` (`ordenes_taller`).
- **Sin capa `@Service`, `@RestController` ni Lombok:** El cálculo con `BigDecimal` (`RoundingMode.HALF_UP`, escala `2`) puede exponerse mediante método auxiliar en Java puro o directamente en el `@Controller` de tasación/taller inyectando `OrdenTallerRepository` y `JewleryDao` por constructor.
- **Trazabilidad:** Cuando un certificado de tasación se emita sobre una joya cuya orden de fabricación supere el `5 %` de merma, el evento registrado en `auditoria_eventos` deberá incluir el porcentaje de merma detectado.

---

## 5. Criterios de aceptación (`Given / When / Then`)

1. **Escenario: Detección y alerta de merma mayor al 5 %**
   - **Given** una `OrdenTaller` de tipo `FABRICACION` con `peso_metal_asignado = 10.000 g` y `peso_final_gramos = 9.200 g`
   - **When** el `AUDITOR_TASADOR` consulta la pieza en el módulo de tasación o detalle de taller
   - **Then** el sistema calcula `8.00 %` de merma y muestra una alerta clara indicando que supera el `5 %` permitido.

2. **Escenario: Merma dentro del límite permitido**
   - **Given** una `OrdenTaller` de tipo `FABRICACION` con `peso_metal_asignado = 10.000 g` y `peso_final_gramos = 9.700 g`
   - **When** el `AUDITOR_TASADOR` consulta la pieza
   - **Then** el sistema muestra `3.00 %` de merma sin generar alerta de exceso.

3. **Escenario: Protección frente a valores nulos o cero**
   - **Given** una orden con `peso_metal_asignado = 0.000 g` o `null`, o con `peso_final_gramos = null`
   - **When** se evalúa el cálculo de merma
   - **Then** no se produce ninguna excepción aritmética (`ArithmeticException`) y la vista indica que el cálculo no aplica o está pendiente.
