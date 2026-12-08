/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import sistema_en.Conexion;
import sistema_en.Objetos.Trabajo;

/**
 *
 * @author aresb
 */
public class TrabajoDAO {
    
    /**
     * Lee una columna que puede no existir todavia en la base, por ejemplo
     * "id_evento" en una base creada antes de la migracion que la agrega.
     *
     * Sin esta tolerancia, un getString sobre una columna ausente lanza
     * SQLException, el obtenerTrabajo entero cae en su catch y devuelve null,
     * y los tres llamadores que usan ese Trabajo se rompen. Aqui la columna
     * ausente vale null, que es su valor legitimo: el trabajo no tiene evento.
     */
    private static String leerColumnaOpcional(ResultSet rs, String nombre) {
        try {
            return rs.getString(nombre);
        } catch (SQLException e) {
            return null;
        }
    }

    public Trabajo obtenerTrabajo(int id_trabajo) {
    String sql = "SELECT * FROM Trabajo WHERE id_trabajo = ?";

    try (Connection con = Conexion.conectar();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setInt(1, id_trabajo);
        try (ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return mapearTrabajo(rs);
            }
        }
    } catch (SQLException e) {
        System.out.println("Error SQL: " + e.getMessage());
    }

    return null;
}

    /**
     * Convierte la fila actual del resultado en un {@link Trabajo}.
     *
     * @param rs resultado posicionado en una fila de la tabla Trabajo
     * @return el trabajo con todos sus campos
     * @throws SQLException si falla la lectura de una columna
     */
    private Trabajo mapearTrabajo(ResultSet rs) throws SQLException {
        Trabajo t = new Trabajo();

        t.setId_trabajo(rs.getInt("id_trabajo"));
        t.setId_cliente(rs.getInt("id_cliente"));
        t.setDireccion(rs.getString("direccion"));
        t.setDescripcion(rs.getString("descripcion"));

        String fecha_cr = rs.getString("fecha_cr");
        String hora_cr = rs.getString("hora_cr");
        String fecha_inicio = rs.getString("fecha_inicio");
        String fecha_fin = rs.getString("fecha_fin");

        if (fecha_cr != null && !fecha_cr.trim().isEmpty()) {
            t.setFecha_cr(LocalDate.parse(fecha_cr));
        }
        if (hora_cr != null && !hora_cr.trim().isEmpty()) {
            t.setHora_cr(LocalTime.parse(hora_cr));
        }
        if (fecha_inicio != null && !fecha_inicio.trim().isEmpty()) {
            t.setFecha_inicio(LocalDate.parse(fecha_inicio));
        }
        if (fecha_fin != null && !fecha_fin.trim().isEmpty()) {
            t.setFecha_fin(LocalDate.parse(fecha_fin));
        }

        t.setEstado(rs.getString("estado"));
        t.setId_evento(leerColumnaOpcional(rs, "id_evento"));
        t.setId_carpeta(leerColumnaOpcional(rs, "id_carpeta"));

        return t;
    }

    /**
     * Devuelve los trabajos que pueden tener un evento de Calendar: los que ya
     * tienen un id de evento o los que tienen fecha de inicio.
     *
     * @return lista de trabajos a revisar por la sincronizacion de Calendar
     */
    public List<Trabajo> obtenerTrabajosParaCalendario() {
        List<Trabajo> lista = new ArrayList<>();
        String sql = "SELECT * FROM Trabajo "
                + "WHERE (id_evento IS NOT NULL AND TRIM(id_evento) <> '') "
                + "OR (fecha_inicio IS NOT NULL AND TRIM(fecha_inicio) <> '') "
                + "ORDER BY id_trabajo";

        try (Connection con = Conexion.conectar()) {
            if (con == null) {
                return lista;
            }
            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearTrabajo(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener los trabajos para Calendar: " + e.getMessage());
        }

        return lista;
    }
    
    public int insertarTrabajo(String direccion, String descripcion, String fecha_cr, String hora_cr, String estado, int idCliente) {
    String sql = "INSERT INTO Trabajo (direccion, descripcion, fecha_cr, hora_cr, estado, id_cliente) VALUES (?, ?, ?, ?, ?, ?)";
    
    // Cambiamos el tipo de retorno a int para que devuelva el ID generado
    try (Connection con = Conexion.conectar();
         PreparedStatement ps = con.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
        
        ps.setString(1, direccion);
        ps.setString(2, descripcion);
        ps.setString(3, fecha_cr);
        ps.setString(4, hora_cr);
        ps.setString(5, estado);
        ps.setInt(6, idCliente); 
        
        int filasAfectadas = ps.executeUpdate();
        
        if (filasAfectadas > 0) {
            // Obtenemos la llave (ID) generada por la base de datos
            try (java.sql.ResultSet generatedKeys = ps.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1); // ¡Aquí está tu ID exacto de la BD!
                }
            }
        }
    } catch (SQLException e) {
        System.err.println("Error al insertar trabajo: " + e.getMessage());
    }
    return -1; // Retorna -1 si hubo algún error
}
    
    public List<String[]> obtenerTrabajosCliente(int id_cliente) {

    List<String[]> lista = new ArrayList<>();

    String sql = "SELECT t.id_trabajo,t.id_cliente, c.nombre_c, c.telefono, t.direccion, t.descripcion, t.fecha_cr, t.hora_cr, t.estado, t.fecha_inicio, t.fecha_fin " +
                     "FROM Trabajo t " +
                     "INNER JOIN Cliente c ON t.id_cliente = c.id_cliente " +
                     "WHERE t.id_cliente = ?" ;

    try (Connection con = Conexion.conectar()) {

        if (con == null) return lista;

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id_cliente);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    String[] fila = new String[11];
                    fila[0] = String.valueOf(rs.getInt("id_trabajo"));
                    fila[1] = String.valueOf(rs.getInt("id_cliente"));
                    fila[2] = rs.getString("nombre_c"); 
                    fila[3] = rs.getString("telefono");
                    fila[4] = rs.getString("direccion");
                    fila[5] = rs.getString("descripcion");
                    fila[6] = rs.getString("fecha_cr");
                    fila[7] = rs.getString("hora_cr");
                    fila[8] = rs.getString("estado");
                    fila[9] = rs.getString("fecha_inicio");
                    fila[10] = rs.getString("fecha_fin");

                    lista.add(fila);
                }
            }

        }
    } catch (SQLException e) {
        System.err.println(e.getMessage());
    }

    return lista;
}
    
    public List<String[]> obtenerTrabajosConClientesCompletado() {
    List<String[]> lista = new ArrayList<>();
    String sql = "SELECT t.id_trabajo, t.id_cliente, c.nombre_c, c.telefono, t.direccion, " +
                "t.descripcion, t.fecha_cr, t.hora_cr, t.estado, t.fecha_inicio, t.fecha_fin " +
                "FROM Trabajo t " +
                "INNER JOIN Cliente c ON t.id_cliente = c.id_cliente " +
                "WHERE t.estado LIKE 'Completado' ";

    Connection con = Conexion.conectar();
    
    if (con == null) {
        System.err.println("No se pudo realizar la consulta porque la conexión es null.");
        return lista;
    }

    try (PreparedStatement ps = con.prepareStatement(sql);
            
            
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            
            String[] fila = new String[11];
            fila[0] = String.valueOf(rs.getInt("id_trabajo"));
            fila[1] = rs.getString("id_cliente");
            fila[2] = rs.getString("nombre_c");
            fila[3] = rs.getString("telefono");
            fila[4] = rs.getString("direccion");
            fila[5] = rs.getString("descripcion");
            fila[6] = rs.getString("fecha_cr");
            fila[7] = rs.getString("hora_cr");
            fila[8] = rs.getString("estado");
            fila[9] = rs.getString("fecha_inicio");
            fila[10] = rs.getString("fecha_fin");
            
            lista.add(fila);
        }


    } catch (SQLException e) {
        System.err.println("Error al obtener los trabajos con clientes: " + e.getMessage());
    } finally {
        try {
            if (con != null && !con.isClosed()) {
                con.close();
            }
        } catch (SQLException ex) {
            System.err.println("Error al cerrar la conexión: " + ex.getMessage());
        }
    }
    return lista;
}
    
    public List<String[]> obtenerTrabajosConClientesProgreso() {
    List<String[]> lista = new ArrayList<>();
    String sql = "SELECT t.id_trabajo, t.id_cliente, c.nombre_c, c.telefono, t.direccion, " +
                "t.descripcion, t.fecha_cr, t.hora_cr, t.estado, t.fecha_inicio, t.fecha_fin " +
                "FROM Trabajo t " +
                "INNER JOIN Cliente c ON t.id_cliente = c.id_cliente " +
                "WHERE t.estado LIKE 'En progreso' ";

    Connection con = Conexion.conectar();
    
    if (con == null) {
        System.err.println("No se pudo realizar la consulta porque la conexión es null.");
        return lista;
    }

    try (PreparedStatement ps = con.prepareStatement(sql);
            
            
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            
            String[] fila = new String[11];
            fila[0] = String.valueOf(rs.getInt("id_trabajo"));
            fila[1] = rs.getString("id_cliente");
            fila[2] = rs.getString("nombre_c");
            fila[3] = rs.getString("telefono");
            fila[4] = rs.getString("direccion");
            fila[5] = rs.getString("descripcion");
            fila[6] = rs.getString("fecha_cr");
            fila[7] = rs.getString("hora_cr");
            fila[8] = rs.getString("estado");
            fila[9] = rs.getString("fecha_inicio");
            fila[10] = rs.getString("fecha_fin");
            
            lista.add(fila);
        }


    } catch (SQLException e) {
        System.err.println("Error al obtener los trabajos con clientes: " + e.getMessage());
    } finally {
        try {
            if (con != null && !con.isClosed()) {
                con.close();
            }
        } catch (SQLException ex) {
            System.err.println("Error al cerrar la conexión: " + ex.getMessage());
        }
    }
    return lista;
}
    
    public List<String[]> obtenerTrabajosConClientesPendiente() {
    List<String[]> lista = new ArrayList<>();
    String sql = "SELECT t.id_trabajo, t.id_cliente, c.nombre_c, c.telefono, t.direccion, " +
                "t.descripcion, t.fecha_cr, t.hora_cr, t.estado, t.fecha_inicio, t.fecha_fin " +
                "FROM Trabajo t " +
                "INNER JOIN Cliente c ON t.id_cliente = c.id_cliente " +
                "WHERE t.estado LIKE 'Pendiente' ";

    Connection con = Conexion.conectar();
    
    if (con == null) {
        System.err.println("No se pudo realizar la consulta porque la conexión es null.");
        return lista;
    }

    try (PreparedStatement ps = con.prepareStatement(sql);
            
            
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            
            String[] fila = new String[11];
            fila[0] = String.valueOf(rs.getInt("id_trabajo"));
            fila[1] = rs.getString("id_cliente");
            fila[2] = rs.getString("nombre_c");
            fila[3] = rs.getString("telefono");
            fila[4] = rs.getString("direccion");
            fila[5] = rs.getString("descripcion");
            fila[6] = rs.getString("fecha_cr");
            fila[7] = rs.getString("hora_cr");
            fila[8] = rs.getString("estado");
            fila[9] = rs.getString("fecha_inicio");
            fila[10] = rs.getString("fecha_fin");
            
            lista.add(fila);
        }


    } catch (SQLException e) {
        System.err.println("Error al obtener los trabajos con clientes: " + e.getMessage());
    } finally {
        try {
            if (con != null && !con.isClosed()) {
                con.close();
            }
        } catch (SQLException ex) {
            System.err.println("Error al cerrar la conexión: " + ex.getMessage());
        }
    }
    return lista;
}
    
    public List<String[]> obtenerTrabajosConClientes() {
    List<String[]> lista = new ArrayList<>();
    String sql = "SELECT t.id_trabajo, t.id_cliente, c.nombre_c, c.telefono, t.direccion, t.descripcion, t.fecha_cr, t.hora_cr, t.estado, t.fecha_inicio, t.fecha_fin " +
                 "FROM Trabajo t " +
                 "INNER JOIN Cliente c ON t.id_cliente = c.id_cliente";

    Connection con = Conexion.conectar();
    
    if (con == null) {
        System.err.println("No se pudo realizar la consulta porque la conexión es null.");
        return lista;
    }

    try (PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            String[] fila = new String[11];
            fila[0] = String.valueOf(rs.getInt("id_trabajo"));
            fila[1] = rs.getString("id_cliente");
            fila[2] = rs.getString("nombre_c");
            fila[3] = rs.getString("telefono");
            fila[4] = rs.getString("direccion");
            fila[5] = rs.getString("descripcion");
            fila[6] = rs.getString("fecha_cr");
            fila[7] = rs.getString("hora_cr");
            fila[8] = rs.getString("estado");
            fila[9] = rs.getString("fecha_inicio");
            fila[10] = rs.getString("fecha_fin");
            
            lista.add(fila);
        }

    } catch (SQLException e) {
        System.err.println("Error al obtener los trabajos con clientes: " + e.getMessage());
    } finally {
        try {
            if (con != null && !con.isClosed()) {
                con.close();
            }
        } catch (SQLException ex) {
            System.err.println("Error al cerrar la conexión: " + ex.getMessage());
        }
    }
    return lista;
}

