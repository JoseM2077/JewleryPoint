package com.jewlerypoint.app.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jewlerypoint.app.integration.GoogleCalendarClient;
import com.jewlerypoint.app.model.CitaCalendario;
import com.jewlerypoint.app.model.Cliente;
import com.jewlerypoint.app.model.OrdenTaller;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.CitaCalendarioRepository;
import com.jewlerypoint.app.repository.ClienteRepository;
import com.jewlerypoint.app.repository.JewleryDao;
import com.jewlerypoint.app.repository.OrdenTallerRepository;

import jakarta.servlet.http.HttpSession;

/**
 * Controlador MVC para el agendamiento y cancelación de citas sincronizadas con Google Calendar API.
 */
@Controller
@RequestMapping("/citas")
public class CitaController {

	private static final Set<String> TIPOS_CITA_VALIDOS = Set.of(
		CitaCalendario.TIPO_VALORACION,
		CitaCalendario.TIPO_DISENO_MEDIDA,
		CitaCalendario.TIPO_ENTREGA
	);

	private final CitaCalendarioRepository citaCalendarioRepository;
	private final ClienteRepository clienteRepository;
	private final OrdenTallerRepository ordenTallerRepository;
	private final GoogleCalendarClient googleCalendarClient;
	private final JewleryDao jewleryDao;

	public CitaController(
		CitaCalendarioRepository citaCalendarioRepository,
		ClienteRepository clienteRepository,
		OrdenTallerRepository ordenTallerRepository,
		GoogleCalendarClient googleCalendarClient,
		JewleryDao jewleryDao
	) {
		this.citaCalendarioRepository = citaCalendarioRepository;
		this.clienteRepository = clienteRepository;
		this.ordenTallerRepository = ordenTallerRepository;
		this.googleCalendarClient = googleCalendarClient;
		this.jewleryDao = jewleryDao;
	}

	@GetMapping
	public String listarCitas(Model model) {
		List<OrdenTaller> ordenesActivas = ordenTallerRepository.findAllByOrderByIdDesc()
			.stream()
			.filter(o -> !OrdenTaller.ESTADO_FINALIZADA.equals(o.getEstado()))
			.toList();

		model.addAttribute("citas", citaCalendarioRepository.findAllByOrderByFechaInicioDesc());
		model.addAttribute("clientes", clienteRepository.findAll());
		model.addAttribute("ordenes", ordenesActivas);
		model.addAttribute("tiposCita", List.of(
			CitaCalendario.TIPO_VALORACION,
			CitaCalendario.TIPO_DISENO_MEDIDA,
			CitaCalendario.TIPO_ENTREGA
		));
		model.addAttribute("calendarEmbedUrl", googleCalendarClient.getCalendarEmbedUrl());
		model.addAttribute("calendarId", googleCalendarClient.getCalendarId());
		model.addAttribute("googleCalendarActivo", googleCalendarClient.isCredencialesDisponibles());
		return "citas/agenda";
	}

