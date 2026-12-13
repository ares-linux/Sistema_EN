package dao;

import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

public class InicializadorBD {

    private static final String DDL_CONFIGURACIONES = "CREATE TABLE IF NOT EXISTS \"Configuraciones\" ("
            + "\"id_configuracion\" INTEGER,"
            + "\"clave\" TEXT,"
            + "\"valor\" TEXT,"
            + "PRIMARY KEY(\"id_configuracion\" AUTOINCREMENT)"
            + ");";

    private static final String DDL_USUARIOS = "CREATE TABLE IF NOT EXISTS \"Usuarios\" ("
            + "\"id_usuarios\" INTEGER,"
            + "\"usuario\" TEXT UNIQUE,"
            + "\"contraseña\" TEXT,"
            + "PRIMARY KEY(\"id_usuarios\" AUTOINCREMENT)"
            + ");";

    private static final String[] DDL = {
        DDL_CONFIGURACIONES,
        DDL_USUARIOS,

        "CREATE TABLE IF NOT EXISTS \"Tipos_herramienta\" ("
        + "\"id_tipo_herramienta\" INTEGER,"
        + "\"nombre\" TEXT,"
        + "PRIMARY KEY(\"id_tipo_herramienta\" AUTOINCREMENT)"
        + ");",

        "CREATE TABLE IF NOT EXISTS \"Herramienta\" ("
        + "\"id_herramienta\" INTEGER,"
        + "\"t_herramienta\" INTEGER,"
        + "\"n_serie\" TEXT,"
        + "\"foto\" TEXT,"
        + "PRIMARY KEY(\"id_herramienta\" AUTOINCREMENT),"
        + "CONSTRAINT \"tipo de herramienta\" FOREIGN KEY(\"t_herramienta\") REFERENCES \"Tipos_herramienta\"(\"id_tipo_herramienta\")"
        + ");",

        "CREATE TABLE IF NOT EXISTS \"Cliente\" ("
        + "\"id_cliente\" INTEGER,"
        + "\"nombre_c\" TEXT,"
        + "\"telefono\" TEXT,"
        + "\"u_modificacion\" TEXT,"
        + "\"fecha_registro\" TEXT,"
        + "PRIMARY KEY(\"id_cliente\" AUTOINCREMENT)"
        + ");",

        "CREATE TABLE IF NOT EXISTS \"Trabajo\" ("
        + "\"id_trabajo\" INTEGER,"
        + "\"direccion\" TEXT,"
        + "\"descripcion\" TEXT,"
        + "\"fecha_cr\" TEXT,"
        + "\"hora_cr\" TEXT,"
        + "\"estado\" TEXT,"
        + "\"id_cliente\" INTEGER,"
        + "\"fecha_inicio\" TEXT,"
        + "\"fecha_fin\" TEXT,"
        + "\"carpeta\" TEXT,"
        + "\"id_carpeta\" TEXT,"
        + "\"id_evento\" TEXT,"
        + "PRIMARY KEY(\"id_trabajo\" AUTOINCREMENT),"
        + "CONSTRAINT \"cliente\" FOREIGN KEY(\"id_cliente\") REFERENCES \"Cliente\"(\"id_cliente\")"
        + ");",

        "CREATE TABLE IF NOT EXISTS \"Trabajador\" ("
        + "\"id_trabajador\" INTEGER,"
        + "\"nombre\" TEXT,"
        + "\"sexo\" TEXT,"
        + "\"foto\" TEXT,"
        + "\"puesto\" TEXT,"
        + "\"f_nac\" TEXT,"
        + "\"curp\" TEXT,"
        + "\"rfc\" TEXT,"
        + "PRIMARY KEY(\"id_trabajador\" AUTOINCREMENT)"
        + ");",

        "CREATE TABLE IF NOT EXISTS \"Cotizacion\" ("
        + "\"id_cotizacion\" INTEGER,"
        + "\"subtotal\" REAL,"
        + "\"iva\" REAL,"
        + "\"total\" REAL,"
        + "\"estado\" TEXT,"
        + "\"id_trabajo\" INTEGER,"
        + "\"tipo\" TEXT,"
        + "\"fecha_creacion\" TEXT,"
        + "\"archivada\" INTEGER DEFAULT 0,"
        + "\"fecha_archivado\" TEXT,"
        + "\"nombre_cliente\" TEXT,"
        + "\"telefono_cliente\" TEXT,"
        + "PRIMARY KEY(\"id_cotizacion\" AUTOINCREMENT),"
        + "CONSTRAINT \"trabajo\" FOREIGN KEY(\"id_trabajo\") REFERENCES \"Trabajo\"(\"id_trabajo\")"
        + ");",

        "CREATE TABLE IF NOT EXISTS \"Detalles_cotizacion\" ("
        + "\"id_detalle\" INTEGER,"
        + "\"id_cotizacion\" INTEGER,"
        + "\"concepto\" TEXT,"
        + "\"n_material\" TEXT,"
        + "\"cantidad\" REAL,"
        + "\"precio_uni\" REAL,"
        + "\"precio\" REAL,"
        + "PRIMARY KEY(\"id_detalle\" AUTOINCREMENT),"
        + "CONSTRAINT \"id_cotizacion\" FOREIGN KEY(\"id_cotizacion\") REFERENCES \"Cotizacion\"(\"id_cotizacion\") ON DELETE CASCADE"
        + ");",

        "CREATE TABLE IF NOT EXISTS \"Pago\" ("
        + "\"id_pago\" INTEGER,"
        + "\"id_trabajo\" INTEGER,"
        + "\"monto\" REAL,"
        + "\"concepto\" TEXT,"
        + "\"fecha_pago\" TEXT,"
        + "PRIMARY KEY(\"id_pago\" AUTOINCREMENT),"
        + "CONSTRAINT \"trabajo\" FOREIGN KEY(\"id_trabajo\") REFERENCES \"Trabajo\"(\"id_trabajo\")"
        + ");",

        "CREATE TABLE IF NOT EXISTS \"Bitacora\" ("
        + "\"id_bitacora\" INTEGER,"
        + "\"fecha\" TEXT,"
        + "\"hora_llegada\" TEXT,"
        + "\"hora_salida\" TEXT,"
        + "\"notas\" TEXT,"
        + "\"id_trabajador\" INTEGER,"
        + "\"id_trabajo\" INTEGER,"
        + "PRIMARY KEY(\"id_bitacora\" AUTOINCREMENT),"
        + "CONSTRAINT \"trabajador\" FOREIGN KEY(\"id_trabajador\") REFERENCES \"Trabajador\"(\"id_trabajador\"),"
        + "CONSTRAINT \"trabajo\" FOREIGN KEY(\"id_trabajo\") REFERENCES \"Trabajo\"(\"id_trabajo\")"
        + ");",

        "CREATE TABLE IF NOT EXISTS \"Evidencia\" ("
        + "\"id_evidencia\" INTEGER,"
        + "\"id_bitacora\" INTEGER,"
        + "\"id_google_drive\" TEXT,"
        + "\"nombre_archivo\" TEXT,"
        + "\"ruta_local\" TEXT,"
        + "PRIMARY KEY(\"id_evidencia\"),"
        + "CONSTRAINT \"bitacora\" FOREIGN KEY(\"id_bitacora\") REFERENCES \"Bitacora\"(\"id_bitacora\")"
        + ");"
    };

