package com.jewlerypoint.app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Entidad JPA que representa a un cliente de la joyería.
 */
@Entity
@Table(name = "clientes")
public class Cliente {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Column(name = "documento", nullable = false, unique = true, length = 40)
	private String documento;

	@NotBlank
	@Column(name = "nombre_completo", nullable = false, length = 120)
	private String nombreCompleto;

	@NotBlank
	@Column(name = "telefono", nullable = false, length = 30)
	private String telefono;

	@NotBlank
	@Email
	@Column(name = "correo", nullable = false, unique = true, length = 150)
	private String correo;

	@Column(name = "direccion", length = 200)
	private String direccion;

	public Cliente() {
	}

	public Cliente(String documento, String nombreCompleto, String telefono, String correo, String direccion) {
		this.documento = documento;
		this.nombreCompleto = nombreCompleto;
		this.telefono = telefono;
		this.correo = correo;
		this.direccion = direccion;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getDocumento() {
		return documento;
	}

	public void setDocumento(String documento) {
		this.documento = documento;
	}

	public String getNombreCompleto() {
		return nombreCompleto;
	}

	public void setNombreCompleto(String nombreCompleto) {
		this.nombreCompleto = nombreCompleto;
	}

	public String getTelefono() {
		return telefono;
	}

	public void setTelefono(String telefono) {
		this.telefono = telefono;
	}

	public String getCorreo() {
		return correo;
	}

	public void setCorreo(String correo) {
		this.correo = correo;
	}

	public String getDireccion() {
		return direccion;
	}

	public void setDireccion(String direccion) {
		this.direccion = direccion;
	}
}