/**
 * Elimina un trabajo y todos los registros que dependen de el.
 *
 * <p>SQLite no aplica las claves foraneas de forma confiable (vienen
 * desactivadas por defecto y varias relaciones no declaran ON DELETE CASCADE),
 * asi que la cascada se hace de forma explicita dentro de una sola transaccion.
 * Si cualquier borrado falla, se revierte todo para no dejar datos a medias.</p>
 *
 * <p>No se elimina el cliente: puede tener otros trabajos asociados. Las
 * cotizaciones independientes (id_trabajo nulo) tampoco se tocan.</p>
 *
 * @param idTrabajo id del trabajo a eliminar
 * @return {@code true} solo si la fila de Trabajo se borro correctamente
 */
public boolean eliminarTrabajo(int idTrabajo) {
    Connection con = Conexion.conectar();
    if (con == null) {
        System.err.println("No se pudo conectar para eliminar el trabajo " + idTrabajo + ".");
        return false;
    }

    boolean autoCommitOriginal = true;
    try {
        autoCommitOriginal = con.getAutoCommit();
        con.setAutoCommit(false);

        try (PreparedStatement ps = con.prepareStatement(
                "DELETE FROM Evidencia WHERE id_bitacora IN "
                + "(SELECT id_bitacora FROM Bitacora WHERE id_trabajo = ?)")) {
            ps.setInt(1, idTrabajo);
            ps.executeUpdate();
        }

        try (PreparedStatement ps = con.prepareStatement(
                "DELETE FROM Bitacora WHERE id_trabajo = ?")) {
            ps.setInt(1, idTrabajo);
            ps.executeUpdate();
        }

        try (PreparedStatement ps = con.prepareStatement(
                "DELETE FROM Pago WHERE id_trabajo = ?")) {
            ps.setInt(1, idTrabajo);
            ps.executeUpdate();
        }

        try (PreparedStatement ps = con.prepareStatement(
                "DELETE FROM Detalles_cotizacion WHERE id_cotizacion IN "
                + "(SELECT id_cotizacion FROM Cotizacion WHERE id_trabajo = ?)")) {
            ps.setInt(1, idTrabajo);
            ps.executeUpdate();
        }

        try (PreparedStatement ps = con.prepareStatement(
                "DELETE FROM Cotizacion WHERE id_trabajo = ?")) {
            ps.setInt(1, idTrabajo);
            ps.executeUpdate();
        }

        int filas;
        try (PreparedStatement ps = con.prepareStatement(
                "DELETE FROM Trabajo WHERE id_trabajo = ?")) {
            ps.setInt(1, idTrabajo);
            filas = ps.executeUpdate();
        }

        con.commit();
        return filas > 0;

    } catch (SQLException e) {
        try {
            con.rollback();
        } catch (SQLException ex) {
            System.err.println("Error al revertir el borrado del trabajo: " + ex.getMessage());
        }
        System.err.println("Error al eliminar trabajo de la BD: " + e.getMessage());
        return false;
    } finally {
        try {
            con.setAutoCommit(autoCommitOriginal);
        } catch (SQLException e) {
            System.err.println("Error al restaurar el autocommit: " + e.getMessage());
        }
        try {
            con.close();
        } catch (SQLException e) {
            System.err.println("Error al cerrar la conexion: " + e.getMessage());
        }
    }
}

