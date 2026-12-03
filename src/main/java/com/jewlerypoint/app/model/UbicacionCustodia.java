package com.jewlerypoint.app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Entidad JPA que representa una ubicación física de custodia de joyas.
 */
@Entity
@Table(name = "ubicaciones_custodia")
public class UbicacionCustodia {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Column(name = "codigo", nullable = false, unique = true, length = 30)
	private String codigo;

	@NotBlank
	@Column(name = "nombre", nullable = false, length = 100)
	private String nombre;

	@NotBlank
	@Column(name = "tipo", nullable = false, length = 50)
	private String tipo;

	@NotNull
	@Min(1)
	@Column(name = "capacidad_maxima", nullable = false)
	private Integer capacidadMaxima;

	public UbicacionCustodia() {
	}

	public UbicacionCustodia(String codigo, String nombre, String tipo, Integer capacidadMaxima) {
		this.codigo = codigo;
		this.nombre = nombre;
		this.tipo = tipo;
		this.capacidadMaxima = capacidadMaxima;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getCodigo() {
		return codigo;
	}

	public void setCodigo(String codigo) {
		this.codigo = codigo;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getTipo() {
		return tipo;
	}

	public void setTipo(String tipo) {
		this.tipo = tipo;
	}

	public Integer getCapacidadMaxima() {
		return capacidadMaxima;
	}

	public void setCapacidadMaxima(Integer capacidadMaxima) {
		this.capacidadMaxima = capacidadMaxima;
	}
}
