package com.jewlerypoint.app.controller;

import java.util.Optional;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jewlerypoint.app.model.RolUsuario;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.JewleryDao;
import com.jewlerypoint.app.repository.UsuarioRepository;

import jakarta.servlet.http.HttpSession;

/**
 * Controlador MVC administrativo para gestión de cuentas de usuario y sus roles.
 */
@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

	private final UsuarioRepository usuarioRepository;
	private final JewleryDao jewleryDao;
	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public AdminUsuarioController(UsuarioRepository usuarioRepository, JewleryDao jewleryDao) {
		this.usuarioRepository = usuarioRepository;
		this.jewleryDao = jewleryDao;
	}

	@GetMapping
	public String listarUsuarios(Model model) {
		model.addAttribute("usuarios", usuarioRepository.findAll());
		model.addAttribute("roles", RolUsuario.values());
		return "admin/usuarios";
	}

	@PostMapping("/guardar")
	public String guardarUsuario(
		@RequestParam String nombreCompleto,
		@RequestParam String correo,
		@RequestParam String password,
		@RequestParam RolUsuario rol,
		HttpSession session,
		RedirectAttributes flash
	) {
		String nombreLimpio = (nombreCompleto != null) ? nombreCompleto.trim() : "";
		String correoLimpio = (correo != null) ? correo.trim().toLowerCase() : "";

		if (nombreLimpio.isEmpty() || correoLimpio.isEmpty() || password == null || password.isBlank() || rol == null) {
			flash.addFlashAttribute("error", "Todos los campos obligatorios deben completarse.");
			return "redirect:/admin/usuarios";
		}

		if (usuarioRepository.existsByCorreo(correoLimpio)) {
			flash.addFlashAttribute("error", "El correo '" + correoLimpio + "' ya está registrado.");
			return "redirect:/admin/usuarios";
		}

		Usuario nuevo = new Usuario(
			nombreLimpio,
			correoLimpio,
			passwordEncoder.encode(password),
			rol,
			true
		);
		Usuario guardado = usuarioRepository.save(nuevo);

		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");
		String actorCorreo = (actor != null) ? actor.getCorreo() : "admin@jewlerypoint.com";
		String actorRol = (actor != null && actor.getRol() != null) ? actor.getRol().name() : RolUsuario.ADMINISTRADOR.name();

		jewleryDao.registrarAuditoria(
			actorCorreo,
			actorRol,
			"CREAR_USUARIO",
			"USUARIO",
			String.valueOf(guardado.getId()),
			"Creación de usuario " + guardado.getCorreo() + " con rol " + guardado.getRol().name()
		);

		flash.addFlashAttribute("exito", "Usuario creado correctamente.");
		return "redirect:/admin/usuarios";
	}

	@PostMapping("/toggle/{id}")
	public String alternarEstadoUsuario(
		@PathVariable Long id,
		HttpSession session,
		RedirectAttributes flash
	) {
		Optional<Usuario> usuarioOpt = usuarioRepository.findById(id);
		if (usuarioOpt.isEmpty()) {
			flash.addFlashAttribute("error", "Usuario no encontrado.");
			return "redirect:/admin/usuarios";
		}

		Usuario usuario = usuarioOpt.get();
		usuario.setActivo(!usuario.isActivo());
		Usuario actualizado = usuarioRepository.save(usuario);

		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");
		String actorCorreo = (actor != null) ? actor.getCorreo() : "admin@jewlerypoint.com";
		String actorRol = (actor != null && actor.getRol() != null) ? actor.getRol().name() : RolUsuario.ADMINISTRADOR.name();

		jewleryDao.registrarAuditoria(
			actorCorreo,
			actorRol,
			"CAMBIAR_ESTADO_USUARIO",
			"USUARIO",
			String.valueOf(actualizado.getId()),
			"Usuario " + actualizado.getCorreo() + " marcado como " + (actualizado.isActivo() ? "ACTIVO" : "INACTIVO")
		);

		flash.addFlashAttribute("exito", "Estado del usuario actualizado.");
		return "redirect:/admin/usuarios";
	}
}
