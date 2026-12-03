package com.jewlerypoint.app.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jewlerypoint.app.model.AuditoriaEvento;

/**
 * Repositorio JPA para eventos de auditoría en UTC.
 */
public interface AuditoriaEventoRepository extends JpaRepository<AuditoriaEvento, Long> {

	List<AuditoriaEvento> findAllByOrderByFechaHoraUtcDesc();
}
