package com.jewlerypoint.app.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Entidad JPA que representa una cita comercial o de entrega vinculable a Google Calendar.
 */
@Entity
@Table(name = "citas_calendario")
public class CitaCalendario {

	public static final String TIPO_VALORACION = "VALORACION";
	public static final String TIPO_DISENO_MEDIDA = "DISENO_MEDIDA";
	public static final String TIPO_ENTREGA = "ENTREGA";

	public static final String ESTADO_AGENDADA = "AGENDADA";
	public static final String ESTADO_COMPLETADA = "COMPLETADA";
	public static final String ESTADO_CANCELADA = "CANCELADA";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "google_event_id", unique = true, nullable = true, length = 128)
	private String googleEventId;

	@NotBlank
	@Column(name = "titulo", nullable = false, length = 150)
	private String titulo;

	@NotBlank
	@Pattern(regexp = "VALORACION|DISENO_MEDIDA|ENTREGA")
	@Column(name = "tipo_cita", nullable = false, length = 25)
	private String tipoCita;

	@NotNull
	@Column(name = "fecha_inicio", nullable = false)
	private LocalDateTime fechaInicio;

	@NotNull
	@Column(name = "fecha_fin", nullable = false)
	private LocalDateTime fechaFin;

	@NotBlank
	@Pattern(regexp = "AGENDADA|COMPLETADA|CANCELADA")
	@Column(name = "estado", nullable = false, length = 20)
	private String estado;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "cliente_id", nullable = false)
	private Cliente cliente;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "asesor_id", nullable = false)
	private Usuario asesor;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "orden_id", nullable = true)
	private OrdenTaller orden;

	public CitaCalendario() {
	}

	public CitaCalendario(
		String googleEventId,
		String titulo,
		String tipoCita,
		LocalDateTime fechaInicio,
		LocalDateTime fechaFin,
		String estado,
		Cliente cliente,
		Usuario asesor,
		OrdenTaller orden
	) {
		this.googleEventId = googleEventId;
		this.titulo = titulo;
		this.tipoCita = tipoCita;
		this.fechaInicio = fechaInicio;
		this.fechaFin = fechaFin;
		this.estado = estado;
		this.cliente = cliente;
		this.asesor = asesor;
		this.orden = orden;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getGoogleEventId() {
		return googleEventId;
	}

	public void setGoogleEventId(String googleEventId) {
		this.googleEventId = googleEventId;
	}

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public String getTipoCita() {
		return tipoCita;
	}

	public void setTipoCita(String tipoCita) {
		this.tipoCita = tipoCita;
	}

	public LocalDateTime getFechaInicio() {
		return fechaInicio;
	}

	public void setFechaInicio(LocalDateTime fechaInicio) {
		this.fechaInicio = fechaInicio;
	}

	public LocalDateTime getFechaFin() {
		return fechaFin;
	}

	public void setFechaFin(LocalDateTime fechaFin) {
		this.fechaFin = fechaFin;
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

	public Usuario getAsesor() {
		return asesor;
	}

	public void setAsesor(Usuario asesor) {
		this.asesor = asesor;
	}

	public OrdenTaller getOrden() {
		return orden;
	}

	public void setOrden(OrdenTaller orden) {
		this.orden = orden;
	}
}
