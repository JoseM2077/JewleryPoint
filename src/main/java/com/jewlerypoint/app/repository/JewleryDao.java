package com.jewlerypoint.app.repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.jewlerypoint.app.model.AuditoriaEvento;
import com.jewlerypoint.app.model.Joya;
import com.jewlerypoint.app.model.OrdenTaller;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

/**
 * DAO basado en EntityManager para trazabilidad de auditoría en UTC y consultas dinámicas del catálogo.
 */
@Repository
@Transactional
public class JewleryDao {

	@PersistenceContext
	private EntityManager entityManager;

	/**
	 * Registra un evento de auditoría persistente con marca temporal en UTC.
	 */
	public void registrarAuditoria(
		String correo,
		String rol,
		String accion,
		String entidad,
		String registroId,
		String detalle
	) {
		AuditoriaEvento evento = new AuditoriaEvento(
			LocalDateTime.now(ZoneOffset.UTC),
			normalizarObligatorio(correo, "sistema@jewlerypoint.com", 150),
			normalizarObligatorio(rol, "SIN_ROL", 40),
			normalizarObligatorio(accion, "EVENTO", 100),
			normalizarObligatorio(entidad, "SISTEMA", 80),
			truncarOpcional(registroId, 64),
			truncarOpcional(detalle, 500)
		);
		entityManager.persist(evento);
	}

	/**
	 * Consulta joyas aplicando dinámicamente los filtros no nulos ni vacíos mediante JPQL parametrizado.
	 */
	@Transactional(readOnly = true)
	public List<Joya> buscarJoyasFiltradas(Long categoriaId, String metal, String estado, Long ubicacionId) {
		StringBuilder jpql = new StringBuilder(
			"SELECT j FROM Joya j JOIN FETCH j.categoria c JOIN FETCH j.ubicacion u WHERE 1 = 1"
		);

		boolean filtrarCategoria = categoriaId != null;
		boolean filtrarMetal = metal != null && !metal.isBlank();
		boolean filtrarEstado = estado != null && !estado.isBlank();
		boolean filtrarUbicacion = ubicacionId != null;

		if (filtrarCategoria) {
			jpql.append(" AND c.id = :categoriaId");
		}
		if (filtrarMetal) {
			jpql.append(" AND LOWER(j.metal) LIKE LOWER(:metal)");
		}
		if (filtrarEstado) {
			jpql.append(" AND j.estado = :estado");
		}
		if (filtrarUbicacion) {
			jpql.append(" AND u.id = :ubicacionId");
		}

		jpql.append(" ORDER BY j.id DESC");

		TypedQuery<Joya> query = entityManager.createQuery(jpql.toString(), Joya.class);

		if (filtrarCategoria) {
			query.setParameter("categoriaId", categoriaId);
		}
		if (filtrarMetal) {
			query.setParameter("metal", "%" + metal.trim() + "%");
		}
		if (filtrarEstado) {
			query.setParameter("estado", estado.trim());
		}
		if (filtrarUbicacion) {
			query.setParameter("ubicacionId", ubicacionId);
		}

		return query.getResultList();
	}

