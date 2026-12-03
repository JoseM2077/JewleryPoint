package com.jewlerypoint.app.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jewlerypoint.app.model.Cliente;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.ClienteRepository;
import com.jewlerypoint.app.repository.JewleryDao;

import jakarta.servlet.http.HttpSession;

/**
 * Controlador MVC para la consulta y registro de clientes.
 */
@Controller
@RequestMapping("/clientes")
public class ClienteController {

	private final ClienteRepository clienteRepository;
	private final JewleryDao jewleryDao;

	public ClienteController(ClienteRepository clienteRepository, JewleryDao jewleryDao) {
		this.clienteRepository = clienteRepository;
		this.jewleryDao = jewleryDao;
	}

	@GetMapping
	public String listarClientes(@RequestParam(required = false) String q, Model model) {
		List<Cliente> clientes = clienteRepository.findAll();
		String filtro = (q != null) ? q.trim() : "";

		if (!filtro.isEmpty()) {
			String termino = filtro.toLowerCase();
			clientes = clientes.stream()
				.filter(c -> (c.getNombreCompleto() != null && c.getNombreCompleto().toLowerCase().contains(termino))
					|| (c.getDocumento() != null && c.getDocumento().toLowerCase().contains(termino)))
				.toList();
		}

		model.addAttribute("clientes", clientes);
		model.addAttribute("q", filtro);
		return "clientes/lista";
	}

	@PostMapping("/guardar")
	public String guardarCliente(
		@RequestParam String documento,
		@RequestParam String nombreCompleto,
		@RequestParam String telefono,
		@RequestParam String correo,
		@RequestParam(required = false) String direccion,
		HttpSession session,
		RedirectAttributes flash
	) {
		String documentoLimpio = (documento != null) ? documento.trim() : "";
		String nombreLimpio = (nombreCompleto != null) ? nombreCompleto.trim() : "";
		String telefonoLimpio = (telefono != null) ? telefono.trim() : "";
		String correoLimpio = (correo != null) ? correo.trim().toLowerCase() : "";
		String direccionLimpia = (direccion != null && !direccion.isBlank()) ? direccion.trim() : null;

		if (documentoLimpio.isEmpty() || nombreLimpio.isEmpty() || telefonoLimpio.isEmpty() || correoLimpio.isEmpty()) {
			flash.addFlashAttribute("error", "Documento, nombre completo, teléfono y correo son obligatorios.");
			return "redirect:/clientes";
		}

		if (clienteRepository.existsByDocumento(documentoLimpio)) {
			flash.addFlashAttribute("error", "El documento '" + documentoLimpio + "' ya se encuentra registrado.");
			return "redirect:/clientes";
		}

		if (clienteRepository.existsByCorreo(correoLimpio)) {
			flash.addFlashAttribute("error", "El correo '" + correoLimpio + "' ya está asociado a otro cliente.");
			return "redirect:/clientes";
		}

		Cliente nuevo = new Cliente(documentoLimpio, nombreLimpio, telefonoLimpio, correoLimpio, direccionLimpia);
		Cliente guardado = clienteRepository.save(nuevo);

		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");
		String actorCorreo = (actor != null) ? actor.getCorreo() : "sistema@jewlerypoint.com";
		String actorRol = (actor != null && actor.getRol() != null) ? actor.getRol().name() : "SIN_ROL";

		jewleryDao.registrarAuditoria(
			actorCorreo,
			actorRol,
			"CREAR_CLIENTE",
			"CLIENTE",
			String.valueOf(guardado.getId()),
			"Registro de cliente documento " + guardado.getDocumento()
		);

		flash.addFlashAttribute("exito", "Cliente registrado correctamente.");
		return "redirect:/clientes";
	}
}
