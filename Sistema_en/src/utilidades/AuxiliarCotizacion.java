package utilidades;

import dao.Detalles_cotizacionDAO;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import sistema_en.Objetos.Detalles_cotizacion;

/**
 * Operaciones compartidas entre las ventanas de cotizaciones para calcular
 * importes con {@link BigDecimal}, cargar detalles en las tablas y extraerlos
 * para persistencia.
 */
public final class AuxiliarCotizacion {

    private AuxiliarCotizacion() {
    }

    /**
     * Calcula {@code [subtotal, iva, total]} a partir de las tablas de
     * conceptos y materiales usando el porcentaje de IVA indicado.
     */
    public static BigDecimal[] calcularTotales(JTable tablaConceptos, JTable tablaMateriales, int porcentajeIva) {
        BigDecimal subtotal = BigDecimal.ZERO;

        DefaultTableModel modeloConceptos = (DefaultTableModel) tablaConceptos.getModel();
        for (int i = 0; i < modeloConceptos.getRowCount(); i++) {
            subtotal = subtotal.add(parsearCelda(modeloConceptos.getValueAt(i, 2)));
        }

        DefaultTableModel modeloMateriales = (DefaultTableModel) tablaMateriales.getModel();
        for (int i = 0; i < modeloMateriales.getRowCount(); i++) {
            subtotal = subtotal.add(parsearCelda(modeloMateriales.getValueAt(i, 4)));
        }

        subtotal = UtilidadesMoneda.normalizarMoneda(subtotal);
        BigDecimal iva = ConfiguracionIVA.calcularIva(subtotal, porcentajeIva);
        BigDecimal total = UtilidadesMoneda.normalizarMoneda(subtotal.add(iva));
        return new BigDecimal[]{subtotal, iva, total};
    }

    /**
     * Muestra subtotal, IVA y total formateados con 2 decimales en los campos
     * de la ventana.
     */
    public static void mostrarImportes(JTextField tSubtotal, JTextField tIva, JTextField tTotal,
            BigDecimal subtotal, BigDecimal iva, BigDecimal total) {
        tSubtotal.setText(UtilidadesMoneda.formatearMoneda(subtotal));
        tIva.setText(UtilidadesMoneda.formatearMoneda(iva));
        tTotal.setText(UtilidadesMoneda.formatearMoneda(total));
    }

    /**
     * Recopila conceptos y materiales desde ambas tablas para guardarlos en la BD.
     */
    public static List<Detalles_cotizacion> recopilarDetalles(JTable tablaConceptos, JTable tablaMateriales,
            boolean conservarIds) {
        List<Detalles_cotizacion> listaDetalles = new ArrayList<>();

        for (int i = 0; i < tablaConceptos.getRowCount(); i++) {
            Detalles_cotizacion det = new Detalles_cotizacion();
            if (conservarIds) {
                det.setId_detalle(extraerId(tablaConceptos.getValueAt(i, 0)));
            }
            det.setConcepto(valorTexto(tablaConceptos.getValueAt(i, 1)));
            det.setPrecio(UtilidadesMoneda.normalizarMoneda(
                    UtilidadesMoneda.parsearDecimal(valorTexto(tablaConceptos.getValueAt(i, 2)))));
            det.setN_material("");
            det.setCantidad(BigDecimal.ZERO);
            det.setPrecio_uni(UtilidadesMoneda.CERO);
            listaDetalles.add(det);
        }

        for (int i = 0; i < tablaMateriales.getRowCount(); i++) {
            Detalles_cotizacion det = new Detalles_cotizacion();
            if (conservarIds) {
                det.setId_detalle(extraerId(tablaMateriales.getValueAt(i, 0)));
            }
            det.setConcepto("");
            det.setN_material(valorTexto(tablaMateriales.getValueAt(i, 1)));
            det.setPrecio_uni(UtilidadesMoneda.parsearDecimal(valorTexto(tablaMateriales.getValueAt(i, 2))));
            det.setCantidad(UtilidadesMoneda.parsearDecimal(valorTexto(tablaMateriales.getValueAt(i, 3))));
            det.setPrecio(UtilidadesMoneda.normalizarMoneda(
                    UtilidadesMoneda.parsearDecimal(valorTexto(tablaMateriales.getValueAt(i, 4)))));
            listaDetalles.add(det);
        }

        return listaDetalles;
    }

    /**
     * Carga desde la BD los conceptos y materiales de una cotizacion en sus tablas.
     */
    public static void cargarTablasDetalles(JTable tablaConceptos, JTable tablaMateriales, int idCotizacion) {
        DefaultTableModel modeloConceptos = (DefaultTableModel) tablaConceptos.getModel();
        modeloConceptos.setRowCount(0);

        DefaultTableModel modeloMateriales = (DefaultTableModel) tablaMateriales.getModel();
        modeloMateriales.setRowCount(0);

        Detalles_cotizacionDAO dao = new Detalles_cotizacionDAO();
        List<Detalles_cotizacion> detalles = dao.obtenerDetalles_cotizacion(idCotizacion);

        for (Detalles_cotizacion d : detalles) {
            if (d.getConcepto() != null && !d.getConcepto().trim().isEmpty()) {
                modeloConceptos.addRow(new Object[]{
                    d.getId_detalle(),
                    d.getConcepto(),
                    UtilidadesMoneda.formatearMoneda(d.getPrecio())
                });
            }
        }

        for (Detalles_cotizacion d : detalles) {
            if (d.getN_material() != null && !d.getN_material().trim().isEmpty()) {
                modeloMateriales.addRow(new Object[]{
                    d.getId_detalle(),
                    d.getN_material(),
                    UtilidadesMoneda.formatearPrecioUnitario(d.getPrecio_uni()),
                    UtilidadesMoneda.formatearCantidad(d.getCantidad()),
                    UtilidadesMoneda.formatearMoneda(d.getPrecio())
                });
            }
        }
    }

    private static BigDecimal parsearCelda(Object valor) {
        if (valor == null) {
            return BigDecimal.ZERO;
        }
        try {
            return UtilidadesMoneda.parsearDecimal(valor.toString());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private static int extraerId(Object valor) {
        String idStr = valorTexto(valor).trim();
        return idStr.isEmpty() ? 0 : Integer.parseInt(idStr);
    }

    private static String valorTexto(Object valor) {
        return valor != null ? valor.toString() : "";
    }
}
