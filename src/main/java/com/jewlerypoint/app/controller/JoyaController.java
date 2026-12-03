package com.jewlerypoint.app.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jewlerypoint.app.model.CategoriaJoya;
import com.jewlerypoint.app.model.Joya;
import com.jewlerypoint.app.model.UbicacionCustodia;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.CategoriaJoyaRepository;
import com.jewlerypoint.app.repository.JewleryDao;
import com.jewlerypoint.app.repository.JoyaRepository;
import com.jewlerypoint.app.repository.UbicacionCustodiaRepository;

import jakarta.servlet.http.HttpSession;

/**
 * Controlador MVC para consulta filtrada del catálogo y registro de joyas con SKU único.
 */
@Controller
@RequestMapping("/joyas")
public class JoyaController {

	private static final Set<String> ESTADOS_VALIDOS = Set.of(
		Joya.ESTADO_EN_TALLER,
		Joya.ESTADO_LISTA_TASACION,
		Joya.ESTADO_EN_BOVEDA,
		Joya.ESTADO_EN_VITRINA,
		Joya.ESTADO_ENTREGADA
	);

	private final JoyaRepository joyaRepository;
	private final CategoriaJoyaRepository categoriaJoyaRepository;
	private final UbicacionCustodiaRepository ubicacionCustodiaRepository;
	private final JewleryDao jewleryDao;

	public JoyaController(
		JoyaRepository joyaRepository,
		CategoriaJoyaRepository categoriaJoyaRepository,
		UbicacionCustodiaRepository ubicacionCustodiaRepository,
		JewleryDao jewleryDao
	) {
		this.joyaRepository = joyaRepository;
		this.categoriaJoyaRepository = categoriaJoyaRepository;
		this.ubicacionCustodiaRepository = ubicacionCustodiaRepository;
		this.jewleryDao = jewleryDao;
	}

	@GetMapping
	public String listarJoyas(
		@RequestParam(required = false) Long categoriaId,
		@RequestParam(required = false) String metal,
		@RequestParam(required = false) String estado,
		@RequestParam(required = false) Long ubicacionId,
		Model model
	) {
		List<Joya> joyas = jewleryDao.buscarJoyasFiltradas(categoriaId, metal, estado, ubicacionId);

		model.addAttribute("joyas", joyas);
		model.addAttribute("categorias", categoriaJoyaRepository.findAll());
		model.addAttribute("ubicaciones", ubicacionCustodiaRepository.findAll());
		model.addAttribute("estados", List.of(
			Joya.ESTADO_EN_BOVEDA,
			Joya.ESTADO_EN_VITRINA,
			Joya.ESTADO_EN_TALLER,
			Joya.ESTADO_LISTA_TASACION,
			Joya.ESTADO_ENTREGADA
		));
		model.addAttribute("categoriaId", categoriaId);
		model.addAttribute("metal", (metal != null) ? metal.trim() : "");
		model.addAttribute("estado", (estado != null) ? estado.trim() : "");
		model.addAttribute("ubicacionId", ubicacionId);
		return "joyas/lista";
	}

	@PostMapping("/guardar")
	public String guardarJoya(
		@RequestParam String codigoSku,
		@RequestParam String nombre,
		@RequestParam String metal,
		@RequestParam String quilataje,
		@RequestParam BigDecimal pesoGramos,
		@RequestParam BigDecimal precioVenta,
		@RequestParam(required = false) String estado,
		@RequestParam Long categoriaId,
		@RequestParam Long ubicacionId,
		@RequestParam(required = false) String imagenUrl,
		HttpSession session,
		RedirectAttributes flash
	) {
		String skuLimpio = (codigoSku != null) ? codigoSku.trim() : "";
		String nombreLimpio = (nombre != null) ? nombre.trim() : "";
		String metalLimpio = (metal != null) ? metal.trim() : "";
		String quilatajeLimpio = (quilataje != null) ? quilataje.trim() : "";

		if (skuLimpio.isEmpty() || nombreLimpio.isEmpty() || metalLimpio.isEmpty() || quilatajeLimpio.isEmpty()
			|| pesoGramos == null || pesoGramos.compareTo(new BigDecimal("0.01")) < 0
			|| precioVenta == null || precioVenta.compareTo(BigDecimal.ZERO) < 0) {
			flash.addFlashAttribute("error", "Verifique los datos obligatorios, el peso mínimo (0.01 g) y el precio.");
			return "redirect:/joyas";
		}

		if (joyaRepository.existsByCodigoSku(skuLimpio)) {
			flash.addFlashAttribute("error", "El código SKU '" + skuLimpio + "' está duplicado y ya existe en el inventario.");
			return "redirect:/joyas";
		}

		Optional<CategoriaJoya> categoriaOpt = categoriaJoyaRepository.findById(categoriaId);
		Optional<UbicacionCustodia> ubicacionOpt = ubicacionCustodiaRepository.findById(ubicacionId);
		if (categoriaOpt.isEmpty() || ubicacionOpt.isEmpty()) {
			flash.addFlashAttribute("error", "La categoría o ubicación de custodia seleccionada no es válida.");
			return "redirect:/joyas";
		}

		String estadoFinal = (estado != null && !estado.isBlank()) ? estado.trim() : Joya.ESTADO_EN_BOVEDA;
		if (!ESTADOS_VALIDOS.contains(estadoFinal)) {
			flash.addFlashAttribute("error", "El estado seleccionado para la joya no es válido.");
			return "redirect:/joyas";
		}

		String imagenFinal = (imagenUrl != null && !imagenUrl.isBlank())
			? imagenUrl.trim()
			: "/images/joya-placeholder.svg";
		if (imagenFinal.length() > 500) {
			imagenFinal = imagenFinal.substring(0, 500);
		}

		Joya nueva = new Joya(
			skuLimpio,
			nombreLimpio,
			metalLimpio,
			quilatajeLimpio,
			pesoGramos,
			precioVenta,
			estadoFinal,
			categoriaOpt.get(),
			ubicacionOpt.get(),
			imagenFinal
		);
		Joya guardada = joyaRepository.save(nueva);

		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");
		String actorCorreo = (actor != null) ? actor.getCorreo() : "sistema@jewlerypoint.com";
		String actorRol = (actor != null && actor.getRol() != null) ? actor.getRol().name() : "SIN_ROL";

		jewleryDao.registrarAuditoria(
			actorCorreo,
			actorRol,
			"CREAR_JOYA",
			"JOYA",
			String.valueOf(guardada.getId()),
			"Registro de joya SKU " + guardada.getCodigoSku() + " en estado " + guardada.getEstado()
		);

		flash.addFlashAttribute("exito", "Joya registrada correctamente con código SKU " + guardada.getCodigoSku() + ".");
		return "redirect:/joyas";
	}
}
