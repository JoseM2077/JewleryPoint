package com.jewlerypoint.app.controller;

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

import com.jewlerypoint.app.model.AuditoriaEvento;
import com.jewlerypoint.app.model.Joya;
import com.jewlerypoint.app.model.UbicacionCustodia;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.AuditoriaEventoRepository;
import com.jewlerypoint.app.repository.CertificadoTasacionRepository;
import com.jewlerypoint.app.repository.JewleryDao;
import com.jewlerypoint.app.repository.JoyaRepository;
import com.jewlerypoint.app.repository.UbicacionCustodiaRepository;

import jakarta.servlet.http.HttpSession;

/**
 * Controlador MVC para gestión de ubicaciones de custodia y traslados auditados de joyas.
 */
@Controller
@RequestMapping("/custodia")
public class CustodiaController {

	private static final Set<String> ESTADOS_TRASLADO = Set.of(
		Joya.ESTADO_EN_BOVEDA,
		Joya.ESTADO_EN_VITRINA,
		Joya.ESTADO_EN_TALLER
	);

	private final UbicacionCustodiaRepository ubicacionCustodiaRepository;
	private final JoyaRepository joyaRepository;
	private final CertificadoTasacionRepository certificadoTasacionRepository;
	private final AuditoriaEventoRepository auditoriaEventoRepository;
	private final JewleryDao jewleryDao;

	public CustodiaController(
		UbicacionCustodiaRepository ubicacionCustodiaRepository,
		JoyaRepository joyaRepository,
		CertificadoTasacionRepository certificadoTasacionRepository,
		AuditoriaEventoRepository auditoriaEventoRepository,
		JewleryDao jewleryDao
	) {
		this.ubicacionCustodiaRepository = ubicacionCustodiaRepository;
		this.joyaRepository = joyaRepository;
		this.certificadoTasacionRepository = certificadoTasacionRepository;
		this.auditoriaEventoRepository = auditoriaEventoRepository;
		this.jewleryDao = jewleryDao;
	}

	@GetMapping
	public String listarCustodia(Model model) {
		List<AuditoriaEvento> movimientos = auditoriaEventoRepository.findAllByOrderByFechaHoraUtcDesc()
			.stream()
			.filter(e -> "TRASLADO_JOYA".equals(e.getAccion()) || "CREAR_UBICACION".equals(e.getAccion()))
			.limit(20)
			.toList();

		model.addAttribute("ubicaciones", ubicacionCustodiaRepository.findAll());
		model.addAttribute("joyas", joyaRepository.findAllConRelaciones());
		model.addAttribute("estadosTraslado", List.of(
			Joya.ESTADO_EN_BOVEDA,
			Joya.ESTADO_EN_VITRINA,
			Joya.ESTADO_EN_TALLER
		));
		model.addAttribute("movimientos", movimientos);
		return "custodia/panel";
	}

	@PostMapping("/ubicaciones/guardar")
	public String guardarUbicacion(
		@RequestParam String codigo,
		@RequestParam String nombre,
		@RequestParam String tipo,
		@RequestParam Integer capacidadMaxima,
		HttpSession session,
		RedirectAttributes flash
	) {
		String codigoLimpio = (codigo != null) ? codigo.trim().toUpperCase() : "";
		String nombreLimpio = (nombre != null) ? nombre.trim() : "";
		String tipoLimpio = (tipo != null) ? tipo.trim().toUpperCase() : "";

		if (codigoLimpio.isEmpty() || nombreLimpio.isEmpty() || tipoLimpio.isEmpty()
			|| capacidadMaxima == null || capacidadMaxima < 1) {
			flash.addFlashAttribute("error", "Todos los campos de la ubicación son obligatorios y la capacidad debe ser al menos 1.");
			return "redirect:/custodia";
		}

		if (ubicacionCustodiaRepository.existsByCodigo(codigoLimpio)) {
			flash.addFlashAttribute("error", "El código de ubicación '" + codigoLimpio + "' ya está registrado.");
			return "redirect:/custodia";
		}

		UbicacionCustodia guardada = ubicacionCustodiaRepository.save(
			new UbicacionCustodia(codigoLimpio, nombreLimpio, tipoLimpio, capacidadMaxima)
		);

		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");
		String actorCorreo = (actor != null) ? actor.getCorreo() : "sistema@jewlerypoint.com";
		String actorRol = (actor != null && actor.getRol() != null) ? actor.getRol().name() : "SIN_ROL";

		jewleryDao.registrarAuditoria(
			actorCorreo,
			actorRol,
			"CREAR_UBICACION",
			"UBICACION_CUSTODIA",
			String.valueOf(guardada.getId()),
			"Nueva ubicación " + guardada.getCodigo() + " (" + guardada.getNombre() + ", tipo " + guardada.getTipo() + ")"
		);

		flash.addFlashAttribute("exito", "Ubicación '" + guardada.getCodigo() + "' registrada correctamente.");
		return "redirect:/custodia";
	}

