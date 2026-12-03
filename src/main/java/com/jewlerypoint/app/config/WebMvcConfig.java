package com.jewlerypoint.app.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuración Spring MVC para el registro del interceptor de sesión y roles.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

	private final RolInterceptor rolInterceptor;

	public WebMvcConfig(RolInterceptor rolInterceptor) {
		this.rolInterceptor = rolInterceptor;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(rolInterceptor)
			.addPathPatterns("/**")
			.excludePathPatterns(
				"/",
				"/inicio",
				"/login",
				"/logout",
				"/css/**",
				"/js/**",
				"/images/**",
				"/error",
				"/favicon.ico",
				"/.well-known/**"
			);
	}
}
