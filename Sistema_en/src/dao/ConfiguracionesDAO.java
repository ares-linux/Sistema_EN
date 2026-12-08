/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sistema_en.Conexion;

/**
 *
 * @author aresb
 */

public class ConfiguracionesDAO {
    public boolean actualizarConfiguraciones(String tema, String sonido_error, String carpeta_ce, String automaticamente_ce, String automaticamente_ce_excel, String porcentaje_iva, String intentos_error_sonido) {
    String sql = "UPDATE Configuraciones SET valor = ? WHERE clave = ?";
        Connection con = Conexion.conectar();
        
        if (con == null) return false;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            // Desactivamos el auto-commit para asegurar consistencia
            con.setAutoCommit(false);
            
            ps.setString(1, tema);
            ps.setString(2, "tema");
            ps.addBatch();

            ps.setString(1, sonido_error);
            ps.setString(2, "sonido_error");
            ps.addBatch();

            ps.setString(1, carpeta_ce);
            ps.setString(2, "carpeta_ce");
            ps.addBatch();
            
            ps.setString(1, automaticamente_ce);
            ps.setString(2, "automaticamente_ce");
            ps.addBatch();

            ps.setString(1, automaticamente_ce_excel);
            ps.setString(2, "automaticamente_ce_excel");
            ps.addBatch();

            ps.setString(1, porcentaje_iva);
            ps.setString(2, "porcentaje_iva");
            ps.addBatch();

            ps.setString(1, intentos_error_sonido);
            ps.setString(2, "intentos_error_sonido");
            ps.addBatch();
            
            System.out.println("Tema: " + tema);
            System.out.println("Sonido: " + sonido_error);
            System.out.println("Carpeta: " + carpeta_ce);
            
            int[] resultados = ps.executeBatch();

            if (!actualizacionesExitosas(resultados)) {
                con.rollback();
                return false;
            }

            con.commit();
            return true;

        } catch (SQLException e) {
            System.err.println("Error al actualizar configuraciones: " + e.getMessage());
            try { con.rollback(); } catch (SQLException ex) { /* Ignorar */ }
        } finally {
            try { con.close(); } catch (SQLException e) { /* Ignorar */ }
        }
        return false;
    }


    public boolean actualizarCopias(String frecuencia, String preguntar, String manual, String cotizaciones, String ultima_copia, String base_c) {
    String sql = "UPDATE Configuraciones SET valor = ? WHERE clave = ?";
        Connection con = Conexion.conectar();
        
        if (con == null) return false;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            // Desactivamos el auto-commit para asegurar consistencia
            con.setAutoCommit(false);

            
            ps.setString(1, frecuencia);
            ps.setString(2, "frecuencia");
            ps.addBatch();

            ps.setString(1, preguntar);
            ps.setString(2, "preguntar");
            ps.addBatch();

            ps.setString(1, manual);
            ps.setString(2, "manual");
            ps.addBatch();

            ps.setString(1, cotizaciones);
            ps.setString(2, "cotizaciones");
            ps.addBatch();

            ps.setString(1, ultima_copia);
            ps.setString(2, "ultima_copia");
            ps.addBatch();
            
            ps.setString(1, base_c);
            ps.setString(2, "base_c");
            ps.addBatch();
            
            int[] resultados = ps.executeBatch();

            if (!actualizacionesExitosas(resultados)) {
                con.rollback();
                return false;
            }

            con.commit();
            Conexion.actualizarRutaPorBaseC(base_c);
            return true;

        } catch (SQLException e) {
            System.err.println("Error al actualizar copias: " + e.getMessage());
            try { con.rollback(); } catch (SQLException ex) { /* Ignorar */ }
        } finally {
            try { con.close(); } catch (SQLException e) { /* Ignorar */ }
        }
        return false;
    }
    
    
    public boolean actualizarConfiguracionesCalendar(String automaticamenteEventos, String recordatorioInforme, String horaDefectoCalendar) {
        String sql = "UPDATE Configuraciones SET valor = ? WHERE clave = ?";
        Connection con = Conexion.conectar();
        
        if (con == null) return false;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            con.setAutoCommit(false);
            
            ps.setString(1, automaticamenteEventos);
            ps.setString(2, "automaticamente_eventos");
            ps.addBatch();

            ps.setString(1, recordatorioInforme);
            ps.setString(2, "recordatorio_informe");
            ps.addBatch();

            ps.setString(1, horaDefectoCalendar);
            ps.setString(2, "hora_defecto_calendar");
            ps.addBatch();
            
            int[] resultados = ps.executeBatch();

            if (!actualizacionesExitosas(resultados)) {
                con.rollback();
                return false;
            }

            con.commit();
            return true;
        } catch (SQLException e) {
            System.err.println("Error al actualizar configuraciones de calendar: " + e.getMessage());
            try { con.rollback(); } catch (SQLException ex) { }
        } finally {
            try { con.close(); } catch (SQLException e) { }
        }
        return false;
    }
    
    /**
     * Actualiza una unica clave de configuracion.
     *
     * @param clave nombre de la configuracion
     * @param valor nuevo valor
     * @return true si se actualizo una fila
     */
    public boolean actualizarConfiguracion(String clave, String valor) {
        String sql = "UPDATE Configuraciones SET valor = ? WHERE clave = ?";
        try (Connection con = Conexion.conectar()) {
            if (con == null) {
                return false;
            }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, valor);
                ps.setString(2, clave);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("Error al actualizar la configuracion " + clave + ": " + e.getMessage());
        }
        return false;
    }

    private boolean actualizacionesExitosas(int[] resultados) {
        if (resultados.length == 0) {
            return false;
        }

        for (int resultado : resultados) {
            if (resultado == 0) {
                return false;
            }
        }

        return true;
    }

    public List<String[]> obtenerConfiguraciones() {
    List<String[]> lista = new ArrayList<>();
    
    String sql = "SELECT id_configuracion,clave,valor FROM Configuraciones";

    Connection con = Conexion.conectar();
    
    if (con == null) {
        System.err.println("No se pudo realizar la consulta porque la conexión es null.");
        return lista;
    }

    try (PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            
            String[] fila = new String[3];
            fila[0] = String.valueOf(rs.getInt("id_configuracion"));
            fila[1] = rs.getString("clave");
            fila[2] = rs.getString("valor");
            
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
       
}

    
