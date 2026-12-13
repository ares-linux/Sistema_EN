/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sistema_en.Objetos;

import java.math.BigDecimal;
import utilidades.UtilidadesMoneda;

/**
 *
 * @author ares
 */
public class Detalles_cotizacion {
    private int id_detalle;
    private int id_cotizacion;
    private String concepto;
    private String n_material;
    private BigDecimal cantidad = BigDecimal.ZERO;
    private BigDecimal precio_uni = UtilidadesMoneda.CERO;
    private BigDecimal precio = UtilidadesMoneda.CERO;
    
    public Detalles_cotizacion(){
        
    }

    /**
     * @return the id_detalle
     */
    public int getId_detalle() {
        return id_detalle;
    }

    /**
     * @param id_detalle the id_detalle to set
     */
    public void setId_detalle(int id_detalle) {
        this.id_detalle = id_detalle;
    }


    /**
     * @return the concepto
     */
    public String getConcepto() {
        return concepto;
    }

    /**
     * @param concepto the concepto to set
     */
    public void setConcepto(String concepto) {
        this.concepto = concepto;
    }

    /**
     * @return the n_material
     */
    public String getN_material() {
        return n_material;
    }

    /**
     * @param n_material the n_material to set
     */
    public void setN_material(String n_material) {
        this.n_material = n_material;
    }

    /**
     * @return the precio_uni
     */
    public BigDecimal getPrecio_uni() {
        return precio_uni;
    }

    /**
     * @param precio_uni the precio_uni to set
     */
    public void setPrecio_uni(BigDecimal precio_uni) {
        this.precio_uni = precio_uni != null ? precio_uni : UtilidadesMoneda.CERO;
    }

    /**
     * @return the precio
     */
    public BigDecimal getPrecio() {
        return precio;
    }

    /**
     * @param precio the precio to set
     */
    public void setPrecio(BigDecimal precio) {
        this.precio = UtilidadesMoneda.normalizarMoneda(precio);
    }

    /**
     * @return the id_cotizacion
     */
    public int getId_cotizacion() {
        return id_cotizacion;
    }

    /**
     * @param id_cotizacion the id_cotizacion to set
     */
    public void setId_cotizacion(int id_cotizacion) {
        this.id_cotizacion = id_cotizacion;
    }

    /**
     * @return the cantidad
     */
    public BigDecimal getCantidad() {
        return cantidad;
    }

    /**
     * @param cantidad the cantidad to set
     */
    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad != null ? cantidad : BigDecimal.ZERO;
    }
    
    
    
}
