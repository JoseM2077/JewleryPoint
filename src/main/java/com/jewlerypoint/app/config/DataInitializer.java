package com.jewlerypoint.app.config;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.jewlerypoint.app.model.CategoriaJoya;
import com.jewlerypoint.app.model.Cliente;
import com.jewlerypoint.app.model.Joya;
import com.jewlerypoint.app.model.RolUsuario;
import com.jewlerypoint.app.model.UbicacionCustodia;
import com.jewlerypoint.app.model.Usuario;
import com.jewlerypoint.app.repository.CategoriaJoyaRepository;
import com.jewlerypoint.app.repository.ClienteRepository;
import com.jewlerypoint.app.repository.JoyaRepository;
import com.jewlerypoint.app.repository.UbicacionCustodiaRepository;
import com.jewlerypoint.app.repository.UsuarioRepository;

/**
 * Precarga inicial de datos de referencia y prueba en MySQL cuando la base está vacía.
 */
@Component
public class DataInitializer implements CommandLineRunner {

	private static final String IMG_ANILLO_SOLITARIO = "https://images.unsplash.com/photo-1605100804763-247f67b3557e?auto=format&fit=crop&w=800&q=80";
	private static final String IMG_COLLAR_ESMERALDA = "https://images.unsplash.com/photo-1599643478518-a784e5dc4c8f?auto=format&fit=crop&w=800&q=80";
	private static final String IMG_PULSERA_PLATINO = "https://images.unsplash.com/photo-1611591437281-460bfbe1220a?auto=format&fit=crop&w=800&q=80";
	private static final String IMG_ARETES_ESMERALDA = "https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?auto=format&fit=crop&w=800&q=80";
	private static final String IMG_RELOJ_CLASICO = "https://images.unsplash.com/photo-1524592094714-0f0654e20314?auto=format&fit=crop&w=800&q=80";
	private static final String IMG_ARGOLLA_TALLER = "https://images.unsplash.com/photo-1603561591411-07134e71a2a9?auto=format&fit=crop&w=800&q=80";
	private static final String IMG_PLACEHOLDER = "/images/joya-placeholder.svg";

	private final UsuarioRepository usuarioRepository;
	private final CategoriaJoyaRepository categoriaJoyaRepository;
	private final UbicacionCustodiaRepository ubicacionCustodiaRepository;
	private final ClienteRepository clienteRepository;
	private final JoyaRepository joyaRepository;
	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public DataInitializer(
		UsuarioRepository usuarioRepository,
		CategoriaJoyaRepository categoriaJoyaRepository,
		UbicacionCustodiaRepository ubicacionCustodiaRepository,
		ClienteRepository clienteRepository,
		JoyaRepository joyaRepository
	) {
		this.usuarioRepository = usuarioRepository;
		this.categoriaJoyaRepository = categoriaJoyaRepository;
		this.ubicacionCustodiaRepository = ubicacionCustodiaRepository;
		this.clienteRepository = clienteRepository;
		this.joyaRepository = joyaRepository;
	}

	@Override
	@Transactional
	public void run(String... args) {
		if (usuarioRepository.count() == 0) {
			precargarDatosIniciales();
		}
		actualizarImagenesFaltantes();
	}

