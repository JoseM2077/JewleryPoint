package com.jewlerypoint.app.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Entidad JPA para la trazabilidad inmutable de eventos y auditoría en UTC.
 */
@Entity
@Table(
	name = "auditoria_eventos",
	indexes = {
		@Index(name = "idx_auditoria_fecha_utc", columnList = "fecha_hora_utc"),
		@Index(name = "idx_auditoria_usuario", columnList = "usuario_correo")
	}
)
public class AuditoriaEvento {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotNull
	@Column(name = "fecha_hora_utc", nullable = false)
	private LocalDateTime fechaHoraUtc;

	@NotBlank
	@Column(name = "usuario_correo", nullable = false, length = 150)
	private String usuarioCorreo;

	@NotBlank
	@Column(name = "rol_usuario", nullable = false, length = 40)
	private String rolUsuario;

	@NotBlank
	@Column(name = "accion", nullable = false, length = 100)
	private String accion;

	@NotBlank
	@Column(name = "entidad_afectada", nullable = false, length = 80)
	private String entidadAfectada;

	@Column(name = "registro_id", length = 64)
	private String registroId;

	@Column(name = "detalle", length = 500)
	private String detalle;

	public AuditoriaEvento() {
	}

	public AuditoriaEvento(
		LocalDateTime fechaHoraUtc,
		String usuarioCorreo,
		String rolUsuario,
		String accion,
		String entidadAfectada,
		String registroId,
		String detalle
	) {
		this.fechaHoraUtc = fechaHoraUtc;
		this.usuarioCorreo = usuarioCorreo;
		this.rolUsuario = rolUsuario;
		this.accion = accion;
		this.entidadAfectada = entidadAfectada;
		this.registroId = registroId;
		this.detalle = detalle;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public LocalDateTime getFechaHoraUtc() {
		return fechaHoraUtc;
	}

	public void setFechaHoraUtc(LocalDateTime fechaHoraUtc) {
		this.fechaHoraUtc = fechaHoraUtc;
	}

	public String getUsuarioCorreo() {
		return usuarioCorreo;
	}

	public void setUsuarioCorreo(String usuarioCorreo) {
		this.usuarioCorreo = usuarioCorreo;
	}

	public String getRolUsuario() {
		return rolUsuario;
	}

	public void setRolUsuario(String rolUsuario) {
		this.rolUsuario = rolUsuario;
	}

	public String getAccion() {
		return accion;
	}

	public void setAccion(String accion) {
		this.accion = accion;
	}

	public String getEntidadAfectada() {
		return entidadAfectada;
	}

	public void setEntidadAfectada(String entidadAfectada) {
		this.entidadAfectada = entidadAfectada;
	}

	public String getRegistroId() {
		return registroId;
	}

	public void setRegistroId(String registroId) {
		this.registroId = registroId;
	}

	public String getDetalle() {
		return detalle;
	}

	public void setDetalle(String detalle) {
		this.detalle = detalle;
	}
}
