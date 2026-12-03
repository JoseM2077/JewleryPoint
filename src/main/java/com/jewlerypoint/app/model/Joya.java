package com.jewlerypoint.app.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Entidad JPA que representa una joya inventariada bajo código SKU único.
 */
@Entity
@Table(
	name = "joyas",
	indexes = {
		@Index(name = "idx_joyas_categoria", columnList = "categoria_id"),
		@Index(name = "idx_joyas_metal", columnList = "metal"),
		@Index(name = "idx_joyas_estado", columnList = "estado"),
		@Index(name = "idx_joyas_ubicacion", columnList = "ubicacion_id")
	}
)
public class Joya {

	public static final String ESTADO_EN_TALLER = "EN_TALLER";
	public static final String ESTADO_LISTA_TASACION = "LISTA_TASACION";
	public static final String ESTADO_EN_BOVEDA = "EN_BOVEDA";
	public static final String ESTADO_EN_VITRINA = "EN_VITRINA";
	public static final String ESTADO_ENTREGADA = "ENTREGADA";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Column(name = "codigo_sku", nullable = false, unique = true, length = 50)
	private String codigoSku;

	@NotBlank
	@Column(name = "nombre", nullable = false, length = 150)
	private String nombre;

	@NotBlank
	@Column(name = "metal", nullable = false, length = 60)
	private String metal;

	@NotBlank
	@Column(name = "quilataje", nullable = false, length = 30)
	private String quilataje;

	@NotNull
	@DecimalMin("0.01")
	@Column(name = "peso_gramos", nullable = false, precision = 10, scale = 3)
	private BigDecimal pesoGramos;

	@NotNull
	@DecimalMin("0.00")
	@Column(name = "precio_venta", nullable = false, precision = 14, scale = 2)
	private BigDecimal precioVenta;

	@NotBlank
	@Pattern(regexp = "EN_TALLER|LISTA_TASACION|EN_BOVEDA|EN_VITRINA|ENTREGADA")
	@Column(name = "estado", nullable = false, length = 20)
	private String estado;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "categoria_id", nullable = false)
	private CategoriaJoya categoria;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ubicacion_id", nullable = false)
	private UbicacionCustodia ubicacion;

	@Column(name = "imagen_url", length = 500)
	private String imagenUrl;

	public Joya() {
	}

	public Joya(
		String codigoSku,
		String nombre,
		String metal,
		String quilataje,
		BigDecimal pesoGramos,
		BigDecimal precioVenta,
		String estado,
		CategoriaJoya categoria,
		UbicacionCustodia ubicacion
	) {
		this(codigoSku, nombre, metal, quilataje, pesoGramos, precioVenta, estado, categoria, ubicacion, null);
	}

	public Joya(
		String codigoSku,
		String nombre,
		String metal,
		String quilataje,
		BigDecimal pesoGramos,
		BigDecimal precioVenta,
		String estado,
		CategoriaJoya categoria,
		UbicacionCustodia ubicacion,
		String imagenUrl
	) {
		this.codigoSku = codigoSku;
		this.nombre = nombre;
		this.metal = metal;
		this.quilataje = quilataje;
		this.pesoGramos = pesoGramos;
		this.precioVenta = precioVenta;
		this.estado = estado;
		this.categoria = categoria;
		this.ubicacion = ubicacion;
		this.imagenUrl = imagenUrl;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getCodigoSku() {
		return codigoSku;
	}

	public void setCodigoSku(String codigoSku) {
		this.codigoSku = codigoSku;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getMetal() {
		return metal;
	}

	public void setMetal(String metal) {
		this.metal = metal;
	}

	public String getQuilataje() {
		return quilataje;
	}

	public void setQuilataje(String quilataje) {
		this.quilataje = quilataje;
	}

	public BigDecimal getPesoGramos() {
		return pesoGramos;
	}

	public void setPesoGramos(BigDecimal pesoGramos) {
		this.pesoGramos = pesoGramos;
	}

	public BigDecimal getPrecioVenta() {
		return precioVenta;
	}

	public void setPrecioVenta(BigDecimal precioVenta) {
		this.precioVenta = precioVenta;
	}

	public String getEstado() {
		return estado;
	}

	public void setEstado(String estado) {
		this.estado = estado;
	}

	public CategoriaJoya getCategoria() {
		return categoria;
	}

	public void setCategoria(CategoriaJoya categoria) {
		this.categoria = categoria;
	}

	public UbicacionCustodia getUbicacion() {
		return ubicacion;
	}

	public void setUbicacion(UbicacionCustodia ubicacion) {
		this.ubicacion = ubicacion;
	}

	public String getImagenUrl() {
		return imagenUrl;
	}

	public void setImagenUrl(String imagenUrl) {
		this.imagenUrl = imagenUrl;
	}
}
