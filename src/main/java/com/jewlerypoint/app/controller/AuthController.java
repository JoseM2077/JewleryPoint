package com.jewlerypoint.app.controller;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jewlerypoint.app.model.Joya;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.ClienteRepository;
import com.jewlerypoint.app.repository.JewleryDao;
import com.jewlerypoint.app.repository.JoyaRepository;
import com.jewlerypoint.app.repository.UsuarioRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Controlador MVC para autenticación por sesión HTTP, tablero principal y control de acceso.
 */
@Controller
public class AuthController {

	private final UsuarioRepository usuarioRepository;
	private final JoyaRepository joyaRepository;
	private final ClienteRepository clienteRepository;
	private final JewleryDao jewleryDao;
	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public AuthController(
		UsuarioRepository usuarioRepository,
		JoyaRepository joyaRepository,
		ClienteRepository clienteRepository,
		JewleryDao jewleryDao
	) {
		this.usuarioRepository = usuarioRepository;
		this.joyaRepository = joyaRepository;
		this.clienteRepository = clienteRepository;
		this.jewleryDao = jewleryDao;
	}

	@GetMapping({ "/", "/inicio" })
	public String landing(Model model) {
		List<Joya> enVitrina = joyaRepository.findByEstadoConRelaciones(Joya.ESTADO_EN_VITRINA);
		List<Joya> joyasDestacadas;
		if (enVitrina.size() >= 3) {
			joyasDestacadas = enVitrina.stream().limit(6).toList();
		} else {
			List<Joya> combinadas = new ArrayList<>(enVitrina);
			Set<Long> idsIncluidos = new LinkedHashSet<>();
			for (Joya joya : enVitrina) {
				idsIncluidos.add(joya.getId());
			}
			for (Joya joya : joyaRepository.findAllConRelaciones()) {
				if (combinadas.size() >= 6) {
					break;
				}
				if (idsIncluidos.add(joya.getId())) {
					combinadas.add(joya);
				}
			}
			joyasDestacadas = combinadas;
		}

		model.addAttribute("joyasDestacadas", joyasDestacadas);
		model.addAttribute("totalJoyas", joyaRepository.count());
		model.addAttribute("totalEnVitrina", enVitrina.size());
		return "landing";
	}

	@GetMapping("/login")
	public String mostrarLogin() {
		return "login";
	}

	@PostMapping("/login")
	public String procesarLogin(
		@RequestParam String correo,
		@RequestParam String password,
		HttpSession session,
		RedirectAttributes flash
	) {
		String correoLimpio = (correo != null) ? correo.trim().toLowerCase() : "";
		Optional<Usuario> usuarioOpt = correoLimpio.isEmpty()
			? Optional.empty()
			: usuarioRepository.findByCorreo(correoLimpio);

		if (usuarioOpt.isEmpty()
			|| !usuarioOpt.get().isActivo()
			|| password == null
			|| !passwordEncoder.matches(password, usuarioOpt.get().getPasswordHash())) {
			flash.addFlashAttribute("error", "Credenciales inválidas o usuario inactivo.");
			return "redirect:/login";
		}

		Usuario usuario = usuarioOpt.get();
		session.setAttribute("usuarioLogueado", usuario);

		jewleryDao.registrarAuditoria(
			usuario.getCorreo(),
			usuario.getRol().name(),
			"LOGIN_EXITOSO",
			"USUARIO",
			String.valueOf(usuario.getId()),
			"Inicio de sesión exitoso"
		);

		return "redirect:/dashboard";
	}

	@GetMapping("/dashboard")
	public String mostrarDashboard(HttpSession session, Model model) {
		model.addAttribute("usuarioLogueado", session.getAttribute("usuarioLogueado"));
		model.addAttribute("totalJoyas", joyaRepository.count());
		model.addAttribute("totalClientes", clienteRepository.count());
		model.addAttribute("totalUsuarios", usuarioRepository.count());
		return "dashboard";
	}

	@GetMapping("/logout")
	public String cerrarSesion(HttpServletRequest request, RedirectAttributes flash) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			Usuario usuario = (Usuario) session.getAttribute("usuarioLogueado");
			if (usuario != null) {
				jewleryDao.registrarAuditoria(
					usuario.getCorreo(),
					usuario.getRol().name(),
					"LOGOUT",
					"USUARIO",
					String.valueOf(usuario.getId()),
					"Cierre de sesión"
				);
			}
			session.invalidate();
		}
		flash.addFlashAttribute("exito", "Sesión cerrada correctamente.");
		return "redirect:/login";
	}

	@GetMapping("/acceso-denegado")
	public String mostrarAccesoDenegado(HttpServletResponse response) {
		response.setStatus(HttpServletResponse.SC_FORBIDDEN);
		return "acceso-denegado";
	}
}