/**
 * Devuelve los ids de carpeta de Drive guardados en los trabajos actuales.
 *
 * @return conjunto de ids de carpeta; vacio si no hay ninguno, {@code null}
 *         si no se pudo consultar la base de datos
 */
public Set<String> obtenerIdsCarpetas() {
    Set<String> ids = new HashSet<>();
    String sql = "SELECT id_carpeta FROM Trabajo "
            + "WHERE id_carpeta IS NOT NULL AND TRIM(id_carpeta) <> ''";

    try (Connection con = Conexion.conectar();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            ids.add(rs.getString("id_carpeta"));
        }
    } catch (SQLException e) {
        System.err.println("Error al obtener las carpetas de los trabajos: " + e.getMessage());
        return null;
    }
    return ids;
}

/**
 * Devuelve los ids de todos los trabajos existentes, para validar la limpieza
 * de carpetas locales y de Drive.
 *
 * @return conjunto de ids de trabajo; vacio si no hay ninguno, {@code null}
 *         si no se pudo consultar la base de datos
 */
public Set<Integer> obtenerIdsTrabajo() {
    Set<Integer> ids = new HashSet<>();
    String sql = "SELECT id_trabajo FROM Trabajo";

    try (Connection con = Conexion.conectar();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            ids.add(rs.getInt("id_trabajo"));
        }
    } catch (SQLException e) {
        System.err.println("Error al obtener los ids de trabajo: " + e.getMessage());
        return null;
    }
    return ids;
}

