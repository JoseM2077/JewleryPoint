package com.jewlerypoint.app.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.jewlerypoint.app.repository.JewleryDao;

/**
 * Controlador MVC de consulta en modo estrictamente solo lectura sobre auditoria_eventos (REQ-JWL-015).
 */
@Controller
@RequestMapping("/auditoria")
public class AuditoriaController {

	private final JewleryDao jewleryDao;

	public AuditoriaController(JewleryDao jewleryDao) {
		this.jewleryDao = jewleryDao;
	}

	@GetMapping
	public String consultarBitacora(
		@RequestParam(required = false) String correo,
		@RequestParam(required = false) String entidad,
		@RequestParam(required = false) String accion,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
		Model model
	) {
		model.addAttribute("eventos", jewleryDao.buscarAuditoriaFiltrada(correo, entidad, accion, fechaDesde, fechaHasta));
		model.addAttribute("correo", (correo != null) ? correo.trim() : "");
		model.addAttribute("entidad", (entidad != null) ? entidad.trim() : "");
		model.addAttribute("accion", (accion != null) ? accion.trim() : "");
		model.addAttribute("fechaDesde", fechaDesde);
		model.addAttribute("fechaHasta", fechaHasta);
		return "auditoria/bitacora";
	}
}
