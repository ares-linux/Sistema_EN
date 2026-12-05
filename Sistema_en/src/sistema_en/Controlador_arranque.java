package sistema_en;

import dao.InicializadorBD;
import dao.UsuariosDAO;
import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import sistema_en.Ventanas.dialogos.D_registro_usuario;

/**
 * Orquesta el arranque de la aplicacion: localiza la base de datos, valida su
 * esquema y, si no existe, guia al usuario para restaurarla desde Google
 * Drive, buscarla manualmente o crear una nueva.
 *
 * @author ares
 */
public class Controlador_arranque {

    /**
     * Clase de utilidad: no se instancia.
     */
    private Controlador_arranque() {
    }

    /**
     * Ejecuta la secuencia de arranque. Si la base de datos existe comprueba
     * que sea escribible y que tenga un administrador registrado; si no existe
     * abre el asistente de recuperacion o creacion.
     *
     * @return {@code true} si la aplicacion puede continuar, {@code false} si
     *         el usuario decidio salir o el arranque fallo
     */
    public static boolean iniciar() {
        String ruta = Conexion.rutaArchivoBD();
        System.out.println("[arranque] version=" + Conexion.VERSION_APP + " bd=" + ruta);
        if (new File(ruta).exists()) {
            if (!java.nio.file.Files.isWritable(new File(ruta).toPath())) {
                JOptionPane.showMessageDialog(null,
                        "El archivo de la base de datos no es escribible.\n\n"
                        + "Las consultas funcionarán pero NO podrá guardar cotizaciones ni modificar registros.\n"
                        + "Si restauró la base de datos desde Google Drive, quite el atributo \"Solo lectura\"\n"
                        + "del archivo (clic derecho -> Propiedades) y reinicie el programa.",
                        "Base de datos en solo lectura", JOptionPane.WARNING_MESSAGE);
            }
            InicializadorBD.asegurarEsquema(ruta);
            InicializadorBD.asegurarConfiguraciones(ruta);
            verificarSondaEscritura(ruta);
            if (!new UsuariosDAO().existeAdministrador()) {
                return registrarUsuarioObligatorio();
            }
            return true;
        }

        final boolean[] resultado = new boolean[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                resultado[0] = recuperarYResolver();
            });
        } catch (Exception e) {
            System.err.println("Error al mostrar el asistente de base de datos: " + e.getMessage());
            resultado[0] = false;
        }

        if (resultado[0]) {
            // La base pudo haberse restaurado desde Drive o elegido manualmente:
            // se asegura el esquema y se limpian los registros huerfanos.
            String rutaFinal = Conexion.rutaArchivoBD();
            InicializadorBD.asegurarEsquema(rutaFinal);
            InicializadorBD.asegurarConfiguraciones(rutaFinal);
        }
        return resultado[0];
    }

    /**
     * Comprueba que la base de datos admita escritura ejecutando una tabla
     * temporal de sonda. Si el archivo esta bloqueado por otro proceso avisa
     * al usuario de las posibles causas.
     *
     * @param ruta ruta del archivo de base de datos
     */
    private static void verificarSondaEscritura(String ruta) {
        try (Connection con = Conexion.conectar()) {
            if (con == null) {
                throw new SQLException("conexión nula");
            }
            try (Statement st = con.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS _sonda_escritura (id INTEGER)");
                st.executeUpdate("DELETE FROM _sonda_escritura");
                st.executeUpdate("DROP TABLE IF EXISTS _sonda_escritura");
            }
            System.out.println("[arranque] sondaEscritura=OK");
        } catch (SQLException e) {
            System.err.println("[arranque] sondaEscritura=BLOQUEADA: " + e.getMessage());
            JOptionPane.showMessageDialog(null,
                    "La base de datos está bloqueada por otro proceso.\n\n"
                    + "No podrá guardar cotizaciones ni modificar registros hasta que se libere.\n\n"
                    + "Posibles causas y solución:\n"
                    + "1. Otra instancia del programa abierta: cierre todas (Administrador de tareas)\n"
                    + "   y finalice los procesos javaw.exe / Sistema_en.exe que queden.\n"
                    + "2. Antivirus o Backup de Windows reteniendo el archivo: pauselos o excluya\n"
                    + "   la carpeta " + ruta + " de ellos.\n"
                    + "3. Viendo el archivo en algún visor de bases de datos: ciérrelo.",
                    "Base de datos bloqueada", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Bucle interactivo que permite recuperar la base de datos desde Drive,
     * buscarla manualmente o crear una nueva hasta que el arranque se resuelve
     * o el usuario elige salir.
     *
     * @return {@code true} si quedo disponible una base de datos valida
     */
    private static boolean recuperarYResolver() {
        while (true) {
            if (Conexion.existeBaseDatos()) {
                return true;
            }

            boolean conectado = GoogleServicesProvider.estaConectado();

            if (conectado) {
                if (intentarRestaurarDesdeDrive()) {
                    return true;
                }
            }

            List<String> opciones = new ArrayList<>();
            if (!conectado) {
                opciones.add("Vincular cuenta de Google Drive");
            } else {
                opciones.add("Cambiar de cuenta de Google y reintentar");
            }
            opciones.add("Buscar la base de datos manualmente");
            opciones.add("Usar la ubicación por defecto y crear BD");
            opciones.add("Crear una base de datos nueva");
            opciones.add("Salir del programa");

            String mensaje;
            if (conectado) {
                mensaje = "No se encontro la base de datos en la ubicacion esperada y no se pudo "
                        + "restaurar desde Google Drive.\n\nElija una opcion para continuar:";
            } else {
                mensaje = "No se encontro la base de datos en la ubicacion esperada.\n\n"
                        + "Puede vincular una cuenta de Google Drive para intentar restaurar un respaldo,\n"
                        + "buscar la base de datos manualmente o crear una nueva.\n\nElija una opcion:";
            }

            Object eleccion = JOptionPane.showInputDialog(
                    null,
                    mensaje,
                    "Base de datos no encontrada",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    opciones.toArray(),
                    opciones.get(0));

            if (eleccion == null || "Salir del programa".equals(eleccion)) {
                return false;
            }

            if ("Vincular cuenta de Google Drive".equals(eleccion)
                    || "Cambiar de cuenta de Google y reintentar".equals(eleccion)) {
                vincularCuentaGoogle();
                continue;
            }
            if ("Buscar la base de datos manualmente".equals(eleccion)) {
                if (buscarManual()) {
                    return true;
                }
                continue;
            }
            if ("Usar la ubicación por defecto y crear BD".equals(eleccion)) {
                if (crearEnUbicacionPorDefecto()) {
                    return true;
                }
                continue;
            }
            if ("Crear una base de datos nueva".equals(eleccion)) {
                if (crearBaseDatosNueva()) {
                    return true;
                }
                continue;
            }
        }
    }

    /**
     * Intenta descargar el respaldo de la base de datos desde la carpeta
     * "Base de datos" de Google Drive.
     *
     * @return {@code true} si el respaldo se restauro correctamente
     */
    private static boolean intentarRestaurarDesdeDrive() {
        String ruta = Conexion.rutaArchivoBD();
        JOptionPane.showMessageDialog(null,
                "Intentando restaurar la base de datos desde Google Drive...",
                "Restaurar base de datos",
                JOptionPane.INFORMATION_MESSAGE);
        boolean ok = GoogleServicesProvider.descargarRespaldoBaseDatos(ruta);
        if (ok && Conexion.existeBaseDatos()) {
            JOptionPane.showMessageDialog(null,
                    "La base de datos fue restaurada desde Google Drive.",
                    "Restauración exitosa",
                    JOptionPane.INFORMATION_MESSAGE);
            return true;
        }
        return false;
    }

    /**
     * Guia al usuario para vincular una cuenta de Google Drive desde el
     * asistente de arranque.
     */
    private static void vincularCuentaGoogle() {
        JOptionPane.showMessageDialog(null,
                "Se abrira el navegador para vincular otra cuenta de Google Drive.\n"
                + "Complete la autorizacion en el navegador y vuelva aqui.",
                "Vincular cuenta",
                JOptionPane.INFORMATION_MESSAGE);
        boolean ok = GoogleServicesProvider.vincularNuevaCuenta();
        if (ok) {
            JOptionPane.showMessageDialog(null, "Cuenta de Google vinculada correctamente.",
                    "Cuenta vinculada", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(null, "No se pudo vincular la cuenta de Google. Puede reintentar.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Abre un selector de archivos para que el usuario ubique manualmente la
     * base de datos y guarda la ruta elegida si es valida.
     *
     * @return {@code true} si se selecciono una base de datos valida
     */
    private static boolean buscarManual() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Seleccione la base de datos (sistema_EN)");
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setMultiSelectionEnabled(false);
        int resultado = chooser.showOpenDialog(null);
        if (resultado == JFileChooser.APPROVE_OPTION) {
            File archivo = chooser.getSelectedFile();
            if (archivo.exists() && archivo.isFile() && archivo.length() > 0) {
                Conexion.guardarRutaBD(archivo.getAbsolutePath());
                return true;
            } else {
                JOptionPane.showMessageDialog(null,
                        "El archivo seleccionado no es una base de datos valida.",
                        "Error", JOptionPane.ERROR_MESSAGE);
                return false;
            }
        }
        return false;
    }

    /**
     * Crea una base de datos nueva y vacia en la ubicacion prevista, con
     * confirmacion del usuario, y ofrece subirla a Drive como respaldo.
     *
     * @return {@code true} si la base de datos quedo creada y con usuario
     *         registrado
     */
    private static boolean crearBaseDatosNueva() {
        int confirmar = JOptionPane.showConfirmDialog(null,
                "Se creara una base de datos NUEVA y VACIA en la ubicacion prevista.\n\n"
                + "IMPORTANTE: Esta operacion no recupera datos anteriores.\n"
                + "¿Desea continuar?",
                "Crear base de datos nueva",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirmar != JOptionPane.YES_OPTION) {
            return false;
        }

        String ruta = Conexion.rutaArchivoBD();
        File archivoBD = new File(ruta);
        File directorio = archivoBD.getParentFile();
        if (directorio != null && !directorio.exists()) {
            directorio.mkdirs();
        }

        if (!InicializadorBD.crearBaseDatos(ruta)) {
            JOptionPane.showMessageDialog(null, "No se pudo crear la base de datos.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }

        Conexion.guardarRutaBD(ruta);

        JOptionPane.showMessageDialog(null,
                "Base de datos nueva creada correctamente en:\n" + ruta,
                "Base de datos creada",
                JOptionPane.INFORMATION_MESSAGE);

        if (GoogleServicesProvider.estaConectado()) {
            int subir = JOptionPane.showConfirmDialog(null,
                    "¿Desea subir esta base de datos nueva a Google Drive como respaldo?\n"
                    + "Esto sobreescribira el respaldo existente en Drive.",
                    "Subir respaldo a Drive",
                    JOptionPane.YES_NO_OPTION);
            if (subir == JOptionPane.YES_OPTION) {
                String idCarpeta = GoogleServicesProvider.obtenerIdCarpetaBaseDatos();
                if (GoogleServicesProvider.subirArchivo(ruta, idCarpeta)) {
                    JOptionPane.showMessageDialog(null,
                            "La base de datos nueva se subió a Google Drive como respaldo.",
                            "Respaldo en Drive",
                            JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(null,
                            "No se pudo subir la base de datos a Google Drive.\n"
                            + "La base de datos local se creó correctamente, pero el respaldo en Drive no.\n"
                            + "Podés reintentarlo desde Configuración > Copias de seguridad.",
                            "Respaldo en Drive",
                            JOptionPane.WARNING_MESSAGE);
                }
            }
        }

        return registrarUsuarioObligatorio();
    }

    /**
     * Crea la base de datos en la ubicacion por defecto o reutiliza la que ya
     * exista alli, y ofrece subirla a Drive como respaldo.
     *
     * @return {@code true} si la base de datos quedo lista y con usuario
     *         registrado
     */
    private static boolean crearEnUbicacionPorDefecto() {
        String ruta = Conexion.rutaDefectoBD();
        File archivoBD = new File(ruta);
        File directorio = archivoBD.getParentFile();
        if (directorio != null && !directorio.exists()) {
            directorio.mkdirs();
        }

        if (archivoBD.exists()) {
            JOptionPane.showMessageDialog(null,
                    "Ya existe una base de datos en la ubicación por defecto:\n" + ruta,
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            Conexion.guardarRutaBD(ruta);
            if (!new UsuariosDAO().existeAdministrador()) {
                return registrarUsuarioObligatorio();
            }
            return true;
        }

        if (!InicializadorBD.crearBaseDatos(ruta)) {
            JOptionPane.showMessageDialog(null, "No se pudo crear la base de datos.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }

        Conexion.guardarRutaBD(ruta);

        JOptionPane.showMessageDialog(null,
                "Base de datos nueva creada correctamente en:\n" + ruta,
                "Base de datos creada",
                JOptionPane.INFORMATION_MESSAGE);

        if (GoogleServicesProvider.estaConectado()) {
            int subir = JOptionPane.showConfirmDialog(null,
                    "¿Desea subir esta base de datos nueva a Google Drive como respaldo?\n"
                    + "Esto sobreescribira el respaldo existente en Drive.",
                    "Subir respaldo a Drive",
                    JOptionPane.YES_NO_OPTION);
            if (subir == JOptionPane.YES_OPTION) {
                String idCarpeta = GoogleServicesProvider.obtenerIdCarpetaBaseDatos();
                if (GoogleServicesProvider.subirArchivo(ruta, idCarpeta)) {
                    JOptionPane.showMessageDialog(null,
                            "La base de datos nueva se subió a Google Drive como respaldo.",
                            "Respaldo en Drive",
                            JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(null,
                            "No se pudo subir la base de datos a Google Drive.\n"
                            + "La base de datos local se creó correctamente, pero el respaldo en Drive no.\n"
                            + "Podés reintentarlo desde Configuración > Copias de seguridad.",
                            "Respaldo en Drive",
                            JOptionPane.WARNING_MESSAGE);
                }
            }
        }

        return registrarUsuarioObligatorio();
    }

    /**
     * Insiste con el registro obligatorio de un usuario hasta que se registra
     * uno o el usuario decide no continuar.
     *
     * @return {@code true} si se registro un usuario
     */
    private static boolean registrarUsuarioObligatorio() {
        while (true) {
            D_registro_usuario dlg = new D_registro_usuario(null, true);
            dlg.setVisible(true);

            if (dlg.isRegistrado()) {
                return true;
            }

            int respuesta = JOptionPane.showConfirmDialog(null,
                    "Sin un usuario registrado no podrá iniciar sesión.\n"
                    + "¿Desea intentar registrar un usuario nuevamente?",
                    "Registro de usuario",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (respuesta != JOptionPane.YES_OPTION) {
                return false;
            }
        }
    }
}