    /**
     * Columnas agregadas a "Cotizacion" despues de que la base ya existiera.
     * Todas son nullable o con valor por defecto, para que ALTER TABLE ADD COLUMN
     * sea valido en SQLite y no requiera rellenar datos previos.
     */
    private static final String[][] COLUMNAS_COTIZACION_NUEVAS = {
        {"archivada", "INTEGER DEFAULT 0"},
        {"fecha_archivado", "TEXT"},
        {"nombre_cliente", "TEXT"},
        {"telefono_cliente", "TEXT"}
    };

    /**
     * Columnas agregadas a "Trabajo" despues de que la base ya existiera.
     * Mismo criterio que COLUMNAS_COTIZACION_NUEVAS: nullable o con valor por
     * defecto, para que ALTER TABLE ADD COLUMN sea valido en SQLite. Los
     * trabajos anteriores quedan con id_evento nulo, que es exactamente el
     * estado de "este trabajo todavia no tiene evento en Google Calendar".
     */
    private static final String[][] COLUMNAS_TRABAJO_NUEVAS = {
        {"id_evento", "TEXT"}
    };

    private static final String[][] CONFIGURACIONES_DEFAULT = {
        {"tema", "Claro"},
        {"sonido_error", "false"},
        {"frecuencia", "diaria"},
        {"preguntar", "true"},
        {"manual", "false"},
        {"cotizaciones", "true"},
        {"ultima_copia", ""},
        {"automaticamente_ce", "true"},
        {"automaticamente_ce_excel", "true"},
        {"automaticamente_eventos", "false"},
        {"hora_defecto_calendar", "09:00"},
        {"recordatorio_informe", "false"},
        {"recordatorio_eventos_30", "false"},
        {"porcentaje_iva", "16"},
        {"intentos_error_sonido", "5"}
    };

