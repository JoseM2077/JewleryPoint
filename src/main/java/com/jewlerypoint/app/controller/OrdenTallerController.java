package com.jewlerypoint.app.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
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

import com.jewlerypoint.app.model.Cliente;
import com.jewlerypoint.app.model.Joya;
import com.jewlerypoint.app.model.OrdenTaller;
import com.jewlerypoint.app.model.RolUsuario;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.ClienteRepository;
import com.jewlerypoint.app.repository.JewleryDao;
import com.jewlerypoint.app.repository.JoyaRepository;
import com.jewlerypoint.app.repository.OrdenTallerRepository;
import com.jewlerypoint.app.repository.UsuarioRepository;

import jakarta.servlet.http.HttpSession;

/**
 * Controlador MVC para la creación y seguimiento de órdenes de taller de orfebrería.
 */
@Controller
@RequestMapping("/taller")
public class OrdenTallerController {

	private static final Set<String> TIPOS_ORDEN_VALIDOS = Set.of(
		OrdenTaller.TIPO_FABRICACION,
		OrdenTaller.TIPO_REPARACION,
		OrdenTaller.TIPO_ENGARCE
	);

	private static final Set<String> ESTADOS_AVANCE_VALIDOS = Set.of(
		OrdenTaller.ESTADO_EN_PROCESO,
		OrdenTaller.ESTADO_LISTA_TASACION
	);

	private final OrdenTallerRepository ordenTallerRepository;
	private final ClienteRepository clienteRepository;
	private final JoyaRepository joyaRepository;
	private final UsuarioRepository usuarioRepository;
	private final JewleryDao jewleryDao;

	public OrdenTallerController(
		OrdenTallerRepository ordenTallerRepository,
		ClienteRepository clienteRepository,
		JoyaRepository joyaRepository,
		UsuarioRepository usuarioRepository,
		JewleryDao jewleryDao
	) {
		this.ordenTallerRepository = ordenTallerRepository;
		this.clienteRepository = clienteRepository;
		this.joyaRepository = joyaRepository;
		this.usuarioRepository = usuarioRepository;
		this.jewleryDao = jewleryDao;
	}

	@GetMapping
	public String listarOrdenes(HttpSession session, Model model) {
		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");
		List<OrdenTaller> ordenes;
		if (actor != null && actor.getRol() == RolUsuario.MAESTRO_ORFEBRE) {
			ordenes = ordenTallerRepository.findByOrfebreIdOrderByFechaEntregaEstimadaAsc(actor.getId());
		} else {
			ordenes = ordenTallerRepository.findAllByOrderByIdDesc();
		}

		model.addAttribute("ordenes", ordenes);
		model.addAttribute("clientes", clienteRepository.findAll());
		model.addAttribute("joyas", joyaRepository.findAllConRelaciones());
		model.addAttribute("orfebres", usuarioRepository.findByRolAndActivoTrue(RolUsuario.MAESTRO_ORFEBRE));
		model.addAttribute("tiposOrden", List.of(
			OrdenTaller.TIPO_FABRICACION,
			OrdenTaller.TIPO_REPARACION,
			OrdenTaller.TIPO_ENGARCE
		));
		model.addAttribute("estadosAvance", List.of(
			OrdenTaller.ESTADO_EN_PROCESO,
			OrdenTaller.ESTADO_LISTA_TASACION
		));
		return "taller/ordenes";
	}

	@PostMapping("/guardar")
	public String guardarOrden(
		@RequestParam Long clienteId,
		@RequestParam Long joyaId,
		@RequestParam Long orfebreId,
		@RequestParam String tipo,
		@RequestParam String descripcionTrabajo,
		@RequestParam(required = false) BigDecimal pesoMetalAsignado,
		@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEntregaEstimada,
		HttpSession session,
		RedirectAttributes flash
	) {
		String tipoLimpio = (tipo != null) ? tipo.trim() : "";
		String descripcionLimpia = (descripcionTrabajo != null) ? descripcionTrabajo.trim() : "";

		if (!TIPOS_ORDEN_VALIDOS.contains(tipoLimpio) || descripcionLimpia.isEmpty() || fechaEntregaEstimada == null) {
			flash.addFlashAttribute("error", "Verifique el tipo de orden, la descripción del trabajo y la fecha de entrega estimada.");
			return "redirect:/taller";
		}

		if (pesoMetalAsignado != null && pesoMetalAsignado.compareTo(BigDecimal.ZERO) < 0) {
			flash.addFlashAttribute("error", "El peso de metal asignado no puede ser negativo.");
			return "redirect:/taller";
		}

		Optional<Cliente> clienteOpt = clienteRepository.findById(clienteId);
		Optional<Joya> joyaOpt = joyaRepository.findById(joyaId);
		Optional<Usuario> orfebreOpt = usuarioRepository.findById(orfebreId);

		if (clienteOpt.isEmpty() || joyaOpt.isEmpty() || orfebreOpt.isEmpty()
			|| orfebreOpt.get().getRol() != RolUsuario.MAESTRO_ORFEBRE
			|| !orfebreOpt.get().isActivo()) {
			flash.addFlashAttribute("error", "Cliente, joya o Maestro Orfebre seleccionado no es válido.");
			return "redirect:/taller";
		}

		String codigoOrden = generarCodigoOrdenUnico();
		Joya joya = joyaOpt.get();

		OrdenTaller nuevaOrden = new OrdenTaller(
			codigoOrden,
			tipoLimpio,
			descripcionLimpia,
			pesoMetalAsignado,
			null,
			fechaEntregaEstimada,
			OrdenTaller.ESTADO_PENDIENTE,
			clienteOpt.get(),
			orfebreOpt.get(),
			joya
		);
		OrdenTaller guardada = ordenTallerRepository.save(nuevaOrden);

		joya.setEstado(Joya.ESTADO_EN_TALLER);
		joyaRepository.save(joya);

		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");
		String actorCorreo = (actor != null) ? actor.getCorreo() : "sistema@jewlerypoint.com";
		String actorRol = (actor != null && actor.getRol() != null) ? actor.getRol().name() : "SIN_ROL";

		jewleryDao.registrarAuditoria(
			actorCorreo,
			actorRol,
			"CREAR_ORDEN_TALLER",
			"ORDEN_TALLER",
			String.valueOf(guardada.getId()),
			"Orden " + guardada.getCodigoOrden() + " creada en PENDIENTE para SKU " + joya.getCodigoSku()
				+ " asignada a " + orfebreOpt.get().getCorreo()
		);

		flash.addFlashAttribute("exito", "Orden de taller '" + guardada.getCodigoOrden() + "' creada en estado PENDIENTE.");
		return "redirect:/taller";
	}

