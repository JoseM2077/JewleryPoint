package com.jewlerypoint.app.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.jewlerypoint.app.model.CitaCalendario;

/**
 * Repositorio JPA para citas comerciales y entregas vinculables a calendario.
 */
public interface CitaCalendarioRepository extends JpaRepository<CitaCalendario, Long> {

	Optional<CitaCalendario> findByGoogleEventId(String googleEventId);

	List<CitaCalendario> findAllByOrderByFechaInicioAsc();

	@EntityGraph(attributePaths = { "cliente", "asesor", "orden" })
	List<CitaCalendario> findAllByOrderByFechaInicioDesc();

	@Query("SELECT COUNT(c) > 0 FROM CitaCalendario c "
		+ "WHERE c.estado = 'AGENDADA' "
		+ "AND (c.asesor.id = :asesorId OR c.cliente.id = :clienteId) "
		+ "AND c.fechaInicio < :fechaFin "
		+ "AND c.fechaFin > :fechaInicio")
	boolean existeSolapamiento(
		@Param("asesorId") Long asesorId,
		@Param("clienteId") Long clienteId,
		@Param("fechaInicio") LocalDateTime fechaInicio,
		@Param("fechaFin") LocalDateTime fechaFin
	);
}