    /**
     * Agrega las columnas faltantes de "Cotizacion" a una base ya existente.
     * El DDL usa CREATE TABLE IF NOT EXISTS, que no agrega columnas a una tabla
     * que ya existe, por eso se inspecciona el esquema real con PRAGMA table_info.
     * Es idempotente: solo altera la tabla en la primera pasada.
     */
    private static void asegurarColumnasCotizacion(Connection con) {
        asegurarColumnas(con, "Cotizacion", COLUMNAS_COTIZACION_NUEVAS);
    }

    /**
     * Agrega las columnas faltantes de "Trabajo" a una base ya existente.
     * Mismo motivo y mismo criterio que Cotizacion.
     */
    private static void asegurarColumnasTrabajo(Connection con) {
        asegurarColumnas(con, "Trabajo", COLUMNAS_TRABAJO_NUEVAS);
    }

    /**
     * Aplica todas las migraciones de columnas faltantes.
     *
     * Hay un unico punto de entrada a proposito: las bases nuevas (crearBaseDatos)
     * y las ya existentes (asegurarEsquema) tienen que recibir exactamente las
     * mismas migraciones. Si cada una las listara por su cuenta, agregar una
     * columna nueva seria facil hacerlo solo en una de las dos, y una base recien
     * creada quedaria sin ella sin ningun error visible.
     */
    private static void asegurarMigraciones(Connection con) {
        asegurarColumnasCotizacion(con);
        asegurarColumnasTrabajo(con);
        asegurarIndiceCotizacionAprobada(con);
    }

    /**
     * Crea el indice unico parcial que impide dos cotizaciones aprobadas para el
     * mismo trabajo. Las cotizaciones independientes (id_trabajo NULL) quedan
     * fuera. Si la base ya tuviera duplicados, el indice no se puede crear: se
     * avisa y se deja la validacion de la aplicacion, que bloquea nuevas
     * aprobaciones, para no impedir el arranque del programa.
     */
    private static void asegurarIndiceCotizacionAprobada(Connection con) {
        String sqlDuplicados = "SELECT COUNT(*) FROM ("
                + "SELECT id_trabajo FROM \"Cotizacion\" "
                + "WHERE estado = 'Aprobada' AND id_trabajo IS NOT NULL AND id_trabajo <> 0 "
                + "GROUP BY id_trabajo HAVING COUNT(*) > 1)";
        try (Statement st = con.createStatement();
                ResultSet rs = st.executeQuery(sqlDuplicados)) {
            if (rs.next() && rs.getInt(1) > 0) {
                System.err.println("No se creo el indice ux_cotizacion_aprobada_por_trabajo: "
                        + "hay trabajos con mas de una cotizacion aprobada ("
                        + rs.getInt(1) + "). Corrige esos datos para habilitarlo.");
                return;
            }
        } catch (SQLException e) {
            System.err.println("Error al comprobar cotizaciones aprobadas duplicadas: " + e.getMessage());
            return;
        }

        String sqlIndice = "CREATE UNIQUE INDEX IF NOT EXISTS ux_cotizacion_aprobada_por_trabajo "
                + "ON \"Cotizacion\"(\"id_trabajo\") "
                + "WHERE estado = 'Aprobada' AND id_trabajo IS NOT NULL AND id_trabajo <> 0";
        try (Statement st = con.createStatement()) {
            st.executeUpdate(sqlIndice);
        } catch (SQLException e) {
            System.err.println("Error al crear el indice ux_cotizacion_aprobada_por_trabajo: " + e.getMessage());
        }
    }

    /**
     * Agrega a una tabla las columnas de {@code nuevas} que todavia no existan,
     * segun lo que diga PRAGMA table_info. El nombre de la tabla va entre
     * comillas dobles porque asi lo escribe el resto del DDL de este archivo.
     */
    private static void asegurarColumnas(Connection con, String tabla, String[][] nuevas) {
        Set<String> existentes = new HashSet<>();
        try (Statement st = con.createStatement();
                ResultSet rs = st.executeQuery("PRAGMA table_info(\"" + tabla + "\")")) {
            while (rs.next()) {
                existentes.add(rs.getString("name"));
            }
        } catch (Exception e) {
            System.err.println("Error al inspeccionar las columnas de " + tabla + ": " + e.getMessage());
            return;
        }

        for (String[] columna : nuevas) {
            if (existentes.contains(columna[0])) {
                continue;
            }
            try (Statement st = con.createStatement()) {
                st.executeUpdate("ALTER TABLE \"" + tabla + "\" ADD COLUMN \"" + columna[0] + "\" " + columna[1]);
                System.out.println("Columna agregada a " + tabla + ": " + columna[0]);
            } catch (Exception e) {
                System.err.println("No se pudo agregar la columna " + columna[0] + " a " + tabla + ": " + e.getMessage());
            }
        }
    }