	@PostMapping("/trasladar")
	public String trasladarJoya(
		@RequestParam Long joyaId,
		@RequestParam Long ubicacionDestinoId,
		@RequestParam String nuevoEstado,
		@RequestParam(required = false) String observacion,
		HttpSession session,
		RedirectAttributes flash
	) {
		String estadoDestino = (nuevoEstado != null) ? nuevoEstado.trim() : "";
		if (!ESTADOS_TRASLADO.contains(estadoDestino)) {
			flash.addFlashAttribute("error", "El estado destino seleccionado no es válido para traslados.");
			return "redirect:/custodia";
		}

		Optional<Joya> joyaOpt = joyaRepository.findById(joyaId);
		Optional<UbicacionCustodia> destinoOpt = ubicacionCustodiaRepository.findById(ubicacionDestinoId);
		if (joyaOpt.isEmpty() || destinoOpt.isEmpty()) {
			flash.addFlashAttribute("error", "La joya o la ubicación de destino seleccionada no existe.");
			return "redirect:/custodia";
		}

		Joya joya = joyaOpt.get();
		UbicacionCustodia destino = destinoOpt.get();
		String estadoAnterior = joya.getEstado();
		String ubicacionAnterior = (joya.getUbicacion() != null) ? joya.getUbicacion().getCodigo() : "SIN_UBICACION";

		// REQ-JWL-006: Bloquear paso a vitrina si viene de taller/tasación o carece de certificado sin estar en bóveda
		if (Joya.ESTADO_EN_VITRINA.equals(estadoDestino)) {
			boolean tieneCertificado = certificadoTasacionRepository.existsByJoyaId(joya.getId());
			boolean provieneDeTallerOTasacion = Joya.ESTADO_EN_TALLER.equals(estadoAnterior)
				|| Joya.ESTADO_LISTA_TASACION.equals(estadoAnterior);
			boolean provieneDeBovedaOVitrina = Joya.ESTADO_EN_BOVEDA.equals(estadoAnterior)
				|| Joya.ESTADO_EN_VITRINA.equals(estadoAnterior);

			if ((provieneDeTallerOTasacion || !provieneDeBovedaOVitrina) && !tieneCertificado) {
				flash.addFlashAttribute(
					"error",
					"Traslado bloqueado (REQ-JWL-006): toda pieza salida de taller (" + estadoAnterior
						+ ") requiere un certificado de tasación aprobado antes de pasar a vitrina."
				);
				return "redirect:/custodia";
			}
		}

		joya.setUbicacion(destino);
		joya.setEstado(estadoDestino);
		joyaRepository.save(joya);

		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");
		String actorCorreo = (actor != null) ? actor.getCorreo() : "sistema@jewlerypoint.com";
		String actorRol = (actor != null && actor.getRol() != null) ? actor.getRol().name() : "SIN_ROL";

		String detalleObs = (observacion != null && !observacion.isBlank()) ? " | Obs: " + observacion.trim() : "";
		jewleryDao.registrarAuditoria(
			actorCorreo,
			actorRol,
			"TRASLADO_JOYA",
			"JOYA",
			String.valueOf(joya.getId()),
			"SKU " + joya.getCodigoSku() + ": " + ubicacionAnterior + " (" + estadoAnterior + ") -> "
				+ destino.getCodigo() + " (" + estadoDestino + ")" + detalleObs
		);

		flash.addFlashAttribute(
			"exito",
			"Traslado registrado: " + joya.getCodigoSku() + " movida a " + destino.getCodigo()
				+ " (" + estadoDestino + ")."
		);
		return "redirect:/custodia";
	}
}
