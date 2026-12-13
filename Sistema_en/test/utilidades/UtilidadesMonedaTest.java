package utilidades;

import java.math.BigDecimal;
import java.util.List;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import org.junit.Test;
import sistema_en.Objetos.Detalles_cotizacion;
import static org.junit.Assert.*;

public class UtilidadesMonedaTest {

    @Test
    public void parsearDecimalRechazaFormatosInvalidos() {
        assertEquals(new BigDecimal("123.45"), UtilidadesMoneda.parsearDecimal(" 123.45 "));
        assertEquals(new BigDecimal("100000"), UtilidadesMoneda.parsearDecimal("1e5"));

        String[] invalidos = {null, "", "   ", "abc", "NaN", "Infinity", "-Infinity", "10f", "10d", "1,234.56"};
        for (String entrada : invalidos) {
            try {
                UtilidadesMoneda.parsearDecimal(entrada);
                fail("Debio rechazar: " + entrada);
            } catch (NumberFormatException expected) {
                // Esperado
            }
        }
    }

    @Test
    public void formateoMonedaCantidadYPrecioUnitario() {
        assertEquals("0.30", UtilidadesMoneda.formatearMoneda(new BigDecimal("0.1").add(new BigDecimal("0.2"))));
        assertEquals("1.61", UtilidadesMoneda.formatearMoneda(new BigDecimal("1.608")));
        assertEquals("1.01", UtilidadesMoneda.formatearMoneda(new BigDecimal("1.005")));
        assertEquals("999999.99", UtilidadesMoneda.formatearMoneda(new BigDecimal("999999.99")));

        assertEquals("15.00", UtilidadesMoneda.formatearPrecioUnitario(new BigDecimal("15")));
        assertEquals("15.50", UtilidadesMoneda.formatearPrecioUnitario(new BigDecimal("15.5")));
        assertEquals("0.125", UtilidadesMoneda.formatearPrecioUnitario(new BigDecimal("0.125")));

        assertEquals("2", UtilidadesMoneda.formatearCantidad(new BigDecimal("2.00")));
        assertEquals("2.5", UtilidadesMoneda.formatearCantidad(new BigDecimal("2.50")));
        assertEquals("100", UtilidadesMoneda.formatearCantidad(new BigDecimal("1e2")));
    }

    @Test
    public void calcularIvaConBigDecimalEvitaErroresDeCentavos() {
        assertEquals(new BigDecimal("16.00"), ConfiguracionIVA.calcularIva(new BigDecimal("100.00"), 16));
        assertEquals(new BigDecimal("0.00"), ConfiguracionIVA.calcularIva(new BigDecimal("100.00"), 0));
        assertEquals(new BigDecimal("8.00"), ConfiguracionIVA.calcularIva(new BigDecimal("99.99"), 8));
        assertEquals(new BigDecimal("160000.00"), ConfiguracionIVA.calcularIva(new BigDecimal("999999.99"), 16));
    }

    @Test
    public void auxiliarCotizacionCalculaYRecopilaConExactitud() {
        JTable tablaConceptos = new JTable(new DefaultTableModel(new Object[][]{
            {"", "Concepto A", "0.10"},
            {"12", "Concepto B", "0.20"}
        }, new String[]{"id", "Concepto", "Precio"}));

        JTable tablaMateriales = new JTable(new DefaultTableModel(new Object[][]{
            {"15", "Cable", "19.99", "3", "59.97"},
            {"", "Tornillo", "0.125", "100", "12.50"}
        }, new String[]{"id", "Nombre", "Precio uni", "Cantidad", "Total"}));

        BigDecimal[] totales = AuxiliarCotizacion.calcularTotales(tablaConceptos, tablaMateriales, 16);
        assertEquals("72.77", totales[0].toPlainString());
        assertEquals("11.64", totales[1].toPlainString());
        assertEquals("84.41", totales[2].toPlainString());

        List<Detalles_cotizacion> detallesSinIds = AuxiliarCotizacion.recopilarDetalles(tablaConceptos, tablaMateriales, false);
        assertEquals(4, detallesSinIds.size());
        assertEquals(0, detallesSinIds.get(1).getId_detalle());
        assertEquals(new BigDecimal("59.97"), detallesSinIds.get(2).getPrecio());
        assertEquals(new BigDecimal("0.125"), detallesSinIds.get(3).getPrecio_uni());
        assertEquals(new BigDecimal("100"), detallesSinIds.get(3).getCantidad());

        List<Detalles_cotizacion> detallesConIds = AuxiliarCotizacion.recopilarDetalles(tablaConceptos, tablaMateriales, true);
        assertEquals(12, detallesConIds.get(1).getId_detalle());
        assertEquals(15, detallesConIds.get(2).getId_detalle());
    }
}