    public static boolean asegurarEsquema(String rutaCompleta) {
        if (rutaCompleta == null || rutaCompleta.isBlank()) {
            return false;
        }
        Connection con = DriverManagerSqliteConectar(rutaCompleta);
        if (con == null) {
            return false;
        }
        try {
            try (Statement st = con.createStatement()) {
                for (String ddl : DDL) {
                    st.executeUpdate(ddl);
                }
            }
            asegurarMigraciones(con);
            try {
                limpiarRegistrosHuerfanos(con);
            } catch (Exception e) {
                System.err.println("No se pudieron limpiar los registros huerfanos: " + e.getMessage());
            }
            return true;
        } catch (Exception e) {
            System.err.println("Error al asegurar el esquema de la base de datos: " + e.getMessage());
            return false;
        } finally {
            try { con.close(); } catch (Exception e) { }
        }
    }

    public static boolean asegurarConfiguraciones(String rutaCompleta) {
        if (rutaCompleta == null || rutaCompleta.isBlank()) {
            return false;
        }
        Connection con = DriverManagerSqliteConectar(rutaCompleta);
        if (con == null) {
            return false;
        }
        try {
            try (Statement st = con.createStatement()) {
                st.executeUpdate(DDL_CONFIGURACIONES);
                st.executeUpdate("DELETE FROM Configuraciones WHERE id_configuracion NOT IN "
                        + "(SELECT MIN(id_configuracion) FROM Configuraciones GROUP BY clave)");
            }

            String directorioBase = Paths.get(rutaCompleta).getParent().toString();
            String carpetaDocumentos = sistema_en.Conexion.rutaCarpetaDocumentosPorDefecto();

            String sqlConfig = "INSERT INTO Configuraciones (clave, valor) "
                    + "SELECT ?, ? WHERE NOT EXISTS (SELECT 1 FROM Configuraciones WHERE clave = ?)";
            try (PreparedStatement ps = con.prepareStatement(sqlConfig)) {
                for (String[] cfg : CONFIGURACIONES_DEFAULT) {
                    ps.setString(1, cfg[0]);
                    ps.setString(2, cfg[1]);
                    ps.setString(3, cfg[0]);
                    ps.addBatch();
                }
                ps.setString(1, "carpeta_ce");
                ps.setString(2, carpetaDocumentos);
                ps.setString(3, "carpeta_ce");
                ps.addBatch();
                ps.setString(1, "base_c");
                ps.setString(2, directorioBase);
                ps.setString(3, "base_c");
                ps.addBatch();
                ps.executeBatch();
            }
            return true;
        } catch (Exception e) {
            System.err.println("Error al asegurar las configuraciones: " + e.getMessage());
            return false;
        } finally {
            if (con != null) {
                try { con.close(); } catch (Exception e) { }
            }
        }
    }

    public static boolean crearBaseDatos(String rutaCompleta) {
        if (rutaCompleta == null || rutaCompleta.isBlank()) {
            return false;
        }
        Connection con = null;
        try {
            con = DriverManagerSqliteConectar(rutaCompleta);
            if (con == null) {
                return false;
            }
            try (Statement st = con.createStatement()) {
                for (String ddl : DDL) {
                    st.executeUpdate(ddl);
                }
            }
            asegurarMigraciones(con);
            try {
                limpiarRegistrosHuerfanos(con);
            } catch (Exception e) {
                System.err.println("No se pudieron limpiar los registros huerfanos: " + e.getMessage());
            }
            return asegurarConfiguraciones(rutaCompleta);
        } catch (Exception e) {
            System.err.println("Error al crear la base de datos: " + e.getMessage());
            return false;
        } finally {
            if (con != null) {
                try { con.close(); } catch (Exception e) { }
            }
        }
    }

