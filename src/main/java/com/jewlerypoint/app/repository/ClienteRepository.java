package com.jewlerypoint.app.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jewlerypoint.app.model.Cliente;

/**
 * Repositorio JPA para la gestión de clientes.
 */
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

	boolean existsByDocumento(String documento);

	boolean existsByCorreo(String correo);

	Optional<Cliente> findByDocumento(String documento);
}
