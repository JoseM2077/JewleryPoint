package com.jewlerypoint.app.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.jewlerypoint.app.model.CertificadoTasacion;

/**
 * Repositorio JPA para certificados de tasación emitidos.
 */
public interface CertificadoTasacionRepository extends JpaRepository<CertificadoTasacion, Long> {

	boolean existsByNumeroCertificado(String numeroCertificado);

	boolean existsByJoyaId(Long joyaId);

	Optional<CertificadoTasacion> findByJoyaId(Long joyaId);

	@EntityGraph(attributePaths = { "joya", "tasador" })
	List<CertificadoTasacion> findAllByOrderByFechaEmisionDesc();
}
