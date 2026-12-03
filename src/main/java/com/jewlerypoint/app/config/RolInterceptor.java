package com.jewlerypoint.app.config;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.jewlerypoint.app.model.RolUsuario;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.JewleryDao;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Interceptor MVC que verifica sesión HTTP activa y autorización por rol según la ruta solicitada.
 */
@Component
public class RolInterceptor implements HandlerInterceptor {

	private final JewleryDao jewleryDao;

	public RolInterceptor(JewleryDao jewleryDao) {
		this.jewleryDao = jewleryDao;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
		throws Exception {
		HttpSession session = request.getSession(false);
		Usuario usuario = (session != null) ? (Usuario) session.getAttribute("usuarioLogueado") : null;

		if (usuario == null) {
			response.sendRedirect(request.getContextPath() + "/login");
			return false;
		}

		String uri = extraerUriRelativa(request);
		RolUsuario rol = usuario.getRol();

		if (!tienePermiso(rol, uri)) {
			String nombreRol = (rol != null) ? rol.name() : "SIN_ROL";
			jewleryDao.registrarAuditoria(
				usuario.getCorreo(),
				nombreRol,
				"ACCESO_DENEGADO_403",
				"RUTA_MVC",
				uri,
				"Intento de acceso no autorizado por rol"
			);
			response.sendRedirect(request.getContextPath() + "/acceso-denegado");
			return false;
		}

		return true;
	}

	private String extraerUriRelativa(HttpServletRequest request) {
		String contextPath = request.getContextPath();
		String uri = request.getRequestURI();
		if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
			uri = uri.substring(contextPath.length());
		}
		int indiceParametros = uri.indexOf(';');
		if (indiceParametros >= 0) {
			uri = uri.substring(0, indiceParametros);
		}
		if (uri.length() > 1 && uri.endsWith("/")) {
			uri = uri.substring(0, uri.length() - 1);
		}
		return uri;
	}

	private boolean tienePermiso(RolUsuario rol, String uri) {
		if (rol == null || uri == null) {
			return false;
		}
		if (uri.startsWith("/admin")) {
			return rol == RolUsuario.ADMINISTRADOR;
		}
		if (uri.startsWith("/clientes")) {
			return rol == RolUsuario.ASESOR_COMERCIAL || rol == RolUsuario.ADMINISTRADOR;
		}
		if (uri.startsWith("/joyas/guardar")) {
			return rol == RolUsuario.CUSTODIO_BOVEDA || rol == RolUsuario.ADMINISTRADOR;
		}
		if (uri.startsWith("/custodia/ubicaciones/guardar") || uri.startsWith("/custodia/trasladar")) {
			return rol == RolUsuario.CUSTODIO_BOVEDA || rol == RolUsuario.ADMINISTRADOR;
		}
		if (uri.startsWith("/custodia")) {
			return rol == RolUsuario.CUSTODIO_BOVEDA
				|| rol == RolUsuario.ADMINISTRADOR
				|| rol == RolUsuario.AUDITOR_TASADOR;
		}
		if (uri.startsWith("/taller/guardar")) {
			return rol == RolUsuario.ASESOR_COMERCIAL || rol == RolUsuario.ADMINISTRADOR;
		}
		if (uri.startsWith("/taller/actualizar")) {
			return rol == RolUsuario.MAESTRO_ORFEBRE || rol == RolUsuario.ADMINISTRADOR;
		}
		if (uri.startsWith("/taller")) {
			return rol == RolUsuario.MAESTRO_ORFEBRE
				|| rol == RolUsuario.ASESOR_COMERCIAL
				|| rol == RolUsuario.ADMINISTRADOR
				|| rol == RolUsuario.AUDITOR_TASADOR;
		}
		if (uri.startsWith("/citas/guardar") || uri.startsWith("/citas/cancelar")) {
			return rol == RolUsuario.ASESOR_COMERCIAL || rol == RolUsuario.ADMINISTRADOR;
		}
		if (uri.startsWith("/citas")) {
			return rol == RolUsuario.ASESOR_COMERCIAL
				|| rol == RolUsuario.ADMINISTRADOR
				|| rol == RolUsuario.AUDITOR_TASADOR;
		}
		if (uri.startsWith("/tasacion/emitir")) {
			return rol == RolUsuario.AUDITOR_TASADOR || rol == RolUsuario.ADMINISTRADOR;
		}
		if (uri.startsWith("/tasacion")) {
			return rol == RolUsuario.AUDITOR_TASADOR
				|| rol == RolUsuario.CUSTODIO_BOVEDA
				|| rol == RolUsuario.ADMINISTRADOR;
		}
		if (uri.startsWith("/auditoria")) {
			return rol == RolUsuario.AUDITOR_TASADOR || rol == RolUsuario.ADMINISTRADOR;
		}
		if (uri.equals("/") || uri.equals("/inicio") || uri.equals("/dashboard")
			|| uri.equals("/joyas") || uri.equals("/acceso-denegado")) {
			return true;
		}
		return rol == RolUsuario.ADMINISTRADOR;
	}
}