/**
 * Reconstruye los nombres de carpeta que la aplicacion genera para cada
 * trabajo, con el mismo formato usado al crearlas en Drive.
 *
 * @return conjunto de nombres esperados; vacio si no hay trabajos, {@code null}
 *         si no se pudo consultar la base de datos
 */
public Set<String> obtenerNombresCarpetasEsperadas() {
    Set<String> nombres = new HashSet<>();
    String sql = "SELECT id_trabajo, id_cliente, fecha_cr FROM Trabajo";

    try (Connection con = Conexion.conectar();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            String nombre = "Trabajo_" + rs.getInt("id_trabajo") + "_"
                    + rs.getInt("id_cliente") + "_" + rs.getString("fecha_cr");
            nombres.add(nombre);
        }
    } catch (SQLException e) {
        System.err.println("Error al obtener los nombres de carpetas esperados: " + e.getMessage());
        return null;
    }
    return nombres;
}

public boolean actualizarTrabajoDetalles(int id_trabajo, String estado, String fecha_inicio, String fecha_fin) {
    String sql = "UPDATE Trabajo SET estado = ?, fecha_inicio = ?, fecha_fin = ? WHERE id_trabajo = ?;";
    try (Connection con = Conexion.conectar()) {
        if (con != null) {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, estado);
                ps.setString(2, fecha_inicio);
                ps.setString(3, fecha_fin);
                ps.setInt(4, id_trabajo);

                return ps.executeUpdate() > 0;
            }
        }
    } catch (SQLException e) {
        System.err.println("Error al actualizar trabajo: " + e.getMessage());
    }
    return false;
}

