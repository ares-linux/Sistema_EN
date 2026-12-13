package dao;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import sistema_en.Conexion;
import sistema_en.Objetos.Cotizacion;
import sistema_en.Objetos.Detalles_cotizacion;
import sistema_en.Objetos.Pago;
import static org.junit.Assert.*;

public class CotizacionIntegracionTest {

    private String homeOriginal;
    private Path tempDir;

    @Before
    public void prepararBaseTemporal() throws Exception {
        homeOriginal = System.getProperty("user.home");
        tempDir = Files.createTempDirectory("sistema_en_test_");
        System.setProperty("user.home", tempDir.toString());

        Path dbPath = tempDir.resolve("sistema_EN_test.db");
        assertTrue("Debe crearse la BD temporal", InicializadorBD.crearBaseDatos(dbPath.toString()));
        Conexion.guardarRutaBD(dbPath.toString());
    }

    @After
    public void limpiarBaseTemporal() {
        if (homeOriginal != null) {
            System.setProperty("user.home", homeOriginal);
        }
        if (tempDir != null) {
            borrarRecursivo(tempDir.toFile());
        }
    }

    @Test
    public void foreignKeysActivasYAlEliminarCotizacionNoQuedanHuerfanos() throws Exception {
        try (Connection con = Conexion.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA foreign_keys")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        }

        CotizacionDAO cotDao = new CotizacionDAO();
        int idCot = cotDao.insertarCotizacionConDetallesDevolviendoId(
                crearCotizacion("Pendiente", "Prueba", 0, "100.00", "16.00", "116.00"),
                Arrays.asList(
                        crearConcepto("Mano de obra", "60.00"),
                        crearMaterial("Cable", "10.00", "4", "40.00")
                ));
        assertTrue(idCot > 0);
        assertEquals(2, new Detalles_cotizacionDAO().obtenerDetalles_cotizacion(idCot).size());

        assertTrue(cotDao.eliminarCotizacion(idCot));
        assertEquals(0, new Detalles_cotizacionDAO().obtenerDetalles_cotizacion(idCot).size());
    }

    @Test
    public void soloUnaCotizacionAprobadaPorTrabajoYTotalDeterminista() throws Exception {
        int idTrabajo = crearClienteYTrabajo();
        CotizacionDAO cotDao = new CotizacionDAO();

        int idPrimera = cotDao.insertarCotizacionConDetallesDevolviendoId(
                crearCotizacion("Aprobada", "Normal", idTrabajo, "100.00", "16.00", "116.00"),
                Collections.singletonList(crearConcepto("Trabajo 1", "100.00")));
        assertTrue(idPrimera > 0);

        int idDuplicada = cotDao.insertarCotizacionConDetallesDevolviendoId(
                crearCotizacion("Aprobada", "Normal", idTrabajo, "200.00", "32.00", "232.00"),
                Collections.singletonList(crearConcepto("Trabajo 2", "200.00")));
        assertEquals(-1, idDuplicada);

        int idPendiente = cotDao.insertarCotizacionConDetallesDevolviendoId(
                crearCotizacion("Pendiente", "Normal", idTrabajo, "200.00", "32.00", "232.00"),
                Collections.singletonList(crearConcepto("Trabajo 2", "200.00")));
        assertTrue(idPendiente > 0);

        boolean actualizadaAAprobada = cotDao.actualizarCotizacionConDetalles(
                new BigDecimal("200.00"), new BigDecimal("32.00"), new BigDecimal("232.00"),
                "Aprobada", "Normal", LocalDate.now().toString(), idTrabajo, idPendiente,
                Collections.emptyList(), Collections.emptyList());
        assertFalse(actualizadaAAprobada);

        assertEquals(idPrimera, cotDao.obtenerIdCotizacionAprobada(idTrabajo));
        assertEquals(-1, cotDao.obtenerIdCotizacionAprobada(idTrabajo, idPrimera));
        assertEquals("116.00", cotDao.obtenerTotal(idTrabajo));
    }

    @Test
    public void borrarDetallesEsTransaccionalYSeRevierteSiFallaGuardado() throws Exception {
        int idTrabajo = crearClienteYTrabajo();
        CotizacionDAO cotDao = new CotizacionDAO();
        Detalles_cotizacionDAO detDao = new Detalles_cotizacionDAO();

        cotDao.insertarCotizacionConDetallesDevolviendoId(
                crearCotizacion("Aprobada", "Normal", idTrabajo, "50.00", "8.00", "58.00"),
                Collections.singletonList(crearConcepto("Aprobada previa", "50.00")));

        int idEditable = cotDao.insertarCotizacionConDetallesDevolviendoId(
                crearCotizacion("Pendiente", "Normal", idTrabajo, "300.00", "48.00", "348.00"),
                Arrays.asList(
                        crearConcepto("Concepto 1", "100.00"),
                        crearConcepto("Concepto 2", "200.00")
                ));
        List<Detalles_cotizacion> detalles = detDao.obtenerDetalles_cotizacion(idEditable);
        assertEquals(2, detalles.size());
        int idDetalle1 = detalles.get(0).getId_detalle();
        Detalles_cotizacion detalle2 = detalles.get(1);

        // Si el guardado falla por segunda aprobada, el detalle marcado no debe borrarse.
        boolean falloEsperado = cotDao.actualizarCotizacionConDetalles(
                new BigDecimal("200.00"), new BigDecimal("32.00"), new BigDecimal("232.00"),
                "Aprobada", "Normal", LocalDate.now().toString(), idTrabajo, idEditable,
                Collections.singletonList(detalle2),
                Collections.singletonList(idDetalle1));
        assertFalse(falloEsperado);
        assertEquals(2, detDao.obtenerDetalles_cotizacion(idEditable).size());

        // Al guardar con estado valido, el borrado pendiente si se aplica en la transaccion.
        boolean exito = cotDao.actualizarCotizacionConDetalles(
                new BigDecimal("200.00"), new BigDecimal("32.00"), new BigDecimal("232.00"),
                "Enviada", "Normal", LocalDate.now().toString(), idTrabajo, idEditable,
                Collections.singletonList(detalle2),
                Collections.singletonList(idDetalle1));
        assertTrue(exito);
        List<Detalles_cotizacion> restantes = detDao.obtenerDetalles_cotizacion(idEditable);
        assertEquals(1, restantes.size());
        assertEquals("Concepto 2", restantes.get(0).getConcepto());
    }

    @Test
    public void bigDecimalConservaCentavosYCorrigeRuidoDeFloatPrevio() throws Exception {
        CotizacionDAO cotDao = new CotizacionDAO();
        Detalles_cotizacionDAO detDao = new Detalles_cotizacionDAO();

        int idCot = cotDao.insertarCotizacionConDetallesDevolviendoId(
                crearCotizacion("Pendiente", "Prueba", 0, "999999.99", "160000.00", "1159999.99"),
                Arrays.asList(
                        crearConcepto("Concepto grande", "999927.52"),
                        crearMaterial("Cable", "19.99", "3", "59.97"),
                        crearMaterial("Tornillo", "0.125", "100", "12.50")
                ));
        assertTrue(idCot > 0);

        Cotizacion leida = cotDao.obtenerCotizacion(idCot);
        assertEquals("999999.99", leida.getSubtotal().toPlainString());
        assertEquals("160000.00", leida.getIva().toPlainString());
        assertEquals("1159999.99", leida.getTotal().toPlainString());

        List<Detalles_cotizacion> detalles = detDao.obtenerDetalles_cotizacion(idCot);
        assertEquals(3, detalles.size());
        assertEquals("59.97", detalles.get(1).getPrecio().toPlainString());
        assertEquals("0.125", detalles.get(2).getPrecio_uni().toPlainString());
        assertEquals("12.50", detalles.get(2).getPrecio().toPlainString());

        // Simular una fila heredada escrita como float de 32 bits (19.99f -> 19.989999771118164)
        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO Detalles_cotizacion (concepto, n_material, cantidad, precio_uni, precio, id_cotizacion) "
                     + "VALUES ('', 'Herencia', ?, ?, ?, ?)")) {
            ps.setFloat(1, 0.1f);
            ps.setFloat(2, 19.99f);
            ps.setFloat(3, 12.34f);
            ps.setInt(4, idCot);
            ps.executeUpdate();
        }
        List<Detalles_cotizacion> conHerencia = detDao.obtenerDetalles_cotizacion(idCot);
        Detalles_cotizacion heredado = conHerencia.get(3);
        assertEquals("0.1", heredado.getCantidad().toPlainString());
        assertEquals("19.99", heredado.getPrecio_uni().toPlainString());
        assertEquals("12.34", heredado.getPrecio().toPlainString());
    }

    @Test
    public void pagosConservanCentavosYLaSumaNoSeTrunca() throws Exception {
        int idTrabajo = crearClienteYTrabajo();
        PagoDAO pagoDao = new PagoDAO();
        String fecha = LocalDate.now().toString();

        assertTrue(pagoDao.insertarPago(new BigDecimal("1234.56"), "Abono 1", fecha, idTrabajo));
        assertTrue(pagoDao.insertarPago(new BigDecimal("0.44"), "Abono 2", fecha, idTrabajo));

        List<Pago> pagos = pagoDao.obtenerPagos(idTrabajo);
        assertEquals(2, pagos.size());
        assertEquals("1235.00", pagoDao.sumarPagosPorTrabajo(idTrabajo).toPlainString());

        Pago primero = pagos.get(0);
        assertEquals(2, primero.getMonto().scale());
        assertTrue(pagoDao.actualizarPago(new BigDecimal("10.00"), "Abono corregido",
                fecha, idTrabajo, primero.getId_pago()));
        assertEquals("10.44", pagoDao.sumarPagosPorTrabajo(idTrabajo).toPlainString());

        // Sin pagos, la suma debe ser cero y no nula.
        assertEquals("0.00", pagoDao.sumarPagosPorTrabajo(idTrabajo + 999).toPlainString());
    }

    private int crearClienteYTrabajo() throws Exception {
        try (Connection con = Conexion.conectar();
             Statement st = con.createStatement()) {
            st.executeUpdate("INSERT INTO Cliente (nombre_c, telefono, fecha_registro) VALUES ('Cliente Test', '5551234', '2026-12-12')");
            int idCliente;
            try (ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
                rs.next();
                idCliente = rs.getInt(1);
            }
            st.executeUpdate("INSERT INTO Trabajo (direccion, descripcion, fecha_cr, hora_cr, estado, id_cliente) "
                    + "VALUES ('Calle 1', 'Instalacion', '2026-12-12', '10:00:00', 'Pendiente', " + idCliente + ")");
            try (ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static Cotizacion crearCotizacion(String estado, String tipo, int idTrabajo,
            String subtotal, String iva, String total) {
        Cotizacion c = new Cotizacion();
        c.setEstado(estado);
        c.setTipo(tipo);
        c.setId_trabajo(idTrabajo);
        c.setFecha_creacion(LocalDate.now());
        c.setSubtotal(new BigDecimal(subtotal));
        c.setIva(new BigDecimal(iva));
        c.setTotal(new BigDecimal(total));
        c.setNombre_cliente("Cliente");
        c.setTelefono_cliente("555");
        return c;
    }

    private static Detalles_cotizacion crearConcepto(String concepto, String precio) {
        Detalles_cotizacion d = new Detalles_cotizacion();
        d.setConcepto(concepto);
        d.setN_material("");
        d.setCantidad(BigDecimal.ZERO);
        d.setPrecio_uni(BigDecimal.ZERO);
        d.setPrecio(new BigDecimal(precio));
        return d;
    }

    private static Detalles_cotizacion crearMaterial(String nombre, String precioUni, String cantidad, String precio) {
        Detalles_cotizacion d = new Detalles_cotizacion();
        d.setConcepto("");
        d.setN_material(nombre);
        d.setPrecio_uni(new BigDecimal(precioUni));
        d.setCantidad(new BigDecimal(cantidad));
        d.setPrecio(new BigDecimal(precio));
        return d;
    }

    private static void borrarRecursivo(File archivo) {
        if (archivo.isDirectory()) {
            File[] hijos = archivo.listFiles();
            if (hijos != null) {
                for (File hijo : hijos) {
                    borrarRecursivo(hijo);
                }
            }
        }
        archivo.delete();
    }
}
