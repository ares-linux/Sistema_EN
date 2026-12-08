package sistema_en;

import utilidades.UtilidadesRutas;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.http.FileContent;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.CalendarScopes;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
// IMPORTES NUEVOS PARA GOOGLE SHEETS
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.SheetsScopes;
import com.google.api.services.sheets.v4.model.Spreadsheet;
import com.google.api.services.sheets.v4.model.SpreadsheetProperties;
import com.google.api.services.drive.model.File; // <--- Mantenemos este como predeterminado
import com.google.api.services.gmail.Gmail;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import com.google.api.services.sheets.v4.model.ValueRange;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import com.google.api.services.sheets.v4.model.BatchUpdateSpreadsheetRequest;
import com.google.api.services.sheets.v4.model.Border;
import com.google.api.services.sheets.v4.model.Borders;
import com.google.api.services.sheets.v4.model.CellData;
import com.google.api.services.sheets.v4.model.CellFormat;
import com.google.api.services.sheets.v4.model.DimensionProperties;
import com.google.api.services.sheets.v4.model.DimensionRange;
import com.google.api.services.sheets.v4.model.GridRange;
import com.google.api.services.sheets.v4.model.NumberFormat;
import com.google.api.services.sheets.v4.model.RepeatCellRequest;
import com.google.api.services.sheets.v4.model.Request;
import com.google.api.services.sheets.v4.model.TextFormat;
import com.google.api.services.sheets.v4.model.UpdateDimensionPropertiesRequest;
import dao.TrabajoDAO;
import sistema_en.Objetos.Evidencia;
import sistema_en.Objetos.Trabajo;
import com.google.api.services.gmail.GmailScopes;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.api.services.calendar.model.EventReminder;
import dao.ConfiguracionesDAO;
import java.time.LocalTime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Proveedor central de las integraciones con Google: autenticacion OAuth,
 * Google Drive, Google Sheets, Gmail y Google Calendar.
 *
 * <p>Agrupa las operaciones que hablan con las APIs de Google para que las
 * ventanas no construyan sus propios servicios ni repitan la gestion de
 * credenciales. Las llamadas de red deben ejecutarse a traves de
 * {@link EjecutorGoogle}, nunca en el hilo de eventos de Swing.</p>
 *
 * @author ares
 */
public class GoogleServicesProvider {

    private static String url;

    /**
     * Clase de utilidad: no se instancia.
     */
    private GoogleServicesProvider() {
    }
    
    /** Nombre que se envia a las APIs de Google para identificar la aplicacion. */
    public static final String APPLICATION_NAME = "Sistema EN";
    /** Fabrica JSON compartida por los servicios de Google. */
    public static final JsonFactory JSON_FACTORY = com.google.api.client.json.gson.GsonFactory.getDefaultInstance();
    /** Carpeta donde se guardan los tokens OAuth del usuario. */
    public static final String TOKENS_DIRECTORY_PATH = "tokens";
    /** Transporte HTTP compartido por los servicios de Google. */
    public static final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
    
    private static final List<String> SCOPES = Arrays.asList(
            DriveScopes.DRIVE,
            SheetsScopes.SPREADSHEETS,
            GmailScopes.GMAIL_SEND,
            CalendarScopes.CALENDAR_EVENTS
    );
    
    /** Nombre del archivo de credenciales OAuth que debe acompanar al ejecutable. */
    public static final String CREDENTIALS_FILE_PATH = "credentials.json";