	/**
	 * Consulta auditoría en modo solo lectura con filtros dinámicos parametrizados (máximo 200 registros).
	 */
	@Transactional(readOnly = true)
	public List<AuditoriaEvento> buscarAuditoriaFiltrada(
		String correo,
		String entidad,
		String accion,
		LocalDate fechaDesde,
		LocalDate fechaHasta
	) {
		StringBuilder jpql = new StringBuilder("SELECT a FROM AuditoriaEvento a WHERE 1 = 1");

		boolean filtrarCorreo = correo != null && !correo.isBlank();
		boolean filtrarEntidad = entidad != null && !entidad.isBlank();
		boolean filtrarAccion = accion != null && !accion.isBlank();
		boolean filtrarDesde = fechaDesde != null;
		boolean filtrarHasta = fechaHasta != null;

		if (filtrarCorreo) {
			jpql.append(" AND LOWER(a.usuarioCorreo) LIKE LOWER(:correo)");
		}
		if (filtrarEntidad) {
			jpql.append(" AND LOWER(a.entidadAfectada) LIKE LOWER(:entidad)");
		}
		if (filtrarAccion) {
			jpql.append(" AND LOWER(a.accion) LIKE LOWER(:accion)");
		}
		if (filtrarDesde) {
			jpql.append(" AND a.fechaHoraUtc >= :fechaDesde");
		}
		if (filtrarHasta) {
			jpql.append(" AND a.fechaHoraUtc <= :fechaHasta");
		}

		jpql.append(" ORDER BY a.fechaHoraUtc DESC");

		TypedQuery<AuditoriaEvento> query = entityManager.createQuery(jpql.toString(), AuditoriaEvento.class);

		if (filtrarCorreo) {
			query.setParameter("correo", "%" + correo.trim() + "%");
		}
		if (filtrarEntidad) {
			query.setParameter("entidad", "%" + entidad.trim() + "%");
		}
		if (filtrarAccion) {
			query.setParameter("accion", "%" + accion.trim() + "%");
		}
		if (filtrarDesde) {
			query.setParameter("fechaDesde", fechaDesde.atStartOfDay());
		}
		if (filtrarHasta) {
			query.setParameter("fechaHasta", fechaHasta.atTime(LocalTime.MAX));
		}

		query.setMaxResults(200);
		return query.getResultList();
	}

	/**
	 * Consulta órdenes de fabricación cuya merma supere el umbral permitido del 5.0 % (CR-001 / REQ-JWL-013).
	 */
	@Transactional(readOnly = true)
	public List<OrdenTaller> buscarOrdenesConMermaExcedida() {
		String jpql = "SELECT o FROM OrdenTaller o "
			+ "JOIN FETCH o.cliente "
			+ "JOIN FETCH o.orfebre "
			+ "LEFT JOIN FETCH o.joya "
			+ "WHERE o.tipo = :tipoFabricacion "
			+ "AND o.pesoMetalAsignado IS NOT NULL "
			+ "AND o.pesoMetalAsignado > 0 "
			+ "AND o.pesoFinalGramos IS NOT NULL "
			+ "ORDER BY o.id DESC";

		List<OrdenTaller> candidatas = entityManager.createQuery(jpql, OrdenTaller.class)
			.setParameter("tipoFabricacion", OrdenTaller.TIPO_FABRICACION)
			.getResultList();

		BigDecimal umbral = new BigDecimal("5.0");
		BigDecimal cien = new BigDecimal("100");

		return candidatas.stream()
			.filter(o -> {
				BigDecimal asignado = o.getPesoMetalAsignado();
				BigDecimal pesoFinal = o.getPesoFinalGramos();
				if (asignado == null || pesoFinal == null || asignado.compareTo(BigDecimal.ZERO) <= 0) {
					return false;
				}
				BigDecimal porcentajeMerma = asignado.subtract(pesoFinal)
					.multiply(cien)
					.divide(asignado, 4, RoundingMode.HALF_UP);
				return porcentajeMerma.compareTo(umbral) > 0;
			})
			.toList();
	}

	private String normalizarObligatorio(String valor, String valorPorDefecto, int maxLongitud) {
		if (valor == null || valor.isBlank()) {
			return valorPorDefecto;
		}
		String limpio = valor.trim();
		return (limpio.length() > maxLongitud) ? limpio.substring(0, maxLongitud) : limpio;
	}

	private String truncarOpcional(String valor, int maxLongitud) {
		if (valor == null || valor.isBlank()) {
			return null;
		}
		String limpio = valor.trim();
		return (limpio.length() > maxLongitud) ? limpio.substring(0, maxLongitud) : limpio;
	}
}
