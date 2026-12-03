package com.jewlerypoint.app.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.jewlerypoint.app.model.Joya;

/**
 * Repositorio JPA para el inventario y catálogo de joyas.
 */
public interface JoyaRepository extends JpaRepository<Joya, Long> {

	boolean existsByCodigoSku(String codigoSku);

	Optional<Joya> findByCodigoSku(String codigoSku);

	@EntityGraph(attributePaths = { "categoria", "ubicacion" })
	List<Joya> findByEstadoOrderByIdDesc(String estado);

	long countByEstado(String estado);

	@Query("SELECT j FROM Joya j JOIN FETCH j.categoria JOIN FETCH j.ubicacion WHERE j.estado = :estado ORDER BY j.id DESC")
	List<Joya> findByEstadoConRelaciones(@Param("estado") String estado);

	@Query("SELECT j FROM Joya j JOIN FETCH j.categoria JOIN FETCH j.ubicacion ORDER BY j.id ASC")
	List<Joya> findAllConRelaciones();
}
