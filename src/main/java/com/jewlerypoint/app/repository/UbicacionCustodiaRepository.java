package com.jewlerypoint.app.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jewlerypoint.app.model.UbicacionCustodia;

/**
 * Repositorio JPA para ubicaciones físicas de custodia.
 */
public interface UbicacionCustodiaRepository extends JpaRepository<UbicacionCustodia, Long> {

	Optional<UbicacionCustodia> findByCodigo(String codigo);

	boolean existsByCodigo(String codigo);
}
