package com.jewlerypoint.app.integration;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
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

	private final ResourceLoader resourceLoader;
	private final String credentialsPath;
	private final String calendarId;

	public GoogleCalendarClient(
		ResourceLoader resourceLoader,
		@Value("${google.calendar.credentials.path:classpath:google-credentials.json}") String credentialsPath,
		@Value("${google.calendar.id:primary}") String calendarId
	) {
		this.resourceLoader = resourceLoader;
		this.credentialsPath = credentialsPath;
		this.calendarId = calendarId;
	}

	/**
	 * Crea un evento en Google Calendar y devuelve su identificador, o un ID de respaldo local si no hay credenciales.
	 */
	public String crearEventoCita(String titulo, String descripcion, LocalDateTime inicio, LocalDateTime fin) {
		try {
			Calendar service = construirClienteCalendar();
			if (service == null) {
				String idLocal = generarIdLocal();
				LOGGER.warn(
					"No se encontró el archivo de credenciales de Google Calendar en '{}'. Usando respaldo local '{}'.",
					credentialsPath,
					idLocal
				);
				return idLocal;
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
				return creado.getId();
			}
			return generarIdLocal();
		} catch (IOException | GeneralSecurityException ex) {
			String idLocal = generarIdLocal();
			LOGGER.warn(
				"No fue posible sincronizar el evento con Google Calendar '{}' ({}). Verifique que el calendario esté compartido con la cuenta de servicio. Se asigna respaldo local '{}'.",
				calendarId,
				ex.getMessage(),
				idLocal
			);
			return idLocal;
		}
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

	/**
	 * Cancela (elimina) un evento remoto en Google Calendar si corresponde a un evento sincronizado.
	 */
	public void cancelarEventoCita(String googleEventId) {
		if (googleEventId == null || googleEventId.isBlank() || googleEventId.startsWith(PREFIJO_RESPALDO_LOCAL)) {
			return;
		}

		try {
			Calendar service = construirClienteCalendar();
			if (service == null) {
				LOGGER.warn(
					"Credenciales de Google Calendar no disponibles al intentar cancelar el evento '{}'.",
					googleEventId
				);
				return;
			}
			service.events().delete(calendarId, googleEventId).execute();
		} catch (IOException | GeneralSecurityException ex) {
			LOGGER.warn(
				"No fue posible cancelar el evento '{}' en Google Calendar: {}",
				googleEventId,
				ex.getMessage()
			);
		}
	}

	private Calendar construirClienteCalendar() throws IOException, GeneralSecurityException {
		try (InputStream credencialesStream = abrirStreamCredenciales()) {
			if (credencialesStream == null) {
				return null;
			}
			GoogleCredentials credentials = GoogleCredentials.fromStream(credencialesStream)
				.createScoped(List.of(CalendarScopes.CALENDAR));

			return new Calendar.Builder(
				GoogleNetHttpTransport.newTrustedTransport(),
				GsonFactory.getDefaultInstance(),
				new HttpCredentialsAdapter(credentials)
			).setApplicationName(NOMBRE_APLICACION).build();
		}
	}

	private InputStream abrirStreamCredenciales() throws IOException {
		if (credentialsPath == null || credentialsPath.isBlank()) {
			return null;
		}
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
		return null;
	}

	private DateTime convertirADateTime(LocalDateTime fechaHora) {
		Date fecha = Date.from(fechaHora.atZone(ZONE_ID_BOGOTA).toInstant());
		return new DateTime(fecha, TimeZone.getTimeZone(ZONA_HORARIA_BOGOTA));
	}

	private String generarIdLocal() {
		return PREFIJO_RESPALDO_LOCAL + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
	}
}
