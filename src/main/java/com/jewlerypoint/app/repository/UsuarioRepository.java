package com.jewlerypoint.app.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jewlerypoint.app.model.RolUsuario;
import com.jewlerypoint.app.model.Usuario;

/**
 * Repositorio JPA para la gestión de usuarios del sistema.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	Optional<Usuario> findByCorreo(String correo);

	boolean existsByCorreo(String correo);

	List<Usuario> findByRolAndActivoTrue(RolUsuario rol);
}