    /**
     * Obtiene el inicializador de peticiones autenticadas con Google.
     *
     * <p>Busca el archivo de credenciales, ejecuta el flujo OAuth (abriendo el
     * navegador la primera vez) y devuelve un inicializador que renueva el
     * token automaticamente. Si Google revoca el token, desconecta la cuenta y
     * fuerza una nueva autenticacion.</p>
     *
     * @param HTTP_TRANSPORT transporte HTTP a utilizar
     * @return inicializador de peticiones autenticadas
     * @throws Exception si no se encuentra el archivo de credenciales o falla
     *                   la autorizacion
     */
    public static synchronized com.google.api.client.http.HttpRequestInitializer getCredentials(final HttpTransport HTTP_TRANSPORT) throws Exception {
        java.io.File credentialsFile = UtilidadesRutas.buscarCredenciales();
        if (credentialsFile == null) {
            throw new Exception("No se encontró el archivo '" + CREDENTIALS_FILE_PATH + "' junto al ejecutable. "
                    + "Rutas buscadas: " + UtilidadesRutas.archivoConfig(CREDENTIALS_FILE_PATH).getAbsolutePath()
                    + ", " + UtilidadesRutas.archivoConfigUsuario(CREDENTIALS_FILE_PATH).getAbsolutePath()
                    + ", " + new java.io.File(System.getProperty("user.dir"), CREDENTIALS_FILE_PATH).getAbsolutePath());
        }

        GoogleClientSecrets clientSecrets;
        try (FileInputStream in = new FileInputStream(credentialsFile)) {
            clientSecrets = GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));
        }

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                HTTP_TRANSPORT, JSON_FACTORY, clientSecrets, SCOPES)
                .setDataStoreFactory(new FileDataStoreFactory(UtilidadesRutas.directorioTokens()))
                .setAccessType("offline")
                .build();

        LocalServerReceiver receiver = new LocalServerReceiver.Builder().setPort(9999).build();
        final Credential credential = new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");

        return new com.google.api.client.http.HttpRequestInitializer() {
            @Override
            public void initialize(com.google.api.client.http.HttpRequest request) throws java.io.IOException {
                credential.initialize(request);

                final com.google.api.client.http.HttpUnsuccessfulResponseHandler defaultHandler = request.getUnsuccessfulResponseHandler();
                request.setUnsuccessfulResponseHandler(new com.google.api.client.http.HttpUnsuccessfulResponseHandler() {
                    @Override
                    public boolean handleResponse(com.google.api.client.http.HttpRequest req, com.google.api.client.http.HttpResponse response, boolean supportsRetry) throws java.io.IOException {
                        boolean retry = false;
                        if (defaultHandler != null) {
                            try {
                                retry = defaultHandler.handleResponse(req, response, supportsRetry);
                            } catch (com.google.api.client.auth.oauth2.TokenResponseException e) {
                                if (e.getDetails() != null && "invalid_grant".equals(e.getDetails().getError())) {
                                    System.out.println("Token expirado o revocado. Desconectando para forzar re-autenticación...");
                                    desconectar();
                                    try {
                                        com.google.api.client.http.HttpRequestInitializer newCred = getCredentials(HTTP_TRANSPORT);
                                        newCred.initialize(req);
                                        return true; // Reintentar la petición original
                                    } catch (Exception ex) {
                                        throw e;
                                    }
                                }
                                throw e;
                            }
                        }
                        return retry;
                    }
                });
            }
        };
    }

    /**
     * Crea un cliente autenticado de Google Sheets.
     *
     * @return servicio de Sheets listo para usar
     * @throws Exception si falla la autenticacion
     */
    public static Sheets getSheetsService() throws Exception {
        final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
        return new Sheets.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                .setApplicationName(APPLICATION_NAME)
                .build();
    }
    
    /**
     * Crea un cliente autenticado de Gmail.
     *
     * @return servicio de Gmail listo para usar
     * @throws Exception si falla la autenticacion
     */
    public static Gmail getGmailService() throws Exception {
        final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
        return new Gmail.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                .setApplicationName(APPLICATION_NAME)
                .build();
    }
    
    /**
     * Crea un cliente autenticado de Google Calendar.
     *
     * @return servicio de Calendar listo para usar
     * @throws Exception si falla la autenticacion
     */
    public static Calendar getCalendarService() throws Exception {
        final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
        return new Calendar.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                .setApplicationName(APPLICATION_NAME)
                .build();
    }

    /**
     * Comprueba que la cuenta vinculada tenga un token valido con permisos de
     * Google Calendar realizando una llamada ligera a la API.
     *
     * @return {@code true} si la conexion con Calendar funciona
     */
    public static boolean verificarConexionCalendar() {
        if (!estaConectado()) return false;
        try {
            Calendar service = getCalendarService();
            // Llamada ligera a la API para verificar si el token tiene permisos y es válido
            service.calendarList().list().setMaxResults(1).execute();
            return true;
        } catch (Exception e) {
            System.out.println("❌ Error al verificar la conexión de Google Calendar:");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Calcula el intervalo del evento a partir de las fechas del trabajo.
     *
     * @param trabajo     trabajo del que se toman las fechas
     * @param horaDefecto hora a usar cuando el trabajo no define una
     * @return un array con inicio y fin, o null si el trabajo no tiene fecha de inicio
     */
    private static EventDateTime[] calcularIntervalo(Trabajo trabajo, LocalTime horaDefecto) {
        java.time.LocalDate fechaInicio = trabajo.getFecha_inicio();
        if (fechaInicio == null) {
            return null;
        }

        if (horaDefecto == null) {
            horaDefecto = LocalTime.of(9, 0); // 9:00 AM por defecto
        }

        java.time.LocalDateTime inicioDateTime = fechaInicio.atTime(horaDefecto);
        java.time.ZonedDateTime zdtInicio = inicioDateTime.atZone(java.time.ZoneId.systemDefault());
        com.google.api.client.util.DateTime startDateTime = new com.google.api.client.util.DateTime(zdtInicio.toInstant().toEpochMilli());
        EventDateTime inicio = new EventDateTime().setDateTime(startDateTime)
                .setTimeZone(java.time.ZoneId.systemDefault().getId());

        // Fecha de fin (si es null, asignamos 1 hora después del inicio)
        java.time.LocalDate fechaFin = trabajo.getFecha_fin();
        java.time.LocalDateTime finDateTime = (fechaFin != null) ? fechaFin.atTime(horaDefecto).plusHours(1) : inicioDateTime.plusHours(1);

        if (!finDateTime.isAfter(inicioDateTime)) {
            finDateTime = inicioDateTime.plusHours(1); // Forzar que al menos dure 1 hora
        }
        java.time.ZonedDateTime zdtFin = finDateTime.atZone(java.time.ZoneId.systemDefault());
        com.google.api.client.util.DateTime endDateTime = new com.google.api.client.util.DateTime(zdtFin.toInstant().toEpochMilli());
        EventDateTime fin = new EventDateTime().setDateTime(endDateTime)
                .setTimeZone(java.time.ZoneId.systemDefault().getId());

        return new EventDateTime[]{inicio, fin};
    }

    /**
     * Arma el evento con los datos que la aplicacion administra. Lo comparten la
     * creacion y la actualizacion, para que las dos rutas no diverjan.
     *
     * @param trabajo     trabajo del que se toman los datos
     * @param horaDefecto hora a usar cuando el trabajo no define una
     * @return el evento, o null si el trabajo no tiene fecha de inicio
     */
    private static Event construirEvento(Trabajo trabajo, LocalTime horaDefecto) {
        EventDateTime[] intervalo = calcularIntervalo(trabajo, horaDefecto);
        if (intervalo == null) {
            System.out.println("⚠️ El trabajo no tiene fecha de inicio, no se puede crear el evento.");
            return null;
        }

        Event evento = new Event()
                .setSummary("Trabajo: " + trabajo.getDescripcion())
                .setDescription("Dirección: " + trabajo.getDireccion() + "\nEstado: " + trabajo.getEstado())
                .setStart(intervalo[0])
                .setEnd(intervalo[1]);
        aplicarRecordatorio30(evento);
        return evento;
    }

    /**
     * Garantiza que el evento tenga un aviso emergente 30 minutos antes.
     *
     * <p>Si el evento ya tenia recordatorios personalizados se conservan, pero
     * se elimina cualquier popup de 30 minutos repetido antes de agregar el
     * propio. Los recordatorios predeterminados de Google no se pueden mezclar
     * con uno personalizado, asi que se desactivan.</p>
     *
     * @param evento evento a modificar
     */
    private static void aplicarRecordatorio30(Event evento) {
        Event.Reminders recordatorios = evento.getReminders();
        if (recordatorios == null) {
            recordatorios = new Event.Reminders();
        }

        List<EventReminder> avisos = recordatorios.getOverrides();
        avisos = (avisos == null) ? new java.util.ArrayList<>() : new java.util.ArrayList<>(avisos);
        avisos.removeIf(aviso -> "popup".equals(aviso.getMethod())
                && Integer.valueOf(30).equals(aviso.getMinutes()));
        avisos.add(new EventReminder().setMethod("popup").setMinutes(30));

        recordatorios.setUseDefault(false);
        recordatorios.setOverrides(avisos);
        evento.setReminders(recordatorios);
    }

    /**
     * Crea un evento en el calendario principal con los datos del trabajo.
     *
     * @param trabajo     trabajo del que se toman fechas, descripcion y estado
     * @param horaDefecto hora a usar cuando el trabajo no define una
     * @return id del evento creado, o {@code null} si no se pudo crear
     */
    public static String crearEventoTrabajo(Trabajo trabajo, LocalTime horaDefecto) throws Exception {
        Event evento = construirEvento(trabajo, horaDefecto);
        if (evento == null) {
            return null;
        }

        Calendar service = getCalendarService();

        // Insertar el evento en el calendario principal
        evento = service.events().insert("primary", evento).execute();
        System.out.println("✅ Evento creado en Google Calendar. Enlace: " + evento.getHtmlLink());

        return evento.getId();
    }

    /**
     * Actualiza el evento que ya existe en el calendario del trabajo.
     *
     * Se hace get, se pisan solo los campos que administra la aplicacion y se
     * manda update. Actualizar a ciegas borraria asistentes, recordatorios y
     * demas campos que la app nunca toco.
     *
     * @param trabajo     trabajo con los datos actualizados
     * @param horaDefecto hora a usar cuando el trabajo no define una
     * @param idEvento    id del evento existente en Google Calendar
     * @return el id del evento actualizado, o null si ya no existe en Google
     *         (por ejemplo si se borro desde el calendario a mano) y hay que crearlo
     */
    public static String actualizarEventoTrabajo(Trabajo trabajo, LocalTime horaDefecto, String idEvento) throws Exception {
        if (idEvento == null || idEvento.isBlank()) {
            return null;
        }

        Event evento = construirEvento(trabajo, horaDefecto);
        if (evento == null) {
            return null;
        }

        Calendar service = getCalendarService();

        Event existente;
        try {
            existente = service.events().get("primary", idEvento).execute();
        } catch (com.google.api.client.http.HttpResponseException e) {
            // Solo un 404 significa que el evento ya no existe. Un fallo de red
            // debe propagarse para no crear un evento duplicado por error.
            if (e.getStatusCode() == 404) {
                return null;
            }
            throw e;
        }

        existente.setSummary(evento.getSummary())
                .setDescription(evento.getDescription())
                .setStart(evento.getStart())
                .setEnd(evento.getEnd());
        aplicarRecordatorio30(existente);

        try {
            existente = service.events().update("primary", idEvento, existente).execute();
        } catch (com.google.api.client.http.HttpResponseException e) {
            if (e.getStatusCode() == 404) {
                return null;
            }
            throw e;
        }
        System.out.println("✅ Evento actualizado en Google Calendar. Enlace: " + existente.getHtmlLink());

        return existente.getId();
    }

    /**
     * Borra el evento del calendario del trabajo.
     *
     * <p>Es idempotente: un id vacio o un evento que ya no existe (404) se
     * consideran un borrado exitoso. Asi se puede reintentar el borrado de un
     * trabajo aunque una parte de sus recursos remotos ya se haya eliminado.</p>
     *
     * @param idEvento id del evento a eliminar
     * @return {@code true} si se elimino o ya no existia, {@code false} ante
     *         cualquier otro error
     */
    public static boolean eliminarEventoTrabajo(String idEvento) {
        try {
            eliminarEventoTrabajoObligatorio(idEvento);
            return true;
        } catch (Exception e) {
            System.out.println("❌ Error al eliminar el evento en Google Calendar:");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Borra el evento y propaga los fallos que no sean un 404. Lo usa la
     * sincronizacion, que necesita distinguir un borrado exitoso de un fallo de
     * red para no perder la referencia al evento.
     *
     * @param idEvento id del evento a eliminar
     * @throws Exception si la API devuelve un error distinto de 404
     */
    private static void eliminarEventoTrabajoObligatorio(String idEvento) throws Exception {
        if (idEvento == null || idEvento.isBlank()) {
            return;
        }
        try {
            getCalendarService().events().delete("primary", idEvento).execute();
            System.out.println("✅ Evento eliminado de Google Calendar.");
        } catch (com.google.api.client.http.HttpResponseException e) {
            if (e.getStatusCode() != 404) {
                throw e;
            }
        }
    }

    /**
     * Elimina los recursos remotos asociados a un trabajo: su carpeta de Drive
     * (con todo su contenido) y su evento de Calendar.
     *
     * <p>Se ejecuta fuera del hilo de Swing, normalmente desde
     * {@link EjecutorGoogle}. Cada borrado es idempotente, de modo que si se
     * reintenta la operacion los recursos que ya no existen no la bloquean.</p>
     *
     * @param idCarpeta id de la carpeta del trabajo en Drive
     * @param idEvento  id del evento del trabajo en Calendar
     * @return {@code true} si ambos recursos quedaron eliminados o ya no existian
     */
    public static boolean eliminarRecursosTrabajo(String idCarpeta, String idEvento) {
        // Si la carpeta no se puede borrar, no se toca el evento: el trabajo
        // sigue existiendo y conviene conservar su calendario hasta reintentar.
        if (!eliminarArchivoDrive(idCarpeta)) {
            return false;
        }
        return eliminarEventoTrabajo(idEvento);
    }

    /**
     * Elimina un archivo de Google Drive.
     *
     * <p>Si el archivo ya no existe (404) o el id viene vacio, se considera que
     * el objetivo ya esta cumplido y se devuelve {@code true}.</p>
     *
     * @param idArchivo id del archivo de Google Drive a eliminar
     * @return {@code true} si se elimino o ya no existia, {@code false} ante
     *         cualquier otro error
     */
    public static boolean eliminarArchivoDrive(String idArchivo) {
        if (idArchivo == null || idArchivo.isBlank()) {
            return true;
        }
        try {
            Drive service = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY,
                    getCredentials(HTTP_TRANSPORT))
                    .setApplicationName(APPLICATION_NAME)
                    .build();
            service.files().delete(idArchivo).execute();
            return true;
        } catch (com.google.api.client.http.HttpResponseException e) {
            return e.getStatusCode() == 404;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Devuelve el enlace web del evento de un trabajo, para abrirlo en el
     * navegador, o null si el trabajo todavia no tiene evento.
     *
     * @param trabajo trabajo del que se consulta el evento
     * @return enlace HTML del evento, o {@code null} si no existe
     */
    public static String obtenerEnlaceEvento(Trabajo trabajo) {
        if (trabajo == null || trabajo.getId_evento() == null || trabajo.getId_evento().isBlank()) {
            return null;
        }
        try {
            Event evento = getCalendarService().events().get("primary", trabajo.getId_evento()).execute();
            return evento.getHtmlLink();
        } catch (Exception e) {
            System.out.println("❌ Error al obtener el enlace del evento:");
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Resultado de sincronizar el evento de un trabajo con Calendar.
     */
    public enum AccionEvento {
        /** No habia nada que hacer. */
        NINGUNA,
        /** Se creo un evento nuevo. */
        CREADO,
        /** Se actualizo el evento existente. */
        ACTUALIZADO,
        /** Se elimino el evento porque ya no correspondia. */
        ELIMINADO
    }

    /**
     * Resumen de una sincronizacion masiva de eventos.
     */
    public static final class ResumenEventos {

        private final int creados;
        private final int actualizados;
        private final int eliminados;
        private final int fallidos;

        /**
         * Crea el resumen con los contadores indicados.
         *
         * @param creados      eventos creados
         * @param actualizados eventos actualizados
         * @param eliminados   eventos eliminados
         * @param fallidos     trabajos que no se pudieron sincronizar
         */
        public ResumenEventos(int creados, int actualizados, int eliminados, int fallidos) {
            this.creados = creados;
            this.actualizados = actualizados;
            this.eliminados = eliminados;
            this.fallidos = fallidos;
        }

        /** @return cantidad de eventos creados */
        public int getCreados() {
            return creados;
        }

        /** @return cantidad de eventos actualizados */
        public int getActualizados() {
            return actualizados;
        }

        /** @return cantidad de eventos eliminados */
        public int getEliminados() {
            return eliminados;
        }

        /** @return cantidad de trabajos que fallaron */
        public int getFallidos() {
            return fallidos;
        }

        /** @return true si se creo, actualizo o elimino al menos un evento */
        public boolean huboCambios() {
            return creados + actualizados + eliminados > 0;
        }
    }

    /**
     * Configuracion de Calendar leida de la base. Se lee una sola vez por
     * sincronizacion para que todos los trabajos usen los mismos valores.
     */
    private static final class ConfigCalendar {

        private final boolean automatico;
        private final LocalTime horaDefecto;
        private final boolean recordatorio30Aplicado;

        private ConfigCalendar(boolean automatico, LocalTime horaDefecto, boolean recordatorio30Aplicado) {
            this.automatico = automatico;
            this.horaDefecto = horaDefecto;
            this.recordatorio30Aplicado = recordatorio30Aplicado;
        }
    }

    /**
     * Lee la configuracion de Calendar. Si falta la clave principal se lanza un
     * error a proposito: asumir que esta apagada borraria todos los eventos por
     * un problema de lectura de la base.
     *
     * @return configuracion de Calendar
     * @throws Exception si no se pudo leer la clave de activacion
     */
    private static ConfigCalendar leerConfigCalendar() throws Exception {
        List<String[]> configs = new ConfiguracionesDAO().obtenerConfiguraciones();

        Boolean automatico = null;
        LocalTime horaDefecto = LocalTime.of(9, 0);
        boolean recordatorio30Aplicado = false;

        for (String[] config : configs) {
            if (config == null || config.length < 3) {
                continue;
            }
            String clave = config[1];
            String valor = config[2];

            if ("automaticamente_eventos".equals(clave)) {
                automatico = Boolean.parseBoolean(valor);
            } else if ("hora_defecto_calendar".equals(clave)) {
                if (valor != null && !valor.isBlank()) {
                    try {
                        horaDefecto = LocalTime.parse(valor);
                    } catch (Exception e) {
                        System.err.println("Hora de Calendar invalida, se usa 09:00: " + valor);
                    }
                }
            } else if ("recordatorio_eventos_30".equals(clave)) {
                recordatorio30Aplicado = Boolean.parseBoolean(valor);
            }
        }

        if (automatico == null) {
            throw new IllegalStateException("No se encontro la configuracion automaticamente_eventos.");
        }

        return new ConfigCalendar(automatico, horaDefecto, recordatorio30Aplicado);
    }

    /**
     * Sincroniza el evento de un trabajo con Calendar.
     *
     * <p>Con la creacion automatica activa y fecha de inicio crea o actualiza.
     * En caso contrario elimina el evento que exista. La operacion es sincronica
     * y debe ejecutarse desde {@link EjecutorGoogle}.</p>
     *
     * @param trabajo trabajo a sincronizar
     * @return accion realizada
     * @throws Exception si falla la llamada a Google
     */
    public static AccionEvento sincronizarEvento(Trabajo trabajo) throws Exception {
        if (trabajo == null) {
            return AccionEvento.NINGUNA;
        }
        return sincronizarEvento(trabajo, leerConfigCalendar());
    }

    /**
     * Sincroniza el evento usando una configuracion ya leida.
     *
     * @param trabajo trabajo a sincronizar
     * @param config  configuracion de Calendar
     * @return accion realizada
     * @throws Exception si falla la llamada a Google
     */
    private static AccionEvento sincronizarEvento(Trabajo trabajo, ConfigCalendar config) throws Exception {
        String idEvento = trabajo.getId_evento();
        boolean tieneEvento = idEvento != null && !idEvento.isBlank();
        boolean debeTenerEvento = config.automatico && trabajo.getFecha_inicio() != null;

        if (!debeTenerEvento) {
            if (!tieneEvento) {
                return AccionEvento.NINGUNA;
            }
            eliminarEventoTrabajoObligatorio(idEvento);
            new TrabajoDAO().actualizarTrabajoIdEvento(trabajo.getId_trabajo(), null);
            return AccionEvento.ELIMINADO;
        }

        if (tieneEvento) {
            // Un null solo significa 404: el evento ya no existe y hay que
            // recrearlo. Los fallos de red se propagan y conservan el id.
            if (actualizarEventoTrabajo(trabajo, config.horaDefecto, idEvento) != null) {
                return AccionEvento.ACTUALIZADO;
            }
        }

        String idNuevo = crearEventoTrabajo(trabajo, config.horaDefecto);
        if (idNuevo == null) {
            return AccionEvento.NINGUNA;
        }
        new TrabajoDAO().actualizarTrabajoIdEvento(trabajo.getId_trabajo(), idNuevo);
        return AccionEvento.CREADO;
    }

    /**
     * Sincronizacion que se ejecuta al abrir el programa. Si aun no se aplico
     * el recordatorio de 30 minutos a los eventos existentes, los actualiza una
     * vez; en arranques posteriores solo crea o elimina los pendientes.
     *
     * @return resumen de la sincronizacion
     * @throws Exception si no se pudo leer la configuracion
     */
    public static ResumenEventos sincronizarEventosAlArrancar() throws Exception {
        // Sin cuenta vinculada no hay eventos que reparar y no se debe abrir el
        // flujo de autorizacion al arrancar. La sincronizacion de Drive usa el
        // mismo criterio.
        if (!estaConectado()) {
            return new ResumenEventos(0, 0, 0, 0);
        }

        ConfigCalendar config = leerConfigCalendar();
        boolean actualizarExistentes = config.automatico && !config.recordatorio30Aplicado;
        ResumenEventos resumen = sincronizarEventosTrabajos(actualizarExistentes, config);

        if (actualizarExistentes && resumen.getFallidos() == 0) {
            new ConfiguracionesDAO().actualizarConfiguracion("recordatorio_eventos_30", "true");
        }
        return resumen;
    }

    /**
     * Sincronizacion completa solicitada por el usuario. Actualiza todos los
     * eventos existentes para aplicarles el recordatorio de 30 minutos y crea o
     * elimina los que correspondan.
     *
     * @return resumen de la sincronizacion
     * @throws Exception si no se pudo leer la configuracion
     */
    public static ResumenEventos sincronizarEventosManual() throws Exception {
        if (!estaConectado()) {
            return new ResumenEventos(0, 0, 0, 0);
        }

        ResumenEventos resumen = sincronizarEventosTrabajos(true, leerConfigCalendar());

        if (resumen.getFallidos() == 0) {
            new ConfiguracionesDAO().actualizarConfiguracion("recordatorio_eventos_30", "true");
        }
        return resumen;
    }

    /**
     * Recorre los trabajos con fecha de inicio o evento y aplica la
     * sincronizacion. Los fallos de un trabajo no detienen a los demas.
     *
     * @param actualizarExistentes true para actualizar tambien los eventos que
     *                             ya existen
     * @param config               configuracion de Calendar
     * @return resumen con los contadores
     */
    private static ResumenEventos sincronizarEventosTrabajos(boolean actualizarExistentes, ConfigCalendar config) {
        List<Trabajo> trabajos = new TrabajoDAO().obtenerTrabajosParaCalendario();
        int creados = 0;
        int actualizados = 0;
        int eliminados = 0;
        int fallidos = 0;

        for (Trabajo trabajo : trabajos) {
            boolean tieneEvento = trabajo.getId_evento() != null && !trabajo.getId_evento().isBlank();
            boolean debeTenerEvento = config.automatico && trabajo.getFecha_inicio() != null;

            // En la sincronizacion de arranque no se tocan los eventos que ya
            // existen y siguen siendo validos; solo se reparan los pendientes.
            if (!actualizarExistentes && debeTenerEvento && tieneEvento) {
                continue;
            }

            try {
                switch (sincronizarEvento(trabajo, config)) {
                    case CREADO:
                        creados++;
                        break;
                    case ACTUALIZADO:
                        actualizados++;
                        break;
                    case ELIMINADO:
                        eliminados++;
                        break;
                    default:
                        break;
                }
            } catch (Exception e) {
                fallidos++;
                System.err.println("[Calendar] No se pudo sincronizar el trabajo "
                        + trabajo.getId_trabajo() + ": " + e);
            }
        }

        return new ResumenEventos(creados, actualizados, eliminados, fallidos);
    }

    /**
     * Sincroniza el evento de un trabajo desde una accion del usuario y avisa
     * si no se pudo completar. Se ejecuta sin reintento para no duplicar
     * eventos cuando se pierde la respuesta de una creacion.
     *
     * @param padre   componente sobre el que se muestran los dialogos
     * @param trabajo trabajo recien guardado
     */
    public static void sincronizarEventoConAviso(java.awt.Component padre, Trabajo trabajo) {
        if (trabajo == null) {
            return;
        }

        boolean tieneEvento = trabajo.getId_evento() != null && !trabajo.getId_evento().isBlank();
        boolean debeTenerEvento;
        try {
            debeTenerEvento = leerConfigCalendar().automatico && trabajo.getFecha_inicio() != null;
        } catch (Exception e) {
            // Si no se pudo leer la configuracion no se puede decidir con
            // certeza; se deja que la sincronizacion muestre el error real.
            debeTenerEvento = true;
        }

        // Sin evento que borrar y sin evento que crear no hay nada que hacer:
        // no se molesta al usuario con un aviso de conexion innecesario.
        if (!debeTenerEvento && !tieneEvento) {
            return;
        }

        EjecutorGoogle.ejecutarSinReintento(() -> sincronizarEvento(trabajo), accion -> {
            if (accion == AccionEvento.ELIMINADO && padre != null) {
                javax.swing.JOptionPane.showMessageDialog(padre,
                        "Se elimino el evento de Google Calendar porque el trabajo ya no tiene fecha de inicio "
                        + "o la creacion automatica esta desactivada.\n"
                        + "Los datos del trabajo y su fecha de inicio se conservan en Sistema EN.",
                        "Google Calendar",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE);
            }
        }, error -> {
            if (padre == null) {
                return;
            }
            javax.swing.JOptionPane.showMessageDialog(padre,
                    "El trabajo se guardo, pero no se pudo sincronizar su evento de Google Calendar:\n"
                    + EjecutorGoogle.mensajeDeError(error)
                    + "\n\nEl cambio quedo pendiente y se reintentara al abrir el programa "
                    + "o al usar \"Sincronizar eventos ahora\".",
                    "Google Calendar",
                    javax.swing.JOptionPane.WARNING_MESSAGE);
        });
    }

    /**
     * Arma el texto que resume una sincronizacion para mostrarlo al usuario.
     *
     * @param resumen resumen de la sincronizacion
     * @return mensaje listo para un dialogo
     */
    public static String mensajeResumen(ResumenEventos resumen) {
        StringBuilder mensaje = new StringBuilder();
        mensaje.append("Eventos creados: ").append(resumen.getCreados()).append('\n');
        mensaje.append("Eventos actualizados: ").append(resumen.getActualizados()).append('\n');
        mensaje.append("Eventos eliminados: ").append(resumen.getEliminados());

        if (resumen.getFallidos() > 0) {
            mensaje.append("\n\nFallaron: ").append(resumen.getFallidos()).append('\n');
            mensaje.append("Revisa la conexion a internet o vuelve a intentarlo con ");
            mensaje.append("\"Sincronizar eventos ahora\".");
        }
        return mensaje.toString();
    }

    /**
     * Lista los archivos de una carpeta de Drive.
     *
     * @param idCarpetaDrive id de la carpeta en Drive
     * @return lista de evidencias encontradas; vacia si no hay conexion o la
     *         carpeta es nula
     */
    public static List<Evidencia> listarArchivosDeCarpeta(String idCarpetaDrive) {
        return listarArchivosDeCarpeta(idCarpetaDrive, false);
    }

    /**
     * Lista los archivos de una carpeta de Drive, con opcion de limitar el
     * resultado a imagenes.
     *
     * @param idCarpetaDrive id de la carpeta en Drive
     * @param soloImagenes   {@code true} para devolver solo archivos de imagen
     * @return lista de evidencias encontradas
     */
    public static List<Evidencia> listarArchivosDeCarpeta(String idCarpetaDrive, boolean soloImagenes) {
        List<Evidencia> lista = new java.util.ArrayList<>();
        if (!estaConectado() || idCarpetaDrive == null) {
            return lista;
        }
        try {
            final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
            Drive service = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                    .setApplicationName(APPLICATION_NAME)
                    .build();

            String query = "'" + idCarpetaDrive + "' in parents and trashed = false";
            com.google.api.services.drive.model.FileList resultado = service.files().list()
                    .setQ(query)
                    .setSpaces("drive")
                    .setFields("files(id, name, mimeType)")
                    .execute();

            List<com.google.api.services.drive.model.File> archivos = resultado.getFiles();
            if (archivos != null) {
                for (com.google.api.services.drive.model.File archivo : archivos) {
                    if (archivo.getMimeType() != null
                            && archivo.getMimeType().startsWith("application/vnd.google-apps.")) {
                        continue;
                    }
                    if (soloImagenes && !esImagen(archivo)) {
                        continue;
                    }
                    Evidencia e = new Evidencia();
                    e.setId_google_drive(archivo.getId());
                    e.setNombre_archivo(archivo.getName());
                    lista.add(e);
                }
            }
            
            
            
        } catch (Exception e) {
            System.out.println("❌ Ocurrió un error al listar los archivos de la carpeta:");
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Determina si un archivo de Drive es una imagen, por su MIME o por la
     * extension de su nombre.
     *
     * @param archivo archivo de Drive a evaluar
     * @return {@code true} si el archivo es una imagen
     */
    private static boolean esImagen(com.google.api.services.drive.model.File archivo) {
        String mime = archivo.getMimeType();
        if (mime != null && mime.startsWith("image/")) {
            return true;
        }
        String nombre = archivo.getName() != null ? archivo.getName().toLowerCase() : "";
        return nombre.endsWith(".jpg") || nombre.endsWith(".jpeg") || nombre.endsWith(".png")
                || nombre.endsWith(".gif") || nombre.endsWith(".webp") || nombre.endsWith(".bmp");
    }

    /**
     * Sube una imagen local a una carpeta de Google Drive.
     *
     * @param rutaLocalImagen ruta de la imagen en el equipo
     * @param idCarpetaDrive  id de la carpeta destino en Drive
     * @return id del archivo creado en Drive, o {@code null} si fallo
     */
    public static String subirImagenACarpeta(String rutaLocalImagen, String idCarpetaDrive) {
        if (!estaConectado()) {
            return null;
        }
        try {
            final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
            Drive service = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                    .setApplicationName(APPLICATION_NAME)
                    .build();

            java.io.File fileToUpload = new java.io.File(rutaLocalImagen);
            if (!fileToUpload.exists()) {
                System.out.println("❌ Error: El archivo local a subir no existe: " + rutaLocalImagen);
                return null;
            }

            File fileMetadata = new File();
            fileMetadata.setName(fileToUpload.getName());
            if (idCarpetaDrive != null) {
                fileMetadata.setParents(Collections.singletonList(idCarpetaDrive));
            }

            FileContent mediaContent = new FileContent("image/jpeg", fileToUpload);

            File uploadedFile = service.files().create(fileMetadata, mediaContent)
                    .setFields("id")
                    .execute();
            System.out.println("✅ Imagen subida a Drive con ID: " + uploadedFile.getId());
            return uploadedFile.getId();
        } catch (Exception e) {
            System.out.println("❌ Ocurrió un error al subir la imagen a Google Drive:");
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Sube un archivo local a una carpeta de Drive. Si ya existe un archivo con
     * el mismo nombre en Drive, actualiza su contenido en lugar de duplicarlo.
     *
     * @param rutaArchivoLocal ruta del archivo local
     * @param ruta             id de la carpeta destino en Drive
     * @return {@code true} si la subida se completo correctamente
     */
    public static boolean subirArchivo(String rutaArchivoLocal,String ruta) {
        if (!estaConectado()) {
            System.out.println("❌ Error: no hay ninguna cuenta de Google Drive vinculada.");
            return false;
        }

        if (ruta == null || ruta.isBlank()) {
            System.out.println("❌ Error: no se pudo determinar la carpeta de destino en Drive. "
                    + "Se cancela la subida de: " + rutaArchivoLocal);
            return false;
        }

        try {
            final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
            Drive service = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                    .setApplicationName(APPLICATION_NAME)
                    .build();

            java.io.File fileToUpload = new java.io.File(rutaArchivoLocal);
            if (!fileToUpload.exists()) {
                System.out.println("❌ Error: El archivo local a subir no existe: " + rutaArchivoLocal);
                return false;
            }

            String nombreArchivo = fileToUpload.getName();

            String fileId = null;
            try {
                Drive.Files.List request = service.files().list()
                        // linea anterior .setQ("name = '" + nombreArchivo + "' and trashed = false")
                        .setQ("name = '" + nombreArchivo + "' and trashed = false")
                        //.setQ("name = '" + nombreArchivo + "' and '" + ruta + "' in parents and trashed = false")
                        .setSpaces("drive")
                        .setFields("files(id, name)");
                com.google.api.services.drive.model.FileList files = request.execute();
                if (files.getFiles() != null && !files.getFiles().isEmpty()) {
                    fileId = files.getFiles().get(0).getId();
                }
            } catch (Exception e) {
                System.out.println("⚠️ Advertencia: No se pudo verificar si el archivo ya existe en Google Drive.");
            }

            File fileMetadata = new File();
            fileMetadata.setName(nombreArchivo);
            fileMetadata.setParents(Collections.singletonList(ruta));
            
            FileContent mediaContent = new FileContent("application/x-sqlite3", fileToUpload);

            File uploadedFile;
            if (fileId != null) {
                System.out.println("Actualizando archivo existente en Google Drive con ID: " + fileId + "...");
                uploadedFile = service.files().update(fileId, null, mediaContent)
                        .setFields("id")
                        .execute();
                System.out.println("✅ ¡Respaldo actualizado con éxito! ID en Drive: " + uploadedFile.getId());
            } else {
                System.out.println("Subiendo nuevo archivo a Google Drive...");
                uploadedFile = service.files().create(fileMetadata, mediaContent)
                        .setFields("id")
                        .execute();
                System.out.println("✅ ¡Respaldo completado con éxito! ID en Drive: " + uploadedFile.getId());
            }

        } catch (Exception e) {
            System.out.println("❌ Ocurrió un error al interactuar con Google Drive:");
            e.printStackTrace();
            return false;
        }
        return true;
    }

    /**
     * Indica si hay una cuenta de Google vinculada, comprobando que exista la
     * carpeta de tokens con contenido.
     *
     * @return {@code true} si hay credenciales guardadas
     */
    public static boolean estaConectado() {
        java.io.File carpetaTokens = UtilidadesRutas.directorioTokens();
        return carpetaTokens.exists() && carpetaTokens.isDirectory() && carpetaTokens.list().length > 0;
    }

    /**
     * Elimina los tokens guardados y la carpeta de credenciales, cerrando la
     * sesion de Google de la aplicacion.
     *
     * @return {@code true} si la carpeta de tokens se elimino correctamente
     */
    public static boolean desconectar() {
        java.io.File carpetaTokens = UtilidadesRutas.directorioTokens();
        if (carpetaTokens.exists()) {
            java.io.File[] archivos = carpetaTokens.listFiles();
            if (archivos != null) {
                for (java.io.File f : archivos) {
                    f.delete();
                }
            }
            return carpetaTokens.delete(); 
        }
        return false;
    }

    /**
     * Desconecta la cuenta actual y guia al usuario para vincular una nueva,
     * comprobando al final que el acceso a Drive quede operativo.
     *
     * @return {@code true} si la nueva cuenta quedo vinculada
     */
    public static boolean vincularNuevaCuenta() {
        desconectar();
        try {
            String idCarpeta = obtenerIdCarpetaBaseDatos();
            return estaConectado() && idCarpeta != null;
        } catch (Exception e) {
            System.out.println("No se pudo vincular la cuenta de Google:");
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Crea una hoja de calculo en Google Sheets con los datos de una cotizacion,
     * la mueve a la carpeta del trabajo y le aplica el formato visual.
     *
     * @param tituloArchivo nombre de la hoja de calculo
     * @param datosMatriz   filas y columnas con el contenido de la cotizacion
     * @param id_trabajo    id del trabajo al que pertenece la cotizacion
     * @return id de la hoja creada, o {@code null} si fallo
     */
    public static String crearHojaCotizacion(String tituloArchivo, List<List<Object>> datosMatriz, int id_trabajo) {
        try {
            Sheets service = getSheetsService();

            Spreadsheet spreadsheet = new Spreadsheet()
                    .setProperties(new SpreadsheetProperties().setTitle(tituloArchivo));

            Spreadsheet createdSheet = service.spreadsheets().create(spreadsheet).execute();
            String spreadsheetId = createdSheet.getSpreadsheetId();

            try {
                Drive driveService = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                        .setApplicationName(APPLICATION_NAME)
                        .build();
            
                TrabajoDAO trabajoDao = new TrabajoDAO();
                Trabajo trabajo = trabajoDao.obtenerTrabajoIdCarpeta(id_trabajo);
                String id_carpeta = (trabajo != null) ? trabajo.getId_carpeta() : null;
                
            String idCotizacion = buscarOCrearCarpeta(driveService, "Cotizaciones", id_carpeta);
                String idCarpetaDestino = buscarOCrearCarpeta(driveService, "Excel", idCotizacion);
                
            moverDesdeRaiz(driveService,spreadsheetId,idCarpetaDestino);
                
                System.out.println("✅ Hoja de cálculo movida exitosamente a la carpeta 'Excel'.");
            } catch (Exception e) {
                System.out.println("⚠️ Advertencia: No se pudo mover la hoja de cálculo a la carpeta específica.");
                e.printStackTrace(); // Opcional: te ayuda a ver si falla por algún detalle de permisos o red
            }
            
            int sheetId = createdSheet.getSheets().get(0).getProperties().getSheetId();

            ValueRange body = new ValueRange().setValues(datosMatriz);

            service.spreadsheets().values()
                    .update(spreadsheetId, "A1", body)
                    .setValueInputOption("USER_ENTERED")
                    .execute();

            aplicarFormatoCotizacion(service, spreadsheetId, sheetId, datosMatriz);

            System.out.println("✅ Hoja de cotización creada exitosamente. ID: " + spreadsheetId);
            url = "https://docs.google.com/spreadsheets/d/" + spreadsheetId + "/edit";
            
            return spreadsheetId;
        } catch (Exception e) {
            System.out.println("❌ Error al crear la hoja de cotización:");
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Devuelve la URL de la ultima hoja de cotizacion creada en Google Sheets.
     *
     * @return URL de la hoja, o {@code null} si todavia no se creo ninguna
     */
    public static String Obtener_url_google_sheets(){
        return url;
    }
    
    /**
     * Aplica el formato visual a la hoja de cotizacion: titulos, encabezados,
     * bordes, formato de moneda y ancho de columnas.
     *
     * @param service       servicio de Sheets autenticado
     * @param spreadsheetId id de la hoja de calculo
     * @param sheetId       id interno de la pestana
     * @param datosMatriz   datos usados para ubicar las secciones
     * @throws Exception si falla la actualizacion por lotes
     */
    private static void aplicarFormatoCotizacion(
        Sheets service,
        String spreadsheetId,
        int sheetId,
        List<List<Object>> datosMatriz) throws Exception {

        List<Request> requests = new java.util.ArrayList<>();
        
        com.google.api.services.sheets.v4.model.Color bgDarkBlue = new com.google.api.services.sheets.v4.model.Color().setRed(0.12f).setGreen(0.27f).setBlue(0.5f);
        com.google.api.services.sheets.v4.model.Color bgLightBlue = new com.google.api.services.sheets.v4.model.Color().setRed(0.85f).setGreen(0.9f).setBlue(0.95f);
        com.google.api.services.sheets.v4.model.Color textWhite = new com.google.api.services.sheets.v4.model.Color().setRed(1.0f).setGreen(1.0f).setBlue(1.0f);
        
        // 1. Unir A1:D1 (COTIZACIÓN) y aplicar formato (ajustado hasta la columna D que es índice 3, o E índice 4. Como la tabla máxima tiene 4 columnas A-D, pongamos hasta índice 4)
        requests.add(new Request()
                .setMergeCells(new com.google.api.services.sheets.v4.model.MergeCellsRequest()
                        .setRange(new GridRange()
                                .setSheetId(sheetId)
                                .setStartRowIndex(0)
                                .setEndRowIndex(1)
                                .setStartColumnIndex(0)
                                .setEndColumnIndex(4))
                        .setMergeType("MERGE_ALL")));

        requests.add(new Request()
                .setRepeatCell(new RepeatCellRequest()
                        .setRange(new GridRange()
                                .setSheetId(sheetId)
                                .setStartRowIndex(0)
                                .setEndRowIndex(1)
                                .setStartColumnIndex(0)
                                .setEndColumnIndex(4))
                        .setCell(new CellData()
                                .setUserEnteredFormat(new CellFormat()
                                        .setBackgroundColor(bgDarkBlue)
                                        .setTextFormat(new TextFormat()
                                                .setForegroundColor(textWhite)
                                                .setBold(true)
                                                .setFontSize(16))
                                        .setHorizontalAlignment("CENTER")
                                        .setVerticalAlignment("MIDDLE")))
                        .setFields("userEnteredFormat(backgroundColor,textFormat,horizontalAlignment,verticalAlignment)")));

        // 2. Metadatos (Folio, Fecha, Cliente, Estado) en negritas (A2:D4)
        requests.add(new Request()
                .setRepeatCell(new RepeatCellRequest()
                        .setRange(new GridRange()
                                .setSheetId(sheetId)
                                .setStartRowIndex(1)
                                .setEndRowIndex(4)
                                .setStartColumnIndex(0)
                                .setEndColumnIndex(4))
                        .setCell(new CellData()
                                .setUserEnteredFormat(new CellFormat()
                                        .setTextFormat(new TextFormat().setBold(true))))
                        .setFields("userEnteredFormat.textFormat.bold")));

        int filaMateriales = 6;
        for (int i = 0; i < datosMatriz.size(); i++) {
            if (!datosMatriz.get(i).isEmpty()
                    && "Nombre del material".equals(datosMatriz.get(i).get(0))) {
                filaMateriales = i;
                break;
            }
        }
        
        int filaTotales = datosMatriz.size() - 2;

        Border bordeSolido = new Border().setStyle("SOLID").setWidth(1);
        Borders bordesCompletos = new Borders()
                .setTop(bordeSolido).setBottom(bordeSolido)
                .setLeft(bordeSolido).setRight(bordeSolido);

        // 3. Encabezado "CONCEPTOS" (fila 5 -> índice 4)
        requests.add(new Request()
                .setMergeCells(new com.google.api.services.sheets.v4.model.MergeCellsRequest()
                        .setRange(new GridRange()
                                .setSheetId(sheetId)
                                .setStartRowIndex(4)
                                .setEndRowIndex(5)
                                .setStartColumnIndex(0)
                                .setEndColumnIndex(2))
                        .setMergeType("MERGE_ALL")));
                        
        requests.add(new Request()
                .setRepeatCell(new RepeatCellRequest()
                        .setRange(new GridRange()
                                .setSheetId(sheetId)
                                .setStartRowIndex(4)
                                .setEndRowIndex(5)
                                .setStartColumnIndex(0)
                                .setEndColumnIndex(2))
                        .setCell(new CellData()
                                .setUserEnteredFormat(new CellFormat()
                                        .setBackgroundColor(bgDarkBlue)
                                        .setTextFormat(new TextFormat().setForegroundColor(textWhite).setBold(true))
                                        .setHorizontalAlignment("CENTER")))
                        .setFields("userEnteredFormat(backgroundColor,textFormat,horizontalAlignment)")));

        // 4. Encabezado de la tabla Conceptos (fila 6 -> índice 5)
        requests.add(new Request()
                .setRepeatCell(new RepeatCellRequest()
                        .setRange(new GridRange()
                                .setSheetId(sheetId)
                                .setStartRowIndex(5)
                                .setEndRowIndex(6)
                                .setStartColumnIndex(0)
                                .setEndColumnIndex(2))
                        .setCell(new CellData()
                                .setUserEnteredFormat(new CellFormat()
                                        .setBackgroundColor(bgLightBlue)
                                        .setTextFormat(new TextFormat().setBold(true))
                                        .setHorizontalAlignment("CENTER")
                                        .setBorders(bordesCompletos)))
                        .setFields("userEnteredFormat(backgroundColor,textFormat,horizontalAlignment,borders)")));

        // 5. Bordes para datos de Conceptos
        if (filaMateriales - 1 > 6) {
            requests.add(new Request()
                    .setRepeatCell(new RepeatCellRequest()
                            .setRange(new GridRange()
                                    .setSheetId(sheetId)
                                    .setStartRowIndex(6)
                                    .setEndRowIndex(filaMateriales - 1)
                                    .setStartColumnIndex(0)
                                    .setEndColumnIndex(2))
                            .setCell(new CellData()
                                    .setUserEnteredFormat(new CellFormat().setBorders(bordesCompletos)))
                            .setFields("userEnteredFormat.borders")));
        }

        // 6. Encabezado de la tabla Materiales (filaMateriales)
        requests.add(new Request()
                .setRepeatCell(new RepeatCellRequest()
                        .setRange(new GridRange()
                                .setSheetId(sheetId)
                                .setStartRowIndex(filaMateriales)
                                .setEndRowIndex(filaMateriales + 1)
                                .setStartColumnIndex(0)
                                .setEndColumnIndex(4))
                        .setCell(new CellData()
                                .setUserEnteredFormat(new CellFormat()
                                        .setBackgroundColor(bgLightBlue)
                                        .setTextFormat(new TextFormat().setBold(true))
                                        .setHorizontalAlignment("CENTER")
                                        .setBorders(bordesCompletos)))
                        .setFields("userEnteredFormat(backgroundColor,textFormat,horizontalAlignment,borders)")));

        // 7. Bordes para datos de Materiales
        if (filaTotales - 1 > filaMateriales + 1) {
            requests.add(new Request()
                    .setRepeatCell(new RepeatCellRequest()
                            .setRange(new GridRange()
                                    .setSheetId(sheetId)
                                    .setStartRowIndex(filaMateriales + 1)
                                    .setEndRowIndex(filaTotales - 1)
                                    .setStartColumnIndex(0)
                                    .setEndColumnIndex(4))
                            .setCell(new CellData()
                                    .setUserEnteredFormat(new CellFormat().setBorders(bordesCompletos)))
                            .setFields("userEnteredFormat.borders")));
        }

        // 8. Encabezados de Totales (filaTotales)
        requests.add(new Request()
                .setRepeatCell(new RepeatCellRequest()
                        .setRange(new GridRange()
                                .setSheetId(sheetId)
                                .setStartRowIndex(filaTotales)
                                .setEndRowIndex(filaTotales + 1)
                                .setStartColumnIndex(0)
                                .setEndColumnIndex(3))
                        .setCell(new CellData()
                                .setUserEnteredFormat(new CellFormat()
                                        .setBackgroundColor(bgDarkBlue)
                                        .setTextFormat(new TextFormat().setForegroundColor(textWhite).setBold(true))
                                        .setHorizontalAlignment("CENTER")
                                        .setBorders(bordesCompletos)))
                        .setFields("userEnteredFormat(backgroundColor,textFormat,horizontalAlignment,borders)")));

        // 9. Valores de Totales (filaTotales + 1)
        requests.add(new Request()
                .setRepeatCell(new RepeatCellRequest()
                        .setRange(new GridRange()
                                .setSheetId(sheetId)
                                .setStartRowIndex(filaTotales + 1)
                                .setEndRowIndex(filaTotales + 2)
                                .setStartColumnIndex(0)
                                .setEndColumnIndex(3))
                        .setCell(new CellData()
                                .setUserEnteredFormat(new CellFormat()
                                        .setBorders(bordesCompletos)
                                        .setTextFormat(new TextFormat().setBold(true))))
                        .setFields("userEnteredFormat(borders,textFormat)")));

        // 10. Formato de Moneda
        NumberFormat formatoMoneda = new NumberFormat()
                .setType("NUMBER")
                .setPattern("$#,##0.00");

        // Moneda para precios en Conceptos
        if (filaMateriales - 1 > 6) {
            requests.add(new Request()
                    .setRepeatCell(new RepeatCellRequest()
                            .setRange(new GridRange()
                                    .setSheetId(sheetId)
                                    .setStartRowIndex(6)
                                    .setEndRowIndex(filaMateriales - 1)
                                    .setStartColumnIndex(1)
                                    .setEndColumnIndex(2))
                            .setCell(new CellData()
                                    .setUserEnteredFormat(new CellFormat().setNumberFormat(formatoMoneda)))
                            .setFields("userEnteredFormat.numberFormat")));
        }
        
        // Moneda para precio unitario y total en Materiales
        if (filaTotales - 1 > filaMateriales + 1) {
            requests.add(new Request()
                    .setRepeatCell(new RepeatCellRequest()
                            .setRange(new GridRange()
                                    .setSheetId(sheetId)
                                    .setStartRowIndex(filaMateriales + 1)
                                    .setEndRowIndex(filaTotales - 1)
                                    .setStartColumnIndex(1)
                                    .setEndColumnIndex(2))
                            .setCell(new CellData()
                                    .setUserEnteredFormat(new CellFormat().setNumberFormat(formatoMoneda)))
                            .setFields("userEnteredFormat.numberFormat")));
                            
            requests.add(new Request()
                    .setRepeatCell(new RepeatCellRequest()
                            .setRange(new GridRange()
                                    .setSheetId(sheetId)
                                    .setStartRowIndex(filaMateriales + 1)
                                    .setEndRowIndex(filaTotales - 1)
                                    .setStartColumnIndex(3)
                                    .setEndColumnIndex(4))
                            .setCell(new CellData()
                                    .setUserEnteredFormat(new CellFormat().setNumberFormat(formatoMoneda)))
                            .setFields("userEnteredFormat.numberFormat")));
        }

        // Moneda para Totales (IVA, Subtotal, Total)
        requests.add(new Request()
                .setRepeatCell(new RepeatCellRequest()
                        .setRange(new GridRange()
                                .setSheetId(sheetId)
                                .setStartRowIndex(filaTotales + 1)
                                .setEndRowIndex(filaTotales + 2)
                                .setStartColumnIndex(0)
                                .setEndColumnIndex(3))
                        .setCell(new CellData()
                                .setUserEnteredFormat(new CellFormat().setNumberFormat(formatoMoneda)))
                        .setFields("userEnteredFormat.numberFormat")));

        // 11. Ajuste del ancho de las columnas
        requests.add(new Request()
                .setUpdateDimensionProperties(
                        new UpdateDimensionPropertiesRequest()
                                .setRange(new DimensionRange()
                                        .setSheetId(sheetId)
                                        .setDimension("COLUMNS")
                                        .setStartIndex(0)
                                        .setEndIndex(1))
                                .setProperties(new DimensionProperties()
                                        .setPixelSize(350))
                                .setFields("pixelSize")));

        requests.add(new Request()
                .setUpdateDimensionProperties(
                        new UpdateDimensionPropertiesRequest()
                                .setRange(new DimensionRange()
                                        .setSheetId(sheetId)
                                        .setDimension("COLUMNS")
                                        .setStartIndex(1)
                                        .setEndIndex(2))
                                .setProperties(new DimensionProperties()
                                        .setPixelSize(130))
                                .setFields("pixelSize")));

        requests.add(new Request()
                .setUpdateDimensionProperties(
                        new UpdateDimensionPropertiesRequest()
                                .setRange(new DimensionRange()
                                        .setSheetId(sheetId)
                                        .setDimension("COLUMNS")
                                        .setStartIndex(2)
                                        .setEndIndex(3))
                                .setProperties(new DimensionProperties()
                                        .setPixelSize(100))
                                .setFields("pixelSize")));

        requests.add(new Request()
                .setUpdateDimensionProperties(
                        new UpdateDimensionPropertiesRequest()
                                .setRange(new DimensionRange()
                                        .setSheetId(sheetId)
                                        .setDimension("COLUMNS")
                                        .setStartIndex(3)
                                        .setEndIndex(4))
                                .setProperties(new DimensionProperties()
                                        .setPixelSize(130))
                                .setFields("pixelSize")));

        BatchUpdateSpreadsheetRequest batchRequest =
                new BatchUpdateSpreadsheetRequest()
                        .setRequests(requests);

        service.spreadsheets()
                .batchUpdate(spreadsheetId, batchRequest)
                .execute();
    }
    
    /**
     * Busca una carpeta de Drive por nombre dentro de un padre.
     *
     * @param driveService  servicio de Drive autenticado
     * @param nombreCarpeta nombre de la carpeta a buscar
     * @param parentId      id de la carpeta padre; si es {@code null} se busca
     *                      en la raiz de Drive
     * @return id de la carpeta encontrada, o {@code null} si no existe
     * @throws IOException si falla la consulta a Drive
     */
    public static String buscarCarpeta(Drive driveService, String nombreCarpeta, String parentId) throws IOException {
        String query = "mimeType = 'application/vnd.google-apps.folder' and name = '" + nombreCarpeta + "' and trashed = false";
        
        if (parentId != null) {
            query += " and '" + parentId + "' in parents";
        } else {
            query += " and 'root' in parents";
        }

        com.google.api.services.drive.model.FileList resultado = driveService.files().list()
                .setQ(query)
                .setSpaces("drive")
                .setFields("files(id, name)")
                .execute();

        if (resultado.getFiles() != null && !resultado.getFiles().isEmpty()) {
            return resultado.getFiles().get(0).getId();
        }
        return null;
    }

    /**
     * Busca una carpeta de Drive por nombre y, si no existe, la crea.
     *
     * @param driveService  servicio de Drive autenticado
     * @param nombreCarpeta nombre de la carpeta
     * @param parentId      id de la carpeta padre; si es {@code null} se usa la
     *                      raiz de Drive
     * @return id de la carpeta encontrada o creada
     * @throws IOException si falla la consulta o la creacion en Drive
     */
    public static String buscarOCrearCarpeta(Drive driveService, String nombreCarpeta, String parentId) throws IOException {
        String existente = buscarCarpeta(driveService, nombreCarpeta, parentId);
        if (existente != null) {
            return existente;
        }

        File fileMetadata = new File();
        fileMetadata.setName(nombreCarpeta);
        fileMetadata.setMimeType("application/vnd.google-apps.folder");

        if (parentId != null) {
            fileMetadata.setParents(Collections.singletonList(parentId));
        }

        File carpetaCreada = driveService.files().create(fileMetadata)
                .setFields("id")
                .execute();

        return carpetaCreada.getId();
    }

    /**
     * Crea la estructura de carpetas de un trabajo en Drive: la carpeta
     * maestra "Trabajos", la carpeta especifica del trabajo y sus subcarpetas
     * "Evidencias" y "Cotizaciones".
     *
     * @param nombreTrabajo nombre de la carpeta del trabajo
     * @return id de la carpeta del trabajo, o {@code null} si fallo
     */
    public static String crearCarpetaTrabajo(String nombreTrabajo) {
    try {
        final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
        Drive service = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                .setApplicationName(APPLICATION_NAME)
                .build();

        // 1. Busca o crea la carpeta maestra "Trabajos" en la raíz de Drive
        String idTrabajos = buscarOCrearCarpeta(service, "Trabajos", null);

        // 2. Busca o crea la carpeta específica de este trabajo (Ej: Trabajo_142_Cliente_2026-08-19)
        String idTrabajoEspecifico = buscarOCrearCarpeta(service, nombreTrabajo, idTrabajos);

        // 3. (Opcional pero recomendado) Deja lista la carpeta general de "Evidencias" vacía
        buscarOCrearCarpeta(service, "Evidencias", idTrabajoEspecifico);
         buscarOCrearCarpeta(service, "Cotizaciones", idTrabajoEspecifico);
        
        // ¡Listo! Ya no creamos la carpeta con la fecha.
        // Retornamos el ID de la carpeta principal del trabajo para que lo guardes en tu Base de Datos
        return idTrabajoEspecifico;

    } catch (Exception e) {
        e.printStackTrace();
        return null;
    }
}

    /**
     * Limpia las carpetas de trabajo que ya no tienen un trabajo en la base de
     * datos.
     *
     * <p>Solo mira las carpetas hijas de {@code Trabajos} cuyo nombre empieza
     * por {@code Trabajo_}. Nunca toca la carpeta raiz {@code Trabajos}, ni las
     * carpetas globales {@code Cotizaciones} o {@code Base de datos}, ni
     * archivos sueltos.</p>
     *
     * <p>Se ejecuta fuera del hilo de Swing, desde {@link EjecutorGoogle}.</p>
     *
     * @return arreglo de dos posiciones: {eliminadas, fallidas}
     */
    public static int[] limpiarCarpetasTrabajoHuerfanas() {
        TrabajoDAO dao = new TrabajoDAO();

        // Sin datos confiables de la base no se borra nada en Drive: un fallo
        // de conexion devuelve null y no debe confundirse con "no hay trabajos".
        Set<Integer> idsTrabajo = dao.obtenerIdsTrabajo();
        if (idsTrabajo == null || idsTrabajo.isEmpty()) {
            return new int[]{0, 0};
        }

        return limpiarCarpetasTrabajoHuerfanas(
                dao.obtenerIdsCarpetas(),
                dao.obtenerNombresCarpetasEsperadas(),
                idsTrabajo);
    }

    /**
     * Version que recibe los datos validos ya consultados, para poder probarla
     * sin depender de la base de datos.
     *
     * @param idsCarpetaValidos   ids de carpeta referenciados por trabajos
     * @param nombresCarpetaValidos nombres de carpeta esperados
     * @param idsTrabajoValidos   ids de trabajos existentes
     * @return arreglo de dos posiciones: {eliminadas, fallidas}
     */
    public static int[] limpiarCarpetasTrabajoHuerfanas(Set<String> idsCarpetaValidos,
            Set<String> nombresCarpetaValidos, Set<Integer> idsTrabajoValidos) {

        if (!estaConectado()) {
            return new int[]{0, 0};
        }

        int eliminadas = 0;
        int fallidas = 0;

        try {
            final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
            Drive service = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                    .setApplicationName(APPLICATION_NAME)
                    .build();

            String idTrabajos = buscarCarpeta(service, "Trabajos", null);
            if (idTrabajos == null) {
                return new int[]{0, 0};
            }

            String query = "'" + idTrabajos + "' in parents "
                    + "and mimeType = 'application/vnd.google-apps.folder' and trashed = false";

            com.google.api.services.drive.model.FileList resultado = service.files().list()
                    .setQ(query)
                    .setSpaces("drive")
                    .setFields("files(id, name)")
                    .execute();

            List<com.google.api.services.drive.model.File> carpetas = resultado.getFiles();
            if (carpetas == null) {
                return new int[]{0, 0};
            }

            for (com.google.api.services.drive.model.File carpeta : carpetas) {
                String nombre = carpeta.getName();
                String id = carpeta.getId();

                if (nombre == null || !nombre.startsWith("Trabajo_") || id == null) {
                    continue;
                }

                int idTrabajo = extraerIdTrabajoDeCarpeta(nombre);
                if (idTrabajo <= 0) {
                    // Nombre no reconocido: se deja intacto para no borrar una
                    // carpeta creada a mano con un formato distinto.
                    continue;
                }

                boolean valida = (idsCarpetaValidos != null && idsCarpetaValidos.contains(id))
                        || (nombresCarpetaValidos != null && nombresCarpetaValidos.contains(nombre))
                        || (idsTrabajoValidos != null && idsTrabajoValidos.contains(idTrabajo));

                if (valida) {
                    continue;
                }

                try {
                    service.files().delete(id).execute();
                    eliminadas++;
                    System.out.println("🗑️ Carpeta huerfana eliminada de Drive: " + nombre);
                } catch (Exception e) {
                    fallidas++;
                    System.err.println("No se pudo eliminar la carpeta huerfana " + nombre + ": " + e.getMessage());
                }
            }
        } catch (Exception e) {
            fallidas++;
            System.err.println("Error al limpiar las carpetas huerfanas de Drive: " + e.getMessage());
        }

        return new int[]{eliminadas, fallidas};
    }

    /**
     * Extrae el id de trabajo del nombre de una carpeta con el formato
     * {@code Trabajo_<id>_...} o {@code Trabajo_<id>}.
     *
     * @param nombreCarpeta nombre de la carpeta
     * @return id del trabajo, o -1 si el nombre no tiene el formato esperado
     */
    private static int extraerIdTrabajoDeCarpeta(String nombreCarpeta) {
        if (nombreCarpeta == null) {
            return -1;
        }
        String[] partes = nombreCarpeta.split("_");
        if (partes.length < 2) {
            return -1;
        }
        try {
            return Integer.parseInt(partes[1]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Obtiene el id de la carpeta "Base de datos" de Drive, creandola si no
     * existe.
     *
     * @return id de la carpeta, o {@code null} si fallo
     */
    public static String obtenerIdCarpetaBaseDatos() {
        try {
            final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
            Drive service = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                    .setApplicationName(APPLICATION_NAME)
                    .build();

            return buscarOCrearCarpeta(service, "Base de datos", null);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Busca o crea la carpeta "Evidencias" dentro de la carpeta de un trabajo.
     * Se expone aqui para que la vista de bitacora deje de armar su propio
     * servicio de Drive duplicado.
     *
     * @param idTrabajoCarpeta carpeta del trabajo en Drive
     * @return id de la carpeta de evidencias, o null si fallo
     */
    public static String obtenerIdCarpetaEvidencias(String idTrabajoCarpeta) {
        return obtenerIdCarpetaEvidencias(idTrabajoCarpeta, true);
    }

    /**
     * Busca la carpeta "Evidencias" dentro de la carpeta de un trabajo y,
     * opcionalmente, la crea si no existe.
     *
     * @param idTrabajoCarpeta carpeta del trabajo en Drive
     * @param crearSiNoExiste  {@code true} para crear la carpeta cuando falte
     * @return id de la carpeta de evidencias, o {@code null} si fallo
     */
    public static String obtenerIdCarpetaEvidencias(String idTrabajoCarpeta, boolean crearSiNoExiste) {
        if (idTrabajoCarpeta == null || idTrabajoCarpeta.isBlank()) {
            return null;
        }
        try {
            final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
            Drive service = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                    .setApplicationName(APPLICATION_NAME)
                    .build();

            return crearSiNoExiste
                    ? buscarOCrearCarpeta(service, "Evidencias", idTrabajoCarpeta)
                    : buscarCarpeta(service, "Evidencias", idTrabajoCarpeta);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Crea en Drive las carpetas de los trabajos que quedaron pendientes.
     *
     * Es sincronica a proposito: la ejecuta el hilo de
     * {@link EjecutorGoogle}, no el hilo de eventos de Swing. Antes estaba
     * envuelta en un SwingWorker propio, lo que multiplicaba los hilos y
     * dejaba al usuario esperando sin saber que pasaba. Tampoco muestra
     * dialogos; el llamador decide que informar.
     *
     * @return arreglo de dos posiciones: {sincronizados, fallidos}
     */
    public static int[] sincronizarTrabajosPendientes() {

        if (!estaConectado()) {
            return new int[]{0, 0};
        }

        TrabajoDAO dao = new TrabajoDAO();
        List<Trabajo> listaTrabajos = dao.obtenerTrabajosPendientes();
        int sincronizados = 0;
        int fallidos = 0;

        for (Trabajo trabajo : listaTrabajos) {

            int idTrabajo = trabajo.getId_trabajo();

            String nombreCarpeta = "Trabajo_" + trabajo.getId_trabajo() + "_" + trabajo.getId_cliente() + "_" + trabajo.getFecha_cr();
            String idCarpetaDrive = GoogleServicesProvider.crearCarpetaTrabajo(nombreCarpeta);

            if (idCarpetaDrive != null) {
                dao.actualizarTrabajoIdCarpeta(trabajo.getId_trabajo(), idCarpetaDrive);
                dao.actualizarTrabajoCarpeta(idTrabajo, "Creada");
                sincronizados++;
                System.out.println("Trabajo ID " + trabajo.getId_trabajo() + " creado con su carpeta de Drive sincronizada.");
            } else {
                dao.actualizarTrabajoCarpeta(idTrabajo, "Pendiente");
                fallidos++;
                System.out.println("No se pudo crear la carpeta de Drive del trabajo ID "
                        + trabajo.getId_trabajo() + ". Queda pendiente.");
            }
        }
        return new int[]{sincronizados, fallidos};
    }

    /**
     * Sube a Drive los PDF de una carpeta local.
     *
     * Es sincronica a proposito, la ejecuta el hilo de
     * {@link EjecutorGoogle}. Los dialogos los decide el llamador.
     *
     * @param ruta carpeta local con los PDF
     * @return arreglo de dos posiciones: {subidos, fallidos}
     * @throws Exception si falla la llamada a Drive, para que el ejecutor la
     *                   reciba y el usuario vea la causa real en vez de un
     *                   "no se pudo subir" sin detalle
     */
    public static int[] subirCotizacionesPdf(String ruta) throws Exception {
        if (!estaConectado()) {
            return new int[]{0, 0};
        }

        final HttpTransport HTTP_TRANSPORT = new com.google.api.client.http.javanet.NetHttpTransport();
        Drive service = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                .setApplicationName(APPLICATION_NAME)
                .build();
        String idCotizaciones = buscarOCrearCarpeta(service, "Cotizaciones", null);
        String idCotizaciones_PDF = buscarOCrearCarpeta(service, "PDF", idCotizaciones);

        java.io.File carpeta = new java.io.File(ruta);
        java.io.File[] archivos = carpeta.listFiles();
        int subidos = 0;
        int fallidos = 0;
        if (archivos != null) {
            for (java.io.File f : archivos) {

                // Se usa la ruta que Java ya compuso al listar la carpeta. Antes
                // se concatenaba el nombre sobre la ruta cruda, lo que dependia
                // de que la ruta terminara en separador y hacia fallar la subida.
                if (GoogleServicesProvider.subirArchivo(f.getPath(), idCotizaciones_PDF)) {
                    subidos++;
                } else {
                    fallidos++;
                }
            }
        }

        return new int[]{subidos, fallidos};
    }
    
    
    /**
     * Mueve un archivo de la raiz de Drive a una carpeta destino.
     *
     * @param service        servicio de Drive autenticado
     * @param fileId         id del archivo a mover
     * @param nuevaCarpetaId id de la carpeta destino
     * @throws IOException si falla la actualizacion en Drive
     */
    public static void moverDesdeRaiz(Drive service, String fileId, String nuevaCarpetaId) throws IOException {
        // Usamos "root" para remover el archivo de la raíz de Drive
        Drive.Files.Update update = service.files().update(fileId, null)
                .setAddParents(nuevaCarpetaId)
                .setRemoveParents("root")
                .setFields("id, parents");
            
        update.execute();
    }
    
    /**
     * Descarga todos los archivos de una carpeta de Drive a una carpeta local.
     * Los archivos nativos de Google (Docs, Sheets, Slides) se omiten porque
     * requieren exportacion.
     *
     * @param idCarpetaDrive  id de la carpeta de Drive
     * @param rutaDestinoLocal carpeta local donde se guardaran los archivos
     */
    public static void descargarContenidoCarpeta(String idCarpetaDrive, String rutaDestinoLocal) {
    try {
        // 1. Inicializamos el servicio de Drive
        Drive driveService = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                .setApplicationName(APPLICATION_NAME)
                .build();

        // 2. Creamos la consulta para buscar todos los archivos que estén dentro de esa carpeta y no estén borrados
        String query = "'" + idCarpetaDrive + "' in parents and trashed = false";
        
        com.google.api.services.drive.model.FileList resultado = driveService.files().list()
                .setQ(query)
                .setSpaces("drive")
                .setFields("files(id, name, mimeType)")
                .execute();

        List<com.google.api.services.drive.model.File> archivos = resultado.getFiles();

        if (archivos != null && !archivos.isEmpty()) {
            // Aseguramos que la carpeta local de destino exista
            java.io.File carpetaDestino = new java.io.File(rutaDestinoLocal);
            if (!carpetaDestino.exists()) {
                carpetaDestino.mkdirs();
            }

            System.out.println("📁 Encontrados " + archivos.size() + " archivos. Descargando...");

            for (com.google.api.services.drive.model.File archivo : archivos) {
                String idArchivo = archivo.getId();
                String nombreArchivo = archivo.getName();
                String mimeType = archivo.getMimeType();

                // ⚠️ Nota importante sobre Google Docs / Sheets / Slides:
                // Los archivos nativos de Google (como tus hojas de cálculo creadas con Sheets) 
                // no se pueden descargar directamente con executeMediaAndDownloadTo() a menos que se exporten.
                // Si es un archivo normal (PDF, imagen, etc.), se descarga así:
                
                if (mimeType != null && mimeType.startsWith("application/vnd.google-apps.")) {
                    System.out.println("⚠️ Omitiendo archivo nativo de Google (requiere exportación): " + nombreArchivo);
                    continue; // O puedes manejar una exportación si lo necesitas
                }

                java.io.File archivoLocal = new java.io.File(carpetaDestino, nombreArchivo);
                
                try (java.io.FileOutputStream outputStream = new java.io.FileOutputStream(archivoLocal)) {
                    driveService.files().get(idArchivo).executeMediaAndDownloadTo(outputStream);
                    System.out.println("✅ Descargado: " + nombreArchivo);
                } catch (Exception e) {
                    System.out.println("❌ Error al descargar el archivo individual: " + nombreArchivo);
                }
            }
            System.out.println("🎉 ¡Proceso de descarga de carpeta finalizado!");
        } else {
            System.out.println("📂 La carpeta está vacía o no se encontraron archivos.");
        }

    } catch (Exception e) {
        System.out.println("❌ Ocurrió un error al listar o descargar el contenido de la carpeta:");
        e.printStackTrace();
    }
}
    
    
    /**
     * Baja una evidencia desde Drive si todavia no esta en este equipo.
     *
     * Devuelve si el archivo quedo disponible, en lugar de nada. La vista de
     * bitacora la ejecuta desde el hilo de Google y necesita saber si puede
     * mostrar la imagen o si tiene que avisar que la descarga fallo; antes el
     * fallo se comia por dentro y la vista intentaba pintar un archivo que no
     * existia.
     *
     * @param idDrive          id del archivo en Drive
     * @param rutaLocalDestino ruta donde queda la copia local
     * @return true si el archivo esta disponible en disco
     */
    public static boolean verificarYDescargarEvidencia(String idDrive, String rutaLocalDestino) {
    java.io.File archivoLocal = new java.io.File(rutaLocalDestino);
    
    // Si la imagen NO existe localmente en esta nueva PC, pero tenemos su ID de Drive...
    if (!archivoLocal.exists()) {
        try {
            System.out.println("Imagen no encontrada localmente. Descargándola desde Google Drive...");
            Drive driveService = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                    .setApplicationName(APPLICATION_NAME)
                    .build();
            
            // Creamos las carpetas locales si no existen
            archivoLocal.getParentFile().mkdirs();

            // Descargamos usando el ID de Drive guardado en la base de datos
            try (java.io.FileOutputStream outputStream = new java.io.FileOutputStream(archivoLocal)) {
                driveService.files().get(idDrive).executeMediaAndDownloadTo(outputStream);
            }
            System.out.println("Imagen restaurada con éxito desde la nube.");
            
        } catch (Exception e) {
            System.out.println("No se pudo descargar la imagen desde Drive.");
            e.printStackTrace();

            // Una descarga interrumpida deja un archivo de cero bytes. Si se
            // deja, la proxima visita lo toma por valido y nunca reintenta.
            archivoLocal.delete();
            return false;
        }
    } else {
        // Si ya existe localmente, la carga directo de la PC (¡súper rápido!)
    }

    return archivoLocal.exists() && archivoLocal.length() > 0;
}
    
    /**
     * Elimina los archivos de una carpeta temporal usada durante la seleccion
     * de evidencias.
     *
     * @param rutaTemporal ruta de la carpeta temporal
     */
    public static void limpiarCarpetaTemporal(String rutaTemporal) {
    try {
        java.io.File carpetaTemp = new java.io.File(rutaTemporal);
        if (carpetaTemp.exists()) {
            java.io.File[] archivos = carpetaTemp.listFiles();
            if (archivos != null) {
                for (java.io.File archivo : archivos) {
                    archivo.delete(); // Borra los archivos basura que no se seleccionaron
                }
            }
        }
    } catch (Exception e) {
        e.printStackTrace();
    }
}
    
    /**
     * Copia una evidencia desde la carpeta temporal a la carpeta definitiva
     * del trabajo.
     *
     * @param rutaTemporalOrigen     carpeta temporal de origen
     * @param rutaCarpetaDefinitiva  carpeta definitiva de destino
     * @param nombreArchivo          nombre del archivo a copiar
     */
    public static void guardarEvidenciaSeleccionada(String rutaTemporalOrigen, String rutaCarpetaDefinitiva, String nombreArchivo) {
    try {
        Path origen = Path.of(rutaTemporalOrigen, nombreArchivo);
        Path carpetaDestino = Path.of(rutaCarpetaDefinitiva);
        
        // Creamos la carpeta definitiva del trabajo si no existe
        if (!Files.exists(carpetaDestino)) {
            Files.createDirectories(carpetaDestino);
        }
        
        Path destino = carpetaDestino.resolve(nombreArchivo);
        
        // Copiamos el archivo de la temporal a la definitiva
        Files.copy(origen, destino, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("✅ Evidencia guardada permanentemente en: " + destino.toString());
        
    } catch (Exception e) {
        System.out.println("❌ Error al guardar la evidencia seleccionada:");
        e.printStackTrace();
    }
}

    /**
     * Busca y descarga el respaldo de la base de datos (sistema_EN) desde la
     * carpeta "Base de datos" de Google Drive al destino local indicado.
     * @param rutaDestinoLocal ruta completa donde debe quedar el archivo sistema_EN
     * @return true si el respaldo se descargo correctamente
     */
    public static boolean descargarRespaldoBaseDatos(String rutaDestinoLocal) {
        if (!estaConectado()) {
            System.out.println("No hay cuenta de Google vinculada para descargar el respaldo.");
            return false;
        }
        try {
            Drive driveService = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, getCredentials(HTTP_TRANSPORT))
                    .setApplicationName(APPLICATION_NAME)
                    .build();

            String idCarpeta = obtenerIdCarpetaBaseDatos();
            if (idCarpeta == null) {
                System.out.println("No se pudo localizar la carpeta Base de datos en Drive.");
                return false;
            }

            List<Evidencia> archivos = listarArchivosDeCarpeta(idCarpeta);
            String idRespaldo = null;
            for (Evidencia e : archivos) {
                if ("sistema_EN".equals(e.getNombre_archivo())) {
                    idRespaldo = e.getId_google_drive();
                    break;
                }
            }

            if (idRespaldo == null) {
                System.out.println("No se encontro un respaldo de la base de datos en Drive.");
                return false;
            }

            java.io.File archivoLocal = new java.io.File(rutaDestinoLocal);
            archivoLocal.getParentFile().mkdirs();
            try (java.io.FileOutputStream outputStream = new java.io.FileOutputStream(archivoLocal)) {
                driveService.files().get(idRespaldo).executeMediaAndDownloadTo(outputStream);
            }
            System.out.println("Respaldo de base de datos descargado con exito: " + rutaDestinoLocal);
            return archivoLocal.exists() && archivoLocal.length() > 0;
        } catch (Exception e) {
            System.out.println("Error al descargar el respaldo de la base de datos:");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Envia un correo electronico utilizando la API de Gmail, con tipo,
     * prioridad y adjuntos opcionales.
     *
     * @param destinatario direccion de correo del destinatario
     * @param asunto       asunto del correo
     * @param cuerpo       cuerpo del correo en texto/html
     * @param tipo         tipo de solicitud o mensaje
     * @param prioridad    prioridad del mensaje
     * @param adjuntos     rutas de archivos adjuntos separadas por punto y coma;
     *                     puede ser {@code null} o vacio
     * @return true si se envio correctamente, false en caso contrario
     */
    public static boolean enviarCorreo(String destinatario, String asunto, String cuerpo, String tipo, String prioridad, String adjuntos) {
        try {
            Gmail service = getGmailService();
            
            String boundary = "====Boundary====";
            StringBuilder rawMessage = new StringBuilder();

            rawMessage.append("To: ").append(destinatario).append("\r\n");
            rawMessage.append("Subject: ").append(asunto).append("\r\n");
            rawMessage.append("MIME-Version: 1.0\r\n");
            rawMessage.append("Content-Type: multipart/mixed; boundary=\"").append(boundary).append("\"\r\n\r\n");

            rawMessage.append("--").append(boundary).append("\r\n");
            rawMessage.append("Content-Type: text/html; charset=utf-8\r\n\r\n");
            rawMessage.append("<b>Tipo:</b> ").append(tipo).append("<br>");
            rawMessage.append("<b>Prioridad:</b> ").append(prioridad).append("<br><br>");
            rawMessage.append(cuerpo).append("\r\n\r\n");

            if (adjuntos != null && !adjuntos.trim().isEmpty()) {
                String[] archivosPaths = adjuntos.split(";");
                for (String path : archivosPaths) {
                    java.io.File file = new java.io.File(path.trim());
                    if (file.exists()) {
                        String fileName = file.getName();
                        String mimeType = java.nio.file.Files.probeContentType(file.toPath());
                        if (mimeType == null) mimeType = "application/octet-stream";
                        
                        byte[] fileBytes = java.nio.file.Files.readAllBytes(file.toPath());
                        String encodedFile = java.util.Base64.getMimeEncoder().encodeToString(fileBytes);
                        
                        rawMessage.append("--").append(boundary).append("\r\n");
                        rawMessage.append("Content-Type: ").append(mimeType).append("; name=\"").append(fileName).append("\"\r\n");
                        rawMessage.append("Content-Disposition: attachment; filename=\"").append(fileName).append("\"\r\n");
                        rawMessage.append("Content-Transfer-Encoding: base64\r\n\r\n");
                        rawMessage.append(encodedFile).append("\r\n\r\n");
                    } else {
                        System.out.println("⚠️ Advertencia: El archivo adjunto no existe: " + path);
                    }
                }
            }

            rawMessage.append("--").append(boundary).append("--");
            
            String encodedEmail = java.util.Base64.getUrlEncoder().encodeToString(rawMessage.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            
            Message message = new Message();
            message.setRaw(encodedEmail);
            
            service.users().messages().send("me", message).execute();
            System.out.println("✅ Correo enviado exitosamente a: " + destinatario);
            return true;
        } catch (Exception e) {
            System.out.println("❌ Error al enviar el correo:");
            e.printStackTrace();
            return false;
        }
    }

}