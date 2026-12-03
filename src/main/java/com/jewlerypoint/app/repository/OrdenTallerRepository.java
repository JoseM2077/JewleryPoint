package com.jewlerypoint.app.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.jewlerypoint.app.model.OrdenTaller;

/**
 * Repositorio JPA para las órdenes de trabajo en taller.
 */
public interface OrdenTallerRepository extends JpaRepository<OrdenTaller, Long> {

	boolean existsByCodigoOrden(String codigoOrden);

	Optional<OrdenTaller> findByCodigoOrden(String codigoOrden);

	@EntityGraph(attributePaths = { "cliente", "orfebre", "joya" })
	List<OrdenTaller> findByOrfebreIdOrderByFechaEntregaEstimadaAsc(Long orfebreId);

	@EntityGraph(attributePaths = { "cliente", "orfebre", "joya" })
	List<OrdenTaller> findAllByOrderByIdDesc();

	Optional<OrdenTaller> findFirstByJoyaIdAndEstadoOrderByIdDesc(Long joyaId, String estado);
}