public boolean actualizarTrabajoCarpeta(int id_trabajo, String carpeta) {
    String sql = "UPDATE Trabajo SET carpeta = ? WHERE id_trabajo = ?;";
    
    // Usamos try-with-resources para cerrar automáticamente la conexión y el statement
    try (Connection con = Conexion.conectar();
         PreparedStatement ps = con != null ? con.prepareStatement(sql) : null) {
        
        if (ps != null) {
            ps.setString(1, carpeta);
            ps.setInt(2, id_trabajo); // Corregido el índice de 4 a 2
            
            return ps.executeUpdate() > 0;
        }
    } catch (SQLException e) {
        System.err.println("Error al actualizar trabajo: " + e.getMessage());
    }
    return false;
}

public boolean actualizarTrabajo(int id_trabajo, String direccion ,String descripcion) {
    String sql = "UPDATE Trabajo SET direccion = ?, descripcion = ? WHERE id_trabajo = ?;";
    try (Connection con = Conexion.conectar()) {
        if (con != null) {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, direccion);
                ps.setString(2, descripcion);
                ps.setInt(3, id_trabajo);

                return ps.executeUpdate() > 0;
            }
        }
    } catch (SQLException e) {
        System.err.println("Error al actualizar trabajo: " + e.getMessage());
    }
    return false;
}

