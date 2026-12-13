package utilidades;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Utilidades para el manejo exacto de importes y cantidades con {@link BigDecimal}.
 *
 * Evita las perdidas de precision de {@code float} en calculos de cotizaciones
 * y al leer importes previos almacenados como {@code REAL} en SQLite.
 */
public final class UtilidadesMoneda {

    public static final int ESCALA_MONEDA = 2;
    public static final int ESCALA_CANTIDAD_BD = 4;
    public static final BigDecimal CERO = BigDecimal.ZERO.setScale(ESCALA_MONEDA, RoundingMode.HALF_UP);

    private static final int MAX_ESCALA_ENTRADA = 100;

    private UtilidadesMoneda() {
    }

    /**
     * Convierte texto numerico a {@link BigDecimal}, rechazando formatos no
     * decimales como {@code NaN}, {@code Infinity} o sufijos {@code f}/{@code d}.
     *
     * @param texto texto capturado por el usuario o leido de una celda
     * @return valor decimal exacto
     * @throws NumberFormatException si el texto esta vacio o no es un numero valido
     */
    public static BigDecimal parsearDecimal(String texto) {
        if (texto == null) {
            throw new NumberFormatException("Valor nulo");
        }
        String limpio = texto.trim();
        if (limpio.isEmpty()) {
            throw new NumberFormatException("Valor vacio");
        }
        BigDecimal valor = new BigDecimal(limpio);
        if (Math.abs(valor.scale()) > MAX_ESCALA_ENTRADA) {
            throw new NumberFormatException("Escala numerica fuera de rango");
        }
        if (valor.scale() < 0) {
            valor = valor.setScale(0, RoundingMode.UNNECESSARY);
        }
        return valor;
    }

    /**
     * Parsea un importe de campos de totales mostrados en pantalla, tolerando
     * coma decimal si algun entorno regional la hubiera generado.
     *
     * @param texto texto del campo de subtotal, IVA o total
     * @return importe normalizado a 2 decimales
     */
    public static BigDecimal parsearImporteFormulario(String texto) {
        if (texto == null) {
            throw new NumberFormatException("Valor nulo");
        }
        return normalizarMoneda(parsearDecimal(texto.replace(",", ".")));
    }

    /**
     * Redondea un importe monetario a 2 decimales con {@link RoundingMode#HALF_UP}.
     */
    public static BigDecimal normalizarMoneda(BigDecimal valor) {
        if (valor == null) {
            return CERO;
        }
        return valor.setScale(ESCALA_MONEDA, RoundingMode.HALF_UP);
    }

    /**
     * Formatea un importe monetario siempre con 2 decimales y punto decimal, sin
     * notacion cientifica ni dependencia de la configuracion regional.
     */
    public static String formatearMoneda(BigDecimal valor) {
        return normalizarMoneda(valor).toPlainString();
    }

    /**
     * Formatea un precio unitario conservando al menos 2 decimales y hasta los
     * decimales significativos que haya capturado el usuario (por ejemplo,
     * {@code 0.125}).
     */
    public static String formatearPrecioUnitario(BigDecimal valor) {
        if (valor == null) {
            return CERO.toPlainString();
        }
        BigDecimal limpio = valor.stripTrailingZeros();
        if (limpio.compareTo(BigDecimal.ZERO) == 0) {
            return CERO.toPlainString();
        }
        if (limpio.scale() <= ESCALA_MONEDA) {
            return limpio.setScale(ESCALA_MONEDA, RoundingMode.HALF_UP).toPlainString();
        }
        return limpio.toPlainString();
    }

    /**
     * Formatea una cantidad quitando ceros sobrantes a la derecha sin usar
     * notacion cientifica (por ejemplo, {@code 2.00 -> "2"}, {@code 2.50 -> "2.5"}).
     */
    public static String formatearCantidad(BigDecimal valor) {
        if (valor == null) {
            return "0";
        }
        BigDecimal limpio = valor.stripTrailingZeros();
        if (limpio.compareTo(BigDecimal.ZERO) == 0) {
            return "0";
        }
        return limpio.toPlainString();
    }

    /**
     * Lee un importe monetario de SQLite y lo normaliza a 2 decimales.
     */
    public static BigDecimal leerMoneda(ResultSet rs, String columna) throws SQLException {
        BigDecimal valor = leerCrudo(rs, columna);
        return normalizarMoneda(valor);
    }

    /**
     * Lee una cantidad o precio unitario de SQLite. Si trae ruido binario de
     * registros antiguos escritos con {@code float} (mas de 4 decimales), lo
     * redondea a {@link #ESCALA_CANTIDAD_BD} decimales y quita ceros sobrantes.
     */
    public static BigDecimal leerDecimal(ResultSet rs, String columna) throws SQLException {
        BigDecimal valor = leerCrudo(rs, columna);
        if (valor == null) {
            return BigDecimal.ZERO;
        }
        if (valor.scale() > ESCALA_CANTIDAD_BD) {
            valor = valor.setScale(ESCALA_CANTIDAD_BD, RoundingMode.HALF_UP);
        }
        BigDecimal limpio = valor.stripTrailingZeros();
        if (limpio.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        if (limpio.scale() < 0) {
            limpio = limpio.setScale(0, RoundingMode.UNNECESSARY);
        }
        return limpio;
    }

    private static BigDecimal leerCrudo(ResultSet rs, String columna) throws SQLException {
        try {
            return rs.getBigDecimal(columna);
        } catch (SQLException e) {
            String texto = rs.getString(columna);
            if (texto == null || texto.trim().isEmpty()) {
                return null;
            }
            throw e;
        }
    }
}
