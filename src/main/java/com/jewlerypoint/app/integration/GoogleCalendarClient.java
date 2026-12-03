package com.jewlerypoint.app.integration;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.googleapis.json.GoogleJsonResponseException;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.CalendarScopes;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;

/**
 * Cliente de integración con el SDK oficial de Google Calendar API para Java.
 */
@Component
public class GoogleCalendarClient {

	private static final Logger LOGGER = LoggerFactory.getLogger(GoogleCalendarClient.class);
	private static final String ZONA_HORARIA_BOGOTA = "America/Bogota";
	private static final ZoneId ZONE_ID_BOGOTA = ZoneId.of(ZONA_HORARIA_BOGOTA);
	private static final String PREFIJO_RESPALDO_LOCAL = "GCAL-LOCAL-";
	private static final String NOMBRE_APLICACION = "JewleryPoint";
	private static final String ENV_CREDENTIALS_JSON = "GOOGLE_CREDENTIALS_JSON";

	private final ResourceLoader resourceLoader;
	private final String credentialsPath;
	private final String calendarId;

	public GoogleCalendarClient(
		ResourceLoader resourceLoader,
		@Value("${google.calendar.credentials.path:classpath:google-credentials.json}") String credentialsPath,
		@Value("${google.calendar.id:primary}") String calendarId
	) {
		this.resourceLoader = resourceLoader;
		this.credentialsPath = (credentialsPath != null) ? credentialsPath.trim() : "classpath:google-credentials.json";
		this.calendarId = (calendarId != null && !calendarId.isBlank()) ? calendarId.trim() : "primary";
	}

	/**
	 * Resultado inmutable (Java puro) de una operación contra Google Calendar API.
	 */
	public static class ResultadoSync {

		private final String eventId;
		private final boolean sincronizado;
		private final String detalleError;

		public ResultadoSync(String eventId, boolean sincronizado, String detalleError) {
			this.eventId = eventId;
			this.sincronizado = sincronizado;
			this.detalleError = detalleError;
		}

		public String getEventId() {
			return eventId;
		}

		public boolean isSincronizado() {
			return sincronizado;
		}

		public String getDetalleError() {
			return detalleError;
		}
	}

	/**
	 * Crea un evento en Google Calendar y devuelve solo su identificador (compatibilidad).
	 */
	public String crearEventoCita(String titulo, String descripcion, LocalDateTime inicio, LocalDateTime fin) {
		return crearEventoCitaDetallado(titulo, descripcion, inicio, fin).getEventId();
	}

	/**
	 * Crea un evento en Google Calendar devolviendo el ID generado y cualquier detalle de error real de Google.
	 */
	public ResultadoSync crearEventoCitaDetallado(
		String titulo,
		String descripcion,
		LocalDateTime inicio,
		LocalDateTime fin
	) {
		try {
			Calendar service = construirClienteCalendar();
			if (service == null) {
				String idLocal = generarIdLocal();
				String mensaje = "No se encontró GOOGLE_CREDENTIALS_JSON ni archivo de credenciales en '"
					+ credentialsPath + "'.";
				LOGGER.warn("{} Usando respaldo local '{}'.", mensaje, idLocal);
				return new ResultadoSync(idLocal, false, mensaje);
			}

			Event evento = new Event()
				.setSummary(titulo)
				.setDescription(descripcion);

			EventDateTime inicioEvento = new EventDateTime()
				.setDateTime(convertirADateTime(inicio))
				.setTimeZone(ZONA_HORARIA_BOGOTA);
			EventDateTime finEvento = new EventDateTime()
				.setDateTime(convertirADateTime(fin))
				.setTimeZone(ZONA_HORARIA_BOGOTA);

			evento.setStart(inicioEvento);
			evento.setEnd(finEvento);

			Event creado = service.events().insert(calendarId, evento).execute();
			if (creado != null && creado.getId() != null) {
				LOGGER.info(
					"Evento '{}' sincronizado en Google Calendar '{}' con ID '{}'.",
					titulo,
					calendarId,
					creado.getId()
				);
				return new ResultadoSync(creado.getId(), true, null);
			}

			String idLocal = generarIdLocal();
			String mensaje = "Google Calendar respondió sin identificador de evento.";
			LOGGER.warn("{} Se asigna respaldo local '{}'.", mensaje, idLocal);
			return new ResultadoSync(idLocal, false, mensaje);
		} catch (Exception ex) {
			String idLocal = generarIdLocal();
			String detalle = extraerMensajeErrorGoogle(ex);
			LOGGER.error(
				"Error al crear evento en Google Calendar '{}': {}. Se asigna respaldo local '{}'.",
				calendarId,
				detalle,
				idLocal
			);
			ex.printStackTrace();
			return new ResultadoSync(idLocal, false, detalle);
		}
	}

	/**
	 * Cancela (elimina) un evento remoto en Google Calendar si corresponde a un evento sincronizado.
	 */
	public void cancelarEventoCita(String googleEventId) {
		cancelarEventoCitaDetallado(googleEventId);
	}