public String obtener_fecha_ultimo_trabajo_estado(String estado) {
    String sql = "SELECT fecha_cr FROM Trabajo WHERE estado = ? ORDER BY id_trabajo DESC LIMIT 1";
    
    try (Connection con = Conexion.conectar();
         PreparedStatement ps = con.prepareStatement(sql)) {
        
        ps.setString(1, estado);
        try (ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getString("fecha_cr"); // O "fecha_fin" según la fecha que requieras
            }
        }
    } catch (SQLException e) {
        System.err.println("Error al obtener fecha del último trabajo: " + e.getMessage());
    }
    
    return null; // Retorna null si no hay registros con ese estado
}

public List<Trabajo> obtenerTrabajosPendientes() {
    List<Trabajo> trabajos = new ArrayList<>();
    
    // Validamos la conexión primero de forma segura
    Connection con = Conexion.conectar();
    if (con == null) {
        System.err.println("No se pudo realizar la consulta porque la conexión es null.");
        return trabajos;
    }

    String sql = "SELECT t.id_trabajo, t.id_cliente, t.fecha_cr " +
                 "FROM Trabajo t " +
                 "INNER JOIN Cliente c ON t.id_cliente = c.id_cliente " +
                 "WHERE carpeta = 'Pendiente'"; 

    // Usamos try-with-resources para el PreparedStatement y el ResultSet
    try (PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery();
         con) { // Cerramos la conexión automáticamente aquí también

        while (rs.next()) {
            Trabajo trabajo = new Trabajo();
            trabajo.setId_trabajo(rs.getInt("id_trabajo"));
            trabajo.setFecha_cr(LocalDate.parse(rs.getString("fecha_cr")));
            trabajo.setId_cliente(rs.getInt("id_cliente"));
            
            trabajos.add(trabajo);
        }

    } catch (SQLException e) {
        System.err.println("Error al obtener los trabajos pendientes: " + e.getMessage());
    }
    
    return trabajos;
}


public boolean actualizarTrabajoIdCarpeta(int id_trabajo, String id_carpeta) {
    String sql = "UPDATE Trabajo SET id_carpeta = ? WHERE id_trabajo = ?;";
    try (Connection con = Conexion.conectar()) {
        if (con != null) {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, id_carpeta);
                ps.setInt(2, id_trabajo);

                return ps.executeUpdate() > 0;
            }
        }
    } catch (SQLException e) {
        System.err.println("Error al actualizar trabajo: " + e.getMessage());
    }
    return false;
}

/**
     * Guarda el id del evento de Google Calendar asociado al trabajo.
     *
     * @param id_evento id del evento, o null para dejarlo sin evento
     * @return true si se actualizo una fila
     */
    public boolean actualizarTrabajoIdEvento(int id_trabajo, String id_evento) {
        String sql = "UPDATE Trabajo SET id_evento = ? WHERE id_trabajo = ?;";
        try (Connection con = Conexion.conectar()) {
            if (con != null) {
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, id_evento);
                    ps.setInt(2, id_trabajo);

                    return ps.executeUpdate() > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al guardar el id de evento del trabajo: " + e.getMessage());
        }
        return false;
    }

