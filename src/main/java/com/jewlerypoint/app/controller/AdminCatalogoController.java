package com.jewlerypoint.app.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jewlerypoint.app.model.CategoriaJoya;
import com.jewlerypoint.app.model.Joya;
import com.jewlerypoint.app.model.RolUsuario;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.CategoriaJoyaRepository;
import com.jewlerypoint.app.repository.CertificadoTasacionRepository;
import com.jewlerypoint.app.repository.CitaCalendarioRepository;
import com.jewlerypoint.app.repository.JewleryDao;
import com.jewlerypoint.app.repository.JoyaRepository;
import com.jewlerypoint.app.repository.OrdenTallerRepository;

import jakarta.servlet.http.HttpSession;

/**
 * Controlador MVC administrativo para gestión de categorías de joyas y métricas consolidadas.
 */
@Controller
@RequestMapping("/admin/categorias")
public class AdminCatalogoController {

	private final CategoriaJoyaRepository categoriaJoyaRepository;
	private final JoyaRepository joyaRepository;
	private final OrdenTallerRepository ordenTallerRepository;
	private final CitaCalendarioRepository citaCalendarioRepository;
	private final CertificadoTasacionRepository certificadoTasacionRepository;
	private final JewleryDao jewleryDao;

	public AdminCatalogoController(
		CategoriaJoyaRepository categoriaJoyaRepository,
		JoyaRepository joyaRepository,
		OrdenTallerRepository ordenTallerRepository,
		CitaCalendarioRepository citaCalendarioRepository,
		CertificadoTasacionRepository certificadoTasacionRepository,
		JewleryDao jewleryDao
	) {
		this.categoriaJoyaRepository = categoriaJoyaRepository;
		this.joyaRepository = joyaRepository;
		this.ordenTallerRepository = ordenTallerRepository;
		this.citaCalendarioRepository = citaCalendarioRepository;
		this.certificadoTasacionRepository = certificadoTasacionRepository;
		this.jewleryDao = jewleryDao;
	}

	@GetMapping
	public String listarCategoriasYMetricas(Model model) {
		model.addAttribute("categorias", categoriaJoyaRepository.findAll());
		model.addAttribute("totalJoyas", joyaRepository.count());
		model.addAttribute("joyasVitrina", joyaRepository.countByEstado(Joya.ESTADO_EN_VITRINA));
		model.addAttribute("joyasBoveda", joyaRepository.countByEstado(Joya.ESTADO_EN_BOVEDA));
		model.addAttribute("joyasTaller", joyaRepository.countByEstado(Joya.ESTADO_EN_TALLER));
		model.addAttribute("totalOrdenes", ordenTallerRepository.count());
		model.addAttribute("totalCertificados", certificadoTasacionRepository.count());
		model.addAttribute("totalCitas", citaCalendarioRepository.count());
		model.addAttribute("alertasMermaCount", jewleryDao.buscarOrdenesConMermaExcedida().size());
		return "admin/categorias";
	}

	@PostMapping("/guardar")
	public String guardarCategoria(
		@RequestParam String nombre,
		@RequestParam(required = false) String descripcion,
		HttpSession session,
		RedirectAttributes flash
	) {
		String nombreLimpio = (nombre != null) ? nombre.trim() : "";
		String descripcionLimpia = (descripcion != null && !descripcion.isBlank()) ? descripcion.trim() : null;

		if (nombreLimpio.isEmpty()) {
			flash.addFlashAttribute("error", "El nombre de la categoría es obligatorio.");
			return "redirect:/admin/categorias";
		}

		if (categoriaJoyaRepository.existsByNombreIgnoreCase(nombreLimpio)) {
			flash.addFlashAttribute("error", "Ya existe una categoría registrada con el nombre '" + nombreLimpio + "'.");
			return "redirect:/admin/categorias";
		}

		CategoriaJoya guardada = categoriaJoyaRepository.save(new CategoriaJoya(nombreLimpio, descripcionLimpia));

		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");
		String actorCorreo = (actor != null) ? actor.getCorreo() : "admin@jewlerypoint.com";
		String actorRol = (actor != null && actor.getRol() != null)
			? actor.getRol().name()
			: RolUsuario.ADMINISTRADOR.name();

		jewleryDao.registrarAuditoria(
			actorCorreo,
			actorRol,
			"CREAR_CATEGORIA",
			"CATEGORIA_JOYA",
			String.valueOf(guardada.getId()),
			"Categoría creada: " + guardada.getNombre()
		);

		flash.addFlashAttribute("exito", "Categoría '" + guardada.getNombre() + "' registrada correctamente.");
		return "redirect:/admin/categorias";
	}
}
