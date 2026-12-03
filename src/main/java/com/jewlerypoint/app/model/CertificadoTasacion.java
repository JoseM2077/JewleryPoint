package com.jewlerypoint.app.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Entidad JPA que registra el certificado único de tasación de una joya.
 */
@Entity
@Table(name = "certificados_tasacion")
public class CertificadoTasacion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Column(name = "numero_certificado", nullable = false, unique = true, length = 60)
	private String numeroCertificado;

	@NotBlank
	@Column(name = "pureza_verificada", nullable = false, length = 60)
	private String purezaVerificada;

	@Column(name = "piedra_principal", length = 100)
	private String piedraPrincipal;

	@NotNull
	@DecimalMin("0.01")
	@Column(name = "peso_final_gramos", nullable = false, precision = 10, scale = 3)
	private BigDecimal pesoFinalGramos;

	@Column(name = "observaciones", length = 500)
	private String observaciones;

	@NotNull
	@Column(name = "fecha_emision", nullable = false)
	private LocalDate fechaEmision;

	@NotNull
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "joya_id", nullable = false, unique = true)
	private Joya joya;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "tasador_id", nullable = false)
	private Usuario tasador;

	public CertificadoTasacion() {
	}

	public CertificadoTasacion(
		String numeroCertificado,
		String purezaVerificada,
		String piedraPrincipal,
		BigDecimal pesoFinalGramos,
		String observaciones,
		LocalDate fechaEmision,
		Joya joya,
		Usuario tasador
	) {
		this.numeroCertificado = numeroCertificado;
		this.purezaVerificada = purezaVerificada;
		this.piedraPrincipal = piedraPrincipal;
		this.pesoFinalGramos = pesoFinalGramos;
		this.observaciones = observaciones;
		this.fechaEmision = fechaEmision;
		this.joya = joya;
		this.tasador = tasador;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getNumeroCertificado() {
		return numeroCertificado;
	}

	public void setNumeroCertificado(String numeroCertificado) {
		this.numeroCertificado = numeroCertificado;
	}

	public String getPurezaVerificada() {
		return purezaVerificada;
	}

	public void setPurezaVerificada(String purezaVerificada) {
		this.purezaVerificada = purezaVerificada;
	}

	public String getPiedraPrincipal() {
		return piedraPrincipal;
	}

	public void setPiedraPrincipal(String piedraPrincipal) {
		this.piedraPrincipal = piedraPrincipal;
	}

	public BigDecimal getPesoFinalGramos() {
		return pesoFinalGramos;
	}

	public void setPesoFinalGramos(BigDecimal pesoFinalGramos) {
		this.pesoFinalGramos = pesoFinalGramos;
	}

	public String getObservaciones() {
		return observaciones;
	}

	public void setObservaciones(String observaciones) {
		this.observaciones = observaciones;
	}

	public LocalDate getFechaEmision() {
		return fechaEmision;
	}

	public void setFechaEmision(LocalDate fechaEmision) {
		this.fechaEmision = fechaEmision;
	}

	public Joya getJoya() {
		return joya;
	}

	public void setJoya(Joya joya) {
		this.joya = joya;
	}

	public Usuario getTasador() {
		return tasador;
	}

	public void setTasador(Usuario tasador) {
		this.tasador = tasador;
	}
}
