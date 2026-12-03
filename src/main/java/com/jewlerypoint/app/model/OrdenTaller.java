package com.jewlerypoint.app.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Entidad JPA que representa una orden de trabajo en el taller de orfebrería.
 */
@Entity
@Table(name = "ordenes_taller")
public class OrdenTaller {

	public static final String TIPO_FABRICACION = "FABRICACION";
	public static final String TIPO_REPARACION = "REPARACION";
	public static final String TIPO_ENGARCE = "ENGARCE";

	public static final String ESTADO_PENDIENTE = "PENDIENTE";
	public static final String ESTADO_EN_PROCESO = "EN_PROCESO";
	public static final String ESTADO_LISTA_TASACION = "LISTA_TASACION";
	public static final String ESTADO_FINALIZADA = "FINALIZADA";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Column(name = "codigo_orden", nullable = false, unique = true, length = 50)
	private String codigoOrden;

	@NotBlank
	@Pattern(regexp = "FABRICACION|REPARACION|ENGARCE")
	@Column(name = "tipo", nullable = false, length = 20)
	private String tipo;

	@NotBlank
	@Column(name = "descripcion_trabajo", nullable = false, length = 500)
	private String descripcionTrabajo;

	@DecimalMin("0.00")
	@Column(name = "peso_metal_asignado", precision = 10, scale = 3)
	private BigDecimal pesoMetalAsignado;

	@DecimalMin("0.00")
	@Column(name = "peso_final_gramos", precision = 10, scale = 3)
	private BigDecimal pesoFinalGramos;

	@NotNull
	@Column(name = "fecha_entrega_estimada", nullable = false)
	private LocalDate fechaEntregaEstimada;

	@NotBlank
	@Pattern(regexp = "PENDIENTE|EN_PROCESO|LISTA_TASACION|FINALIZADA")
	@Column(name = "estado", nullable = false, length = 25)
	private String estado;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "cliente_id", nullable = false)
	private Cliente cliente;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "orfebre_id", nullable = false)
	private Usuario orfebre;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "joya_id")
	private Joya joya;

	public OrdenTaller() {
	}

	public OrdenTaller(
		String codigoOrden,
		String tipo,
		String descripcionTrabajo,
		BigDecimal pesoMetalAsignado,
		BigDecimal pesoFinalGramos,
		LocalDate fechaEntregaEstimada,
		String estado,
		Cliente cliente,
		Usuario orfebre,
		Joya joya
	) {
		this.codigoOrden = codigoOrden;
		this.tipo = tipo;
		this.descripcionTrabajo = descripcionTrabajo;
		this.pesoMetalAsignado = pesoMetalAsignado;
		this.pesoFinalGramos = pesoFinalGramos;
		this.fechaEntregaEstimada = fechaEntregaEstimada;
		this.estado = estado;
		this.cliente = cliente;
		this.orfebre = orfebre;
		this.joya = joya;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getCodigoOrden() {
		return codigoOrden;
	}

	public void setCodigoOrden(String codigoOrden) {
		this.codigoOrden = codigoOrden;
	}

	public String getTipo() {
		return tipo;
	}

	public void setTipo(String tipo) {
		this.tipo = tipo;
	}

	public String getDescripcionTrabajo() {
		return descripcionTrabajo;
	}

	public void setDescripcionTrabajo(String descripcionTrabajo) {
		this.descripcionTrabajo = descripcionTrabajo;
	}

	public BigDecimal getPesoMetalAsignado() {
		return pesoMetalAsignado;
	}

	public void setPesoMetalAsignado(BigDecimal pesoMetalAsignado) {
		this.pesoMetalAsignado = pesoMetalAsignado;
	}

	public BigDecimal getPesoFinalGramos() {
		return pesoFinalGramos;
	}

	public void setPesoFinalGramos(BigDecimal pesoFinalGramos) {
		this.pesoFinalGramos = pesoFinalGramos;
	}

	public LocalDate getFechaEntregaEstimada() {
		return fechaEntregaEstimada;
	}

	public void setFechaEntregaEstimada(LocalDate fechaEntregaEstimada) {
		this.fechaEntregaEstimada = fechaEntregaEstimada;
	}

	public String getEstado() {
		return estado;
	}

	public void setEstado(String estado) {
		this.estado = estado;
	}

	public Cliente getCliente() {
		return cliente;
	}

	public void setCliente(Cliente cliente) {
		this.cliente = cliente;
	}

	public Usuario getOrfebre() {
		return orfebre;
	}

	public void setOrfebre(Usuario orfebre) {
		this.orfebre = orfebre;
	}

	public Joya getJoya() {
		return joya;
	}

	public void setJoya(Joya joya) {
		this.joya = joya;
	}

	/**
	 * Calcula el porcentaje de merma según CR-001: ((pesoMetalAsignado - pesoFinalGramos) / pesoMetalAsignado) * 100.
	 */
	@Transient
	public BigDecimal getPorcentajeMerma() {
		if (pesoMetalAsignado == null || pesoFinalGramos == null
			|| pesoMetalAsignado.compareTo(BigDecimal.ZERO) <= 0) {
			return null;
		}
		return pesoMetalAsignado.subtract(pesoFinalGramos)
			.multiply(new BigDecimal("100"))
			.divide(pesoMetalAsignado, 2, RoundingMode.HALF_UP);
	}
}