	@PostMapping("/actualizar/{id}")
	public String actualizarOrden(
		@PathVariable Long id,
		@RequestParam String nuevoEstado,
		@RequestParam(required = false) BigDecimal pesoFinalGramos,
		HttpSession session,
		RedirectAttributes flash
	) {
		Optional<OrdenTaller> ordenOpt = ordenTallerRepository.findById(id);
		if (ordenOpt.isEmpty()) {
			flash.addFlashAttribute("error", "La orden de taller solicitada no existe.");
			return "redirect:/taller";
		}

		OrdenTaller orden = ordenOpt.get();
		Usuario actor = (Usuario) session.getAttribute("usuarioLogueado");

		if (actor != null && actor.getRol() == RolUsuario.MAESTRO_ORFEBRE
			&& orden.getOrfebre() != null
			&& !orden.getOrfebre().getId().equals(actor.getId())) {
			flash.addFlashAttribute("error", "Solo puedes actualizar órdenes asignadas a tu usuario.");
			return "redirect:/taller";
		}

		// REQ-JWL-008: Solo se permite avanzar si la orden está en PENDIENTE o EN_PROCESO
		if (!OrdenTaller.ESTADO_PENDIENTE.equals(orden.getEstado())
			&& !OrdenTaller.ESTADO_EN_PROCESO.equals(orden.getEstado())) {
			flash.addFlashAttribute("error", "La orden '" + orden.getCodigoOrden() + "' ya concluyó la etapa de taller.");
			return "redirect:/taller";
		}

		String estadoDestino = (nuevoEstado != null) ? nuevoEstado.trim() : "";
		if (!ESTADOS_AVANCE_VALIDOS.contains(estadoDestino)) {
			flash.addFlashAttribute("error", "Estado de avance no permitido. Seleccione EN_PROCESO o LISTA_TASACION.");
			return "redirect:/taller";
		}

		if (pesoFinalGramos != null && pesoFinalGramos.compareTo(BigDecimal.ZERO) < 0) {
			flash.addFlashAttribute("error", "El peso final en gramos no puede ser negativo.");
			return "redirect:/taller";
		}

		String estadoAnterior = orden.getEstado();
		orden.setEstado(estadoDestino);
		if (pesoFinalGramos != null) {
			orden.setPesoFinalGramos(pesoFinalGramos);
		}
		ordenTallerRepository.save(orden);

		if (OrdenTaller.ESTADO_LISTA_TASACION.equals(estadoDestino) && orden.getJoya() != null) {
			Joya joya = orden.getJoya();
			joya.setEstado(Joya.ESTADO_LISTA_TASACION);
			joyaRepository.save(joya);
		}

		String actorCorreo = (actor != null) ? actor.getCorreo() : "sistema@jewlerypoint.com";
		String actorRol = (actor != null && actor.getRol() != null) ? actor.getRol().name() : "SIN_ROL";
		String detallePeso = (pesoFinalGramos != null) ? " | Peso final: " + pesoFinalGramos + " g" : "";

		jewleryDao.registrarAuditoria(
			actorCorreo,
			actorRol,
			"ACTUALIZAR_ORDEN_TALLER",
			"ORDEN_TALLER",
			String.valueOf(orden.getId()),
			"Orden " + orden.getCodigoOrden() + ": " + estadoAnterior + " -> " + estadoDestino + detallePeso
		);

		flash.addFlashAttribute("exito", "Orden '" + orden.getCodigoOrden() + "' actualizada a " + estadoDestino + ".");
		return "redirect:/taller";
	}

	private String generarCodigoOrdenUnico() {
		long sufijo = System.currentTimeMillis() % 100000;
		String codigo = String.format("ORD-%05d", sufijo);
		int intento = 1;
		while (ordenTallerRepository.existsByCodigoOrden(codigo)) {
			codigo = String.format("ORD-%05d-%d", sufijo, intento++);
		}
		return codigo;
	}
}