	private void precargarDatosIniciales() {
		String clavePorDefectoHash = passwordEncoder.encode("123456");

		usuarioRepository.saveAll(List.of(
			new Usuario("Administrador General", "admin@jewlerypoint.com", clavePorDefectoHash, RolUsuario.ADMINISTRADOR, true),
			new Usuario("Asesor Comercial", "asesor@jewlerypoint.com", clavePorDefectoHash, RolUsuario.ASESOR_COMERCIAL, true),
			new Usuario("Maestro Orfebre", "orfebre@jewlerypoint.com", clavePorDefectoHash, RolUsuario.MAESTRO_ORFEBRE, true),
			new Usuario("Custodio de Bóveda", "custodio@jewlerypoint.com", clavePorDefectoHash, RolUsuario.CUSTODIO_BOVEDA, true),
			new Usuario("Auditor Tasador", "auditor@jewlerypoint.com", clavePorDefectoHash, RolUsuario.AUDITOR_TASADOR, true)
		));

		CategoriaJoya anillos = categoriaJoyaRepository.save(
			new CategoriaJoya("Anillos", "Anillos de compromiso, argollas y solitarios en metales preciosos.")
		);
		CategoriaJoya collares = categoriaJoyaRepository.save(
			new CategoriaJoya("Collares", "Cadenas, gargantillas y dijes engarzados de alta joyería.")
		);
		CategoriaJoya pulseras = categoriaJoyaRepository.save(
			new CategoriaJoya("Pulseras", "Brazaletes rígidos, esclavas y pulseras articuladas.")
		);
		CategoriaJoya aretes = categoriaJoyaRepository.save(
			new CategoriaJoya("Aretes", "Topos, argollas y pendientes con gemas certificadas.")
		);
		CategoriaJoya relojeria = categoriaJoyaRepository.save(
			new CategoriaJoya("Relojería", "Piezas de alta relojería mecánica y ediciones de colección.")
		);

		UbicacionCustodia bovedaPrincipal = ubicacionCustodiaRepository.save(
			new UbicacionCustodia("BOV-01", "Bóveda Principal", "BOVEDA", 200)
		);
		UbicacionCustodia vitrinaEsmeraldas = ubicacionCustodiaRepository.save(
			new UbicacionCustodia("VIT-01", "Vitrina Esmeraldas", "VITRINA", 40)
		);
		UbicacionCustodia mesaOrfebreria = ubicacionCustodiaRepository.save(
			new UbicacionCustodia("TAL-01", "Mesa Orfebrería", "TALLER", 25)
		);

		clienteRepository.saveAll(List.of(
			new Cliente("1010203040", "Valeria Mendoza Ríos", "3104567890", "valeria.mendoza@correo.com", "Cra 15 # 93-40, Bogotá"),
			new Cliente("1020304050", "Santiago Restrepo Pardo", "3119876543", "santiago.restrepo@correo.com", "Calle 10 # 42-18, Medellín"),
			new Cliente("79845123", "Camila Salazar Duarte", "3152345678", "camila.salazar@correo.com", "Av 6N # 24-12, Cali"),
			new Cliente("80112233", "Andrés Felipe Torres", "3187654321", "andres.torres@correo.com", "Calle 85 # 11-50, Bogotá")
		));

		joyaRepository.saveAll(List.of(
			new Joya(
				"JWL-ORO-001",
				"Anillo Solitario Real 18K",
				"Oro Amarillo",
				"18K",
				new BigDecimal("6.450"),
				new BigDecimal("4850000.00"),
				Joya.ESTADO_EN_BOVEDA,
				anillos,
				bovedaPrincipal,
				IMG_ANILLO_SOLITARIO
			),
			new Joya(
				"JWL-ESM-014",
				"Collar Esmeralda Muzo Imperial",
				"Oro Blanco",
				"18K",
				new BigDecimal("14.800"),
				new BigDecimal("18500000.00"),
				Joya.ESTADO_EN_VITRINA,
				collares,
				vitrinaEsmeraldas,
				IMG_COLLAR_ESMERALDA
			),
			new Joya(
				"JWL-PLT-003",
				"Pulsera Riviere Platino Diamantes",
				"Platino",
				"950",
				new BigDecimal("18.250"),
				new BigDecimal("22400000.00"),
				Joya.ESTADO_EN_BOVEDA,
				pulseras,
				bovedaPrincipal,
				IMG_PULSERA_PLATINO
			),
			new Joya(
				"JWL-ART-004",
				"Aretes Gota Esmeralda y Brillantes",
				"Oro Blanco",
				"18K",
				new BigDecimal("5.120"),
				new BigDecimal("7900000.00"),
				Joya.ESTADO_EN_VITRINA,
				aretes,
				vitrinaEsmeraldas,
				IMG_ARETES_ESMERALDA
			),
			new Joya(
				"JWL-REL-005",
				"Reloj Cronógrafo Clásico 18K",
				"Oro Rosa",
				"18K",
				new BigDecimal("92.500"),
				new BigDecimal("34200000.00"),
				Joya.ESTADO_EN_BOVEDA,
				relojeria,
				bovedaPrincipal,
				IMG_RELOJ_CLASICO
			),
			new Joya(
				"JWL-TAL-006",
				"Argolla Alianza Artesanal en Ajuste",
				"Oro Amarillo",
				"18K",
				new BigDecimal("4.900"),
				new BigDecimal("2950000.00"),
				Joya.ESTADO_EN_TALLER,
				anillos,
				mesaOrfebreria,
				IMG_ARGOLLA_TALLER
			)
		));
	}

	private void actualizarImagenesFaltantes() {
		List<Joya> joyasExistentes = joyaRepository.findAllConRelaciones();
		List<Joya> joyasActualizadas = new ArrayList<>();

		for (Joya joya : joyasExistentes) {
			if (joya.getImagenUrl() == null || joya.getImagenUrl().isBlank()) {
				joya.setImagenUrl(resolverImagenPorDefecto(joya));
				joyasActualizadas.add(joya);
			}
		}

		if (!joyasActualizadas.isEmpty()) {
			joyaRepository.saveAll(joyasActualizadas);
		}
	}

	private String resolverImagenPorDefecto(Joya joya) {
		if ("JWL-TAL-006".equalsIgnoreCase(joya.getCodigoSku())) {
			return IMG_ARGOLLA_TALLER;
		}
		if (joya.getCategoria() == null || joya.getCategoria().getNombre() == null) {
			return IMG_PLACEHOLDER;
		}
		String categoria = joya.getCategoria().getNombre().toLowerCase(Locale.ROOT);
		if (categoria.contains("anillo")) {
			return IMG_ANILLO_SOLITARIO;
		}
		if (categoria.contains("collar")) {
			return IMG_COLLAR_ESMERALDA;
		}
		if (categoria.contains("pulsera")) {
			return IMG_PULSERA_PLATINO;
		}
		if (categoria.contains("arete")) {
			return IMG_ARETES_ESMERALDA;
		}
		if (categoria.contains("reloj")) {
			return IMG_RELOJ_CLASICO;
		}
		return IMG_PLACEHOLDER;
	}
}
