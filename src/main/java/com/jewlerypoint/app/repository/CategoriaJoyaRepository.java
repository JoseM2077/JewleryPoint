package com.jewlerypoint.app.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jewlerypoint.app.model.CategoriaJoya;

/**
 * Repositorio JPA para las categorías de joyas.
 */
public interface CategoriaJoyaRepository extends JpaRepository<CategoriaJoya, Long> {

	Optional<CategoriaJoya> findByNombre(String nombre);

	boolean existsByNombre(String nombre);

	boolean existsByNombreIgnoreCase(String nombre);
}