public Trabajo obtenerTrabajoIdCarpeta(int id_trabajo) {
    String sql = "SELECT id_trabajo, id_carpeta FROM Trabajo WHERE id_trabajo = ?";

    try (Connection con = Conexion.conectar();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setInt(1, id_trabajo);
        try (ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                Trabajo t = new Trabajo();

                t.setId_trabajo(rs.getInt("id_trabajo")); 
                t.setId_carpeta(rs.getString("id_carpeta"));

                return t;
            }
        }
    } catch (SQLException e) {
        System.out.println("Error SQL: " + e.getMessage());
    }

    return null;
}



/**
 * Busca trabajos por un periodo de fechas y, opcionalmente, por estado.
 * El nombre de la columna de fecha no se puede pasar como parámetro, así que
 * se elige en Java: fecha de creación (fecha_cr) o fecha de fin oficial (fecha_fin).
 *
 * @param estado        estado a filtrar; null o "Todos" significa cualquiera
 * @param desde         fecha inicial inclusive; null deja el extremo abierto
 * @param hasta         fecha final inclusive; null deja el extremo abierto
 * @param por_fecha_fin true para filtrar por fecha_fin, false por fecha_cr
 * @return lista de filas con las 11 columnas de la tabla; vacía si no hay coincidencias
 */
public List<String[]> buscarTrabajosPorPeriodo(String estado, LocalDate desde, LocalDate hasta, boolean por_fecha_fin) {
    List<String[]> lista = new ArrayList<>();
    List<Object> parametros = new ArrayList<>();

    String columnaFecha = por_fecha_fin ? "t.fecha_fin" : "t.fecha_cr";
    StringBuilder where = new StringBuilder(" WHERE 1 = 1");

    // Las fechas se guardan como texto ISO (yyyy-MM-dd), así que el orden
    // lexicográfico coincide con el cronológico.
    if (desde != null) {
        where.append(" AND ").append(columnaFecha).append(" >= ?");
        parametros.add(desde.toString());
    }
    if (hasta != null) {
        where.append(" AND ").append(columnaFecha).append(" <= ?");
        parametros.add(hasta.toString());
    }
    if (estado != null && !estado.trim().isEmpty() && !estado.equals("Todos")) {
        where.append(" AND t.estado = ?");
        parametros.add(estado.trim());
    }

    String sql = "SELECT t.id_trabajo, t.id_cliente, c.nombre_c, c.telefono, t.direccion, t.descripcion, t.fecha_cr, t.hora_cr, t.estado, t.fecha_inicio, t.fecha_fin " +
                 "FROM Trabajo t " +
                 "INNER JOIN Cliente c ON t.id_cliente = c.id_cliente" + where;

    Connection con = Conexion.conectar();

    if (con == null) {
        System.err.println("No se pudo realizar la consulta porque la conexión es null.");
        return lista;
    }

    try (PreparedStatement ps = con.prepareStatement(sql)) {
        for (int i = 0; i < parametros.size(); i++) {
            ps.setObject(i + 1, parametros.get(i));
        }

        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String[] fila = new String[11];
                fila[0] = String.valueOf(rs.getInt("id_trabajo"));
                fila[1] = rs.getString("id_cliente");
                fila[2] = rs.getString("nombre_c");
                fila[3] = rs.getString("telefono");
                fila[4] = rs.getString("direccion");
                fila[5] = rs.getString("descripcion");
                fila[6] = rs.getString("fecha_cr");
                fila[7] = rs.getString("hora_cr");
                fila[8] = rs.getString("estado");
                fila[9] = rs.getString("fecha_inicio");
                fila[10] = rs.getString("fecha_fin");

                lista.add(fila);
            }
        }
    } catch (SQLException e) {
        System.err.println("Error al buscar los trabajos por periodo: " + e.getMessage());
    } finally {
        try {
            if (con != null && !con.isClosed()) {
                con.close();
            }
        } catch (SQLException ex) {
            System.err.println("Error al cerrar la conexión: " + ex.getMessage());
        }
    }
    return lista;
}


}