	@PostMapping("/guardar")
	public String guardarCita(
		@RequestParam Long clienteId,
		@RequestParam(required = false) Long ordenId,
		@RequestParam String titulo,
		@RequestParam String tipoCita,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaInicio,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaFin,
		HttpSession session,
		RedirectAttributes flash
	) {
		String tituloLimpio = (titulo != null) ? titulo.trim() : "";
		String tipoLimpio = (tipoCita != null) ? tipoCita.trim() : "";

		if (tituloLimpio.isEmpty() || !TIPOS_CITA_VALIDOS.contains(tipoLimpio)
			|| fechaInicio == null || fechaFin == null) {
			flash.addFlashAttribute("error", "Complete título, tipo de cita, fecha de inicio y fecha de fin.");
			return "redirect:/citas";
		}

		if (!fechaFin.isAfter(fechaInicio)) {
			flash.addFlashAttribute("error", "La fecha y hora de finalización debe ser posterior al inicio.");
			return "redirect:/citas";
		}

		Usuario asesor = (Usuario) session.getAttribute("usuarioLogueado");
		Optional<Cliente> clienteOpt = clienteRepository.findById(clienteId);
		if (asesor == null || clienteOpt.isEmpty()) {
			flash.addFlashAttribute("error", "No se pudo identificar el asesor o el cliente seleccionado.");
			return "redirect:/citas";
		}

		OrdenTaller ordenAsociada = null;
		if (ordenId != null) {
			Optional<OrdenTaller> ordenOpt = ordenTallerRepository.findById(ordenId);
			if (ordenOpt.isEmpty()) {
				flash.addFlashAttribute("error", "La orden de taller asociada no existe.");
				return "redirect:/citas";
			}
			ordenAsociada = ordenOpt.get();
		}

		Cliente cliente = clienteOpt.get();

		// REQ-JWL-010: Rechazar reserva ante solapamiento ANTES de invocar Google Calendar
		if (citaCalendarioRepository.existeSolapamiento(asesor.getId(), cliente.getId(), fechaInicio, fechaFin)) {
			flash.addFlashAttribute(
				"error",
				"Conflicto de horario (REQ-JWL-010): ya existe una cita AGENDADA que se solapa para este asesor o cliente."
			);
			return "redirect:/citas";
		}

		String descripcion = "Tipo: " + tipoLimpio + " | Cliente: " + cliente.getNombreCompleto()
			+ " (" + cliente.getDocumento() + ") | Asesor: " + asesor.getNombreCompleto()
			+ (ordenAsociada != null ? " | Orden: " + ordenAsociada.getCodigoOrden() : "");

		// REQ-JWL-009: Sincronización mediante SDK oficial de Google Calendar API
		GoogleCalendarClient.ResultadoSync resultadoSync = googleCalendarClient
			.crearEventoCitaDetallado(tituloLimpio, descripcion, fechaInicio, fechaFin);
		String googleEventId = resultadoSync.getEventId();

		CitaCalendario nuevaCita = new CitaCalendario(
			googleEventId,
			tituloLimpio,
			tipoLimpio,
			fechaInicio,
			fechaFin,
			CitaCalendario.ESTADO_AGENDADA,
			cliente,
			asesor,
			ordenAsociada
		);
		CitaCalendario guardada = citaCalendarioRepository.save(nuevaCita);

		jewleryDao.registrarAuditoria(
			asesor.getCorreo(),
			asesor.getRol().name(),
			"CREAR_CITA",
			"CITA_CALENDARIO",
			String.valueOf(guardada.getId()),
			"Cita '" + guardada.getTitulo() + "' (" + guardada.getTipoCita() + ") agendada para cliente "
				+ cliente.getDocumento() + " | EventId: " + guardada.getGoogleEventId()
		);

		if (resultadoSync.isSincronizado()) {
			flash.addFlashAttribute(
				"exito",
				"Cita agendada y sincronizada en Google Calendar con ID '" + guardada.getGoogleEventId() + "'."
			);
		} else {
			flash.addFlashAttribute(
				"exito",
				"Cita guardada en MySQL con respaldo local ('" + guardada.getGoogleEventId() + "')."
			);
			String detalleGoogle = (resultadoSync.getDetalleError() != null)
				? resultadoSync.getDetalleError()
				: "No se pudo establecer comunicación con Google Calendar API.";
			flash.addFlashAttribute(
				"advertencia",
				"Advertencia Google Calendar API: " + detalleGoogle
			);
		}
		return "redirect:/citas";
	}

	@PostMapping("/cancelar/{id}")
	public String cancelarCita(
		@PathVariable Long id,
		HttpSession session,
		RedirectAttributes flash
	) {
		Optional<CitaCalendario> citaOpt = citaCalendarioRepository.findById(id);
		if (citaOpt.isEmpty()) {
			flash.addFlashAttribute("error", "La cita solicitada no existe.");
			return "redirect:/citas";
		}

		CitaCalendario cita = citaOpt.get();
		if (CitaCalendario.ESTADO_CANCELADA.equals(cita.getEstado())) {
			flash.addFlashAttribute("error", "La cita ya se encontraba cancelada.");
			return "redirect:/citas";
		}

		cita.setEstado(CitaCalendario.ESTADO_CANCELADA);
		citaCalendarioRepository.save(cita);

		boolean eraEventoReal = googleCalendarClient.esEventoRealGoogle(cita.getGoogleEventId());
		GoogleCalendarClient.ResultadoSync resultadoCancelacion = eraEventoReal
			? googleCalendarClient.cancelarEventoCitaDetallado(cita.getGoogleEventId())
			: null;

		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");
		String actorCorreo = (actor != null) ? actor.getCorreo() : "sistema@jewlerypoint.com";
		String actorRol = (actor != null && actor.getRol() != null) ? actor.getRol().name() : "SIN_ROL";

		jewleryDao.registrarAuditoria(
			actorCorreo,
			actorRol,
			"CANCELAR_CITA",
			"CITA_CALENDARIO",
			String.valueOf(cita.getId()),
			"Cita '" + cita.getTitulo() + "' cancelada | EventId: " + cita.getGoogleEventId()
		);

		if (eraEventoReal && resultadoCancelacion != null && resultadoCancelacion.isSincronizado()) {
			flash.addFlashAttribute(
				"exito",
				"Cita '" + cita.getTitulo() + "' cancelada y eliminada de Google Calendar."
			);
		} else {
			flash.addFlashAttribute("exito", "Cita '" + cita.getTitulo() + "' cancelada correctamente en MySQL.");
			if (eraEventoReal && resultadoCancelacion != null && resultadoCancelacion.getDetalleError() != null) {
				flash.addFlashAttribute(
					"advertencia",
					"No se pudo eliminar el evento remoto en Google Calendar: " + resultadoCancelacion.getDetalleError()
				);
			}
		}
		return "redirect:/citas";
	}
}