	/**
	 * Elimina un evento real en Google Calendar devolviendo si la operación remota tuvo éxito o el error detallado.
	 */
	public ResultadoSync cancelarEventoCitaDetallado(String googleEventId) {
		if (!esEventoRealGoogle(googleEventId)) {
			return new ResultadoSync(googleEventId, false, null);
		}

		try {
			Calendar service = construirClienteCalendar();
			if (service == null) {
				String mensaje = "No se encontró el archivo de credenciales en '" + credentialsPath
					+ "' al cancelar el evento '" + googleEventId + "'.";
				LOGGER.warn(mensaje);
				return new ResultadoSync(googleEventId, false, mensaje);
			}
			service.events().delete(calendarId, googleEventId).execute();
			LOGGER.info("Evento '{}' eliminado correctamente de Google Calendar '{}'.", googleEventId, calendarId);
			return new ResultadoSync(googleEventId, true, null);
		} catch (Exception ex) {
			String detalle = extraerMensajeErrorGoogle(ex);
			LOGGER.error(
				"Error al eliminar evento '{}' en Google Calendar '{}': {}",
				googleEventId,
				calendarId,
				detalle
			);
			ex.printStackTrace();
			return new ResultadoSync(googleEventId, false, detalle);
		}
	}

	public boolean esEventoRealGoogle(String googleEventId) {
		return googleEventId != null
			&& !googleEventId.isBlank()
			&& !googleEventId.startsWith(PREFIJO_RESPALDO_LOCAL);
	}

	public String getCalendarId() {
		return calendarId;
	}

	public String getCalendarEmbedUrl() {
		String idSeguro = (calendarId != null && !calendarId.isBlank()) ? calendarId.trim() : "primary";
		return "https://calendar.google.com/calendar/embed?src="
			+ URLEncoder.encode(idSeguro, StandardCharsets.UTF_8)
			+ "&ctz=America%2FBogota";
	}

	public boolean isCredencialesDisponibles() {
		try (InputStream stream = abrirStreamCredenciales()) {
			return stream != null;
		} catch (IOException ex) {
			return false;
		}
	}

	private Calendar construirClienteCalendar() throws IOException, GeneralSecurityException {
		try (InputStream credencialesStream = abrirStreamCredenciales()) {
			if (credencialesStream == null) {
				return null;
			}
			GoogleCredentials credentials = GoogleCredentials.fromStream(credencialesStream)
				.createScoped(Collections.singleton(CalendarScopes.CALENDAR));

			return new Calendar.Builder(
				GoogleNetHttpTransport.newTrustedTransport(),
				GsonFactory.getDefaultInstance(),
				new HttpCredentialsAdapter(credentials)
			).setApplicationName(NOMBRE_APLICACION).build();
		}
	}

	private InputStream abrirStreamCredenciales() throws IOException {
		String jsonEnv = System.getenv(ENV_CREDENTIALS_JSON);
		if (jsonEnv != null && !jsonEnv.isBlank()) {
			return new ByteArrayInputStream(jsonEnv.trim().getBytes(StandardCharsets.UTF_8));
		}

		if (credentialsPath != null && !credentialsPath.isBlank()) {
			Resource resource = resourceLoader.getResource(credentialsPath);
			if (resource.exists() && resource.isReadable()) {
				return resource.getInputStream();
			}
			if (!credentialsPath.startsWith("classpath:") && !credentialsPath.startsWith("file:")) {
				Path rutaLocal = Path.of(credentialsPath);
				if (Files.isRegularFile(rutaLocal) && Files.isReadable(rutaLocal)) {
					return Files.newInputStream(rutaLocal);
				}
			}
		}

		ClassPathResource respaldoClasspath = new ClassPathResource("google-credentials.json");
		if (respaldoClasspath.exists() && respaldoClasspath.isReadable()) {
			return respaldoClasspath.getInputStream();
		}
		return null;
	}

	/**
	 * Convierte LocalDateTime a DateTime de Google incluyendo explícitamente el offset de America/Bogota (-05:00).
	 */
	private DateTime convertirADateTime(LocalDateTime fechaHora) {
		ZonedDateTime fechaZonaColombia = ZonedDateTime.of(fechaHora, ZONE_ID_BOGOTA);
		int offsetMinutos = fechaZonaColombia.getOffset().getTotalSeconds() / 60;
		return new DateTime(fechaZonaColombia.toInstant().toEpochMilli(), offsetMinutos);
	}

	private String extraerMensajeErrorGoogle(Exception ex) {
		if (ex instanceof GoogleJsonResponseException jsonEx && jsonEx.getDetails() != null) {
			return "HTTP " + jsonEx.getStatusCode() + " - " + jsonEx.getDetails().getMessage();
		}
		String base = (ex.getMessage() != null && !ex.getMessage().isBlank())
			? ex.getMessage()
			: ex.getClass().getSimpleName();
		Throwable causa = ex.getCause();
		while (causa != null && causa.getCause() != null) {
			causa = causa.getCause();
		}
		if (causa != null) {
			String detalleCausa = causa.getClass().getSimpleName()
				+ (causa.getMessage() != null ? ": " + causa.getMessage() : "");
			if (!base.contains(detalleCausa)) {
				return base + " | Causa raíz: " + detalleCausa;
			}
		}
		return base;
	}

	private String generarIdLocal() {
		return PREFIJO_RESPALDO_LOCAL + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
	}
}
