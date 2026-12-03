package com.jewlerypoint.app.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jewlerypoint.app.model.CertificadoTasacion;
import com.jewlerypoint.app.model.Joya;
import com.jewlerypoint.app.model.OrdenTaller;
import com.jewlerypoint.app.model.UbicacionCustodia;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.CertificadoTasacionRepository;
import com.jewlerypoint.app.repository.JewleryDao;
import com.jewlerypoint.app.repository.JoyaRepository;
import com.jewlerypoint.app.repository.OrdenTallerRepository;
import com.jewlerypoint.app.repository.UbicacionCustodiaRepository;

import jakarta.servlet.http.HttpSession;

/**
 * Controlador MVC para la emisión de certificados de tasación 1:1 y alertas de merma (CR-001).
 */
@Controller
@RequestMapping("/tasacion")
public class TasacionController {

	private static final BigDecimal UMBRAL_MERMA = new BigDecimal("5.00");

	private final CertificadoTasacionRepository certificadoTasacionRepository;
	private final JoyaRepository joyaRepository;
	private final OrdenTallerRepository ordenTallerRepository;
	private final UbicacionCustodiaRepository ubicacionCustodiaRepository;
	private final JewleryDao jewleryDao;

	public TasacionController(
		CertificadoTasacionRepository certificadoTasacionRepository,
		JoyaRepository joyaRepository,
		OrdenTallerRepository ordenTallerRepository,
		UbicacionCustodiaRepository ubicacionCustodiaRepository,
		JewleryDao jewleryDao
	) {
		this.certificadoTasacionRepository = certificadoTasacionRepository;
		this.joyaRepository = joyaRepository;
		this.ordenTallerRepository = ordenTallerRepository;
		this.ubicacionCustodiaRepository = ubicacionCustodiaRepository;
		this.jewleryDao = jewleryDao;
	}

	@GetMapping
	public String listarTasaciones(Model model) {
		List<Joya> joyasPendientes = joyaRepository.findByEstadoOrderByIdDesc(Joya.ESTADO_LISTA_TASACION)
			.stream()
			.filter(j -> !certificadoTasacionRepository.existsByJoyaId(j.getId()))
			.toList();

		model.addAttribute("joyasPendientes", joyasPendientes);
		model.addAttribute("certificados", certificadoTasacionRepository.findAllByOrderByFechaEmisionDesc());
		model.addAttribute("alertasMerma", jewleryDao.buscarOrdenesConMermaExcedida());
		return "tasacion/certificados";
	}

	@PostMapping("/emitir")
	public String emitirCertificado(
		@RequestParam Long joyaId,
		@RequestParam String numeroCertificado,
		@RequestParam String purezaVerificada,
		@RequestParam(required = false) String piedraPrincipal,
		@RequestParam BigDecimal pesoFinalGramos,
		@RequestParam(required = false) String observaciones,
		HttpSession session,
		RedirectAttributes flash
	) {
		String numeroLimpio = (numeroCertificado != null) ? numeroCertificado.trim().toUpperCase() : "";
		String purezaLimpia = (purezaVerificada != null) ? purezaVerificada.trim() : "";
		String piedraLimpia = (piedraPrincipal != null && !piedraPrincipal.isBlank()) ? piedraPrincipal.trim() : null;
		String obsLimpias = (observaciones != null && !observaciones.isBlank()) ? observaciones.trim() : null;

		if (numeroLimpio.isEmpty() || purezaLimpia.isEmpty()
			|| pesoFinalGramos == null || pesoFinalGramos.compareTo(new BigDecimal("0.01")) < 0) {
			flash.addFlashAttribute("error", "Complete el número de certificado, la pureza verificada y un peso final válido (>= 0.01 g).");
			return "redirect:/tasacion";
		}

		// REQ-JWL-012: Respetar estrictamente cardinalidad 1:1 e inmutabilidad
		if (certificadoTasacionRepository.existsByJoyaId(joyaId)) {
			flash.addFlashAttribute(
				"error",
				"Operación rechazada (REQ-JWL-012): esta joya ya posee un certificado de tasación inmutable emitido."
			);
			return "redirect:/tasacion";
		}

		if (certificadoTasacionRepository.existsByNumeroCertificado(numeroLimpio)) {
			flash.addFlashAttribute("error", "El número de certificado '" + numeroLimpio + "' ya está registrado.");
			return "redirect:/tasacion";
		}

		Optional<Joya> joyaOpt = joyaRepository.findById(joyaId);
		if (joyaOpt.isEmpty() || !Joya.ESTADO_LISTA_TASACION.equals(joyaOpt.get().getEstado())) {
			flash.addFlashAttribute("error", "La joya seleccionada no existe o no se encuentra en estado LISTA_TASACION.");
			return "redirect:/tasacion";
		}

		Usuario tasador = (Usuario) session.getAttribute("usuarioLogueado");
		if (tasador == null) {
			return "redirect:/login";
		}

		Joya joya = joyaOpt.get();
		CertificadoTasacion nuevoCertificado = new CertificadoTasacion(
			numeroLimpio,
			purezaLimpia,
			piedraLimpia,
			pesoFinalGramos,
			obsLimpias,
			LocalDate.now(),
			joya,
			tasador
		);
		CertificadoTasacion guardado = certificadoTasacionRepository.save(nuevoCertificado);

		// REQ-JWL-011: Retorno a bóveda, actualización de peso y cierre de orden asociada
		joya.setEstado(Joya.ESTADO_EN_BOVEDA);
		joya.setPesoGramos(pesoFinalGramos);
		Optional<UbicacionCustodia> bovedaOpt = ubicacionCustodiaRepository.findByCodigo("BOV-01");
		if (bovedaOpt.isPresent()) {
			joya.setUbicacion(bovedaOpt.get());
		}
		joyaRepository.save(joya);

		String notaOrden = "";
		Optional<OrdenTaller> ordenOpt = ordenTallerRepository
			.findFirstByJoyaIdAndEstadoOrderByIdDesc(joya.getId(), OrdenTaller.ESTADO_LISTA_TASACION);
		if (ordenOpt.isPresent()) {
			OrdenTaller orden = ordenOpt.get();
			orden.setEstado(OrdenTaller.ESTADO_FINALIZADA);
			ordenTallerRepository.save(orden);

			BigDecimal merma = orden.getPorcentajeMerma();
			if (merma != null && merma.compareTo(UMBRAL_MERMA) > 0) {
				notaOrden = " | Orden " + orden.getCodigoOrden() + " FINALIZADA (ALERTA MERMA CR-001: " + merma + "%)";
			} else {
				notaOrden = " | Orden " + orden.getCodigoOrden() + " FINALIZADA";
			}
		}

		jewleryDao.registrarAuditoria(
			tasador.getCorreo(),
			tasador.getRol().name(),
			"EMITIR_CERTIFICADO",
			"CERTIFICADO_TASACION",
			String.valueOf(guardado.getId()),
			"Certificado " + guardado.getNumeroCertificado() + " emitido para SKU " + joya.getCodigoSku()
				+ " -> EN_BOVEDA" + notaOrden
		);

		flash.addFlashAttribute(
			"exito",
			"Certificado '" + guardado.getNumeroCertificado() + "' emitido correctamente. Joya "
				+ joya.getCodigoSku() + " trasladada a EN_BOVEDA."
		);
		return "redirect:/tasacion";
	}
}