    /**
     * Limpia los registros que quedaron apuntando a un padre inexistente.
     *
     * <p>Es idempotente y se ejecuta al asegurar el esquema. No toca clientes,
     * trabajadores ni cotizaciones independientes (con id_trabajo nulo). Se
     * usa una transaccion para que la limpieza sea todo o nada.</p>
     *
     * @param rutaCompleta ruta del archivo SQLite
     * @return conteos en el orden evidencias, detalles, cotizaciones,
     *         bitacoras y pagos; {@code null} si no se pudo ejecutar
     */
    public static int[] limpiarRegistrosHuerfanos(String rutaCompleta) {
        if (rutaCompleta == null || rutaCompleta.isBlank()) {
            return null;
        }
        Connection con = DriverManagerSqliteConectar(rutaCompleta);
        if (con == null) {
            return null;
        }
        try {
            return limpiarRegistrosHuerfanos(con);
        } catch (Exception e) {
            System.err.println("Error al limpiar los registros huerfanos: " + e.getMessage());
            return null;
        } finally {
            try { con.close(); } catch (Exception e) { }
        }
    }

    /**
     * Version interna que reutiliza una conexion ya abierta.
     *
     * @param con conexion a la base de datos
     * @return conteos de filas eliminadas por tabla
     * @throws SQLException si falla algun borrado
     */
    private static int[] limpiarRegistrosHuerfanos(Connection con) throws SQLException {
        int[] conteos = new int[5];
        boolean autoCommitOriginal = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            // Evidencias sin bitacora o ligadas a una bitacora de un trabajo
            // que ya no existe. Se hace antes de borrar las bitacoras.
            conteos[0] = ejecutarDelete(con,
                    "DELETE FROM Evidencia WHERE id_bitacora IS NOT NULL AND NOT EXISTS ("
                    + "SELECT 1 FROM Bitacora b WHERE b.id_bitacora = Evidencia.id_bitacora "
                    + "AND (b.id_trabajo IS NULL OR b.id_trabajo IN (SELECT id_trabajo FROM Trabajo)))");

            // Detalles sin cotizacion o ligados a una cotizacion huerfana.
            // Se hace antes de borrar las cotizaciones.
            conteos[1] = ejecutarDelete(con,
                    "DELETE FROM Detalles_cotizacion WHERE id_cotizacion IS NOT NULL AND NOT EXISTS ("
                    + "SELECT 1 FROM Cotizacion c WHERE c.id_cotizacion = Detalles_cotizacion.id_cotizacion "
                    + "AND (c.id_trabajo IS NULL OR c.id_trabajo IN (SELECT id_trabajo FROM Trabajo)))");

            conteos[2] = ejecutarDelete(con,
                    "DELETE FROM Cotizacion WHERE id_trabajo IS NOT NULL "
                    + "AND id_trabajo NOT IN (SELECT id_trabajo FROM Trabajo)");

            conteos[3] = ejecutarDelete(con,
                    "DELETE FROM Bitacora WHERE id_trabajo IS NOT NULL "
                    + "AND id_trabajo NOT IN (SELECT id_trabajo FROM Trabajo)");

            conteos[4] = ejecutarDelete(con,
                    "DELETE FROM Pago WHERE id_trabajo IS NOT NULL "
                    + "AND id_trabajo NOT IN (SELECT id_trabajo FROM Trabajo)");

            con.commit();

            int total = 0;
            for (int conteo : conteos) {
                total += conteo;
            }
            if (total > 0) {
                System.out.println("[limpieza] registros huerfanos eliminados: "
                        + "evidencias=" + conteos[0]
                        + " detalles=" + conteos[1]
                        + " cotizaciones=" + conteos[2]
                        + " bitacoras=" + conteos[3]
                        + " pagos=" + conteos[4]);
            }
            return conteos;
        } catch (SQLException e) {
            try {
                con.rollback();
            } catch (SQLException ex) {
                System.err.println("Error al revertir la limpieza: " + ex.getMessage());
            }
            throw e;
        } finally {
            try {
                con.setAutoCommit(autoCommitOriginal);
            } catch (SQLException e) {
                System.err.println("Error al restaurar el autocommit: " + e.getMessage());
            }
        }
    }

    private static int ejecutarDelete(Connection con, String sql) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    private static Connection DriverManagerSqliteConectar(String rutaCompleta) {
        try {
            Class.forName("org.sqlite.JDBC");
            return java.sql.DriverManager.getConnection("jdbc:sqlite:" + rutaCompleta + "?busy_timeout=5000");
        } catch (Exception e) {
            System.err.println("Error al conectar para crear BD: " + e.getMessage());
            return null;
        }
    }
}
