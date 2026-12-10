/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JDialog.java to edit this template
 */
package sistema_en.Ventanas.dialogos;

import dao.ConfiguracionesDAO;
import java.io.File;
import java.util.List;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import sistema_en.Carpetas;
import sistema_en.EjecutorGoogle;
import sistema_en.GoogleServicesProvider;

import sistema_en.Objetos.Configuraciones;


/**
 *
 * @author ares
 */
public class D_configuraciones extends javax.swing.JDialog {
    
    Configuraciones configuracion = new Configuraciones();

    String carpeta_obtenida;
    boolean cambio_carpeta_cotizaciones = false;
    String Nombre_carpet_cotizaciones;
    private boolean automaticamenteEventosInicial;
    private javax.swing.JButton b_sincronizar_eventos;
    /**
     * Creates new form D_configuraciones
     */
    public D_configuraciones(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        configurarBotonSincronizarEventos();
        
        this.addWindowListener(new java.awt.event.WindowAdapter() {
        @Override
        public void windowClosing(java.awt.event.WindowEvent e) {   
        if ("Guardar preferencias".equals(b_guardar_preferencias.getText())) {
            
            //javax.swing.JOptionPane.showMessageDialog(null, "Guarde los cambios realizados antes de salir.");
            b_cerrar.doClick();
            b_guardar_preferencias.requestFocus();
            
        } else {
            dispose();
        }
    }
    });


    this.setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
    
        c_tema.setSelectedIndex(-1);
        ch_error.setSelected(false);
        t_carpeta_c.setText("");
        ch_automaticamente_pdf.setSelected(false);
        
        ConfiguracionesDAO dao = new ConfiguracionesDAO();
        List<String[]> configs = dao.obtenerConfiguraciones();
    
        for (String[] conf : configs) {

        String clave = conf[1];
        String valor = conf[2];

        switch (clave) {

            case "tema":
                if ("Claro".equals(valor)) {
                    c_tema.setSelectedItem("Claro");
                } else if ("Oscuro".equals(valor)) {
                    c_tema.setSelectedItem("Oscuro");
                } else if ("Automatico".equals(valor)) {
                    c_tema.setSelectedItem("Automatico");
                } else {
                    c_tema.setSelectedItem("Automatico");
                }
                break;
            
            case "sonido_error":
                ch_error.setSelected(Boolean.parseBoolean(valor));
                break;

            case "carpeta_ce":
                    if (valor != null && !valor.isBlank()) {

                    File carpeta = new File(valor);

                    if (carpeta.exists() && carpeta.isDirectory()) {
                        t_carpeta_c.setText(valor);
                        carpeta_obtenida = String.valueOf(valor);
                    } else {
                        t_carpeta_c.setText("");
                    }

                    } else {
                        t_carpeta_c.setText("");
                    }
                break;
                
            case "automaticamente_ce":
                ch_automaticamente_pdf.setSelected(Boolean.parseBoolean(valor));
                break;
                
            case "automaticamente_ce_excel":
                ch_automaticamente_excel.setSelected(Boolean.parseBoolean(valor));
                break;
                
            case "automaticamente_eventos":
                ch_automaticamente_eventos.setSelected(Boolean.parseBoolean(valor));
                break;
                
            case "recordatorio_informe":
                ch_recordatorio_informe.setSelected(Boolean.parseBoolean(valor));
                break;
                
            case "hora_defecto_calendar":
                if (valor != null && !valor.isBlank()) {
                    try {
                        d_hora_defecto.setTime(java.time.LocalTime.parse(valor));
                    } catch (Exception e) {
                        System.err.println("Error parseando la hora defecto de calendar: " + e.getMessage());
                    }
                }
                break;

            case "porcentaje_iva":
                t_iva.setText(valor);
                break;

            case "intentos_error_sonido":
                t_intentos.setText(valor);
                break;
        }
    }

    if (c_tema.getSelectedIndex() == -1) {
        c_tema.setSelectedItem("Automatico");
    }

    automaticamenteEventosInicial = ch_automaticamente_eventos.isSelected();
    }
    
    String tema_comparado;
    String tema_inicial;
    
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        buttonGroup1 = new javax.swing.ButtonGroup();
        buttonGroup2 = new javax.swing.ButtonGroup();
        jPanel2 = new javax.swing.JPanel();
        b_guardar_preferencias = new javax.swing.JButton();
        b_cerrar = new javax.swing.JButton();
        b_acerca_de = new javax.swing.JButton();
        jTabbedPane1 = new javax.swing.JTabbedPane();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        c_tema = new javax.swing.JComboBox<>();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        t_carpeta_c = new javax.swing.JTextField();
        b_carpeta_c = new javax.swing.JButton();
        jLabel9 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        ch_error = new javax.swing.JCheckBox();
        jLabel8 = new javax.swing.JLabel();
        b_copias_seguridad = new javax.swing.JButton();
        jPanel3 = new javax.swing.JPanel();
        ch_automaticamente_pdf = new javax.swing.JCheckBox();
        ch_automaticamente_excel = new javax.swing.JCheckBox();
        jLabel7 = new javax.swing.JLabel();
        t_iva = new javax.swing.JTextField();
        jLabel14 = new javax.swing.JLabel();
        jPanel4 = new javax.swing.JPanel();
        jLabel10 = new javax.swing.JLabel();
        d_hora_defecto = new com.github.lgooddatepicker.components.TimePicker();
        jLabel11 = new javax.swing.JLabel();
        ch_automaticamente_eventos = new javax.swing.JCheckBox();
        ch_recordatorio_informe = new javax.swing.JCheckBox();
        jPanel5 = new javax.swing.JPanel();
        jLabel6 = new javax.swing.JLabel();
        b_cambiar_contraseña = new javax.swing.JButton();
        jLabel13 = new javax.swing.JLabel();
        t_intentos = new javax.swing.JTextField();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setMinimumSize(new java.awt.Dimension(740, 410));
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowOpened(java.awt.event.WindowEvent evt) {
                formWindowOpened(evt);
            }
        });

        jPanel2.setLayout(new java.awt.GridBagLayout());

        b_guardar_preferencias.setText("Editar configuraciones");
        b_guardar_preferencias.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                b_guardar_preferenciasActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.FIRST_LINE_END;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel2.add(b_guardar_preferencias, gridBagConstraints);

        b_cerrar.setText("Cerrar");
        b_cerrar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                b_cerrarActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.FIRST_LINE_END;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel2.add(b_cerrar, gridBagConstraints);

        b_acerca_de.setText("Acerca de");
        b_acerca_de.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                b_acerca_deActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel2.add(b_acerca_de, gridBagConstraints);

        getContentPane().add(jPanel2, java.awt.BorderLayout.PAGE_END);

        jTabbedPane1.setTabPlacement(javax.swing.JTabbedPane.LEFT);

        jPanel1.setLayout(new java.awt.GridBagLayout());

        jLabel1.setText("Configuraciones");
        jLabel1.setFont(new java.awt.Font("Dialog", 1, 12)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel1.add(jLabel1, gridBagConstraints);

        c_tema.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Claro", "Oscuro", "Automatico" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 32, 10, 10);
        jPanel1.add(c_tema, gridBagConstraints);

        jLabel2.setText("Tema de la interfaz");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.insets = new java.awt.Insets(10, 11, 10, 10);
        jPanel1.add(jLabel2, gridBagConstraints);

        jLabel3.setText("Apariencia");
        jLabel3.setFont(new java.awt.Font("Dialog", 1, 12)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel1.add(jLabel3, gridBagConstraints);

        jLabel5.setText("Impresión");
        jLabel5.setFont(new java.awt.Font("Dialog", 1, 12)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel1.add(jLabel5, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.ipadx = 135;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 50);
        jPanel1.add(t_carpeta_c, gridBagConstraints);

        b_carpeta_c.setText("...");
        b_carpeta_c.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                b_carpeta_cActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel1.add(b_carpeta_c, gridBagConstraints);

        jLabel9.setText("Carpeta de guardado de cotizaciones exportadas a pdf");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel1.add(jLabel9, gridBagConstraints);

        jLabel4.setText("Sonido");
        jLabel4.setFont(new java.awt.Font("Dialog", 1, 12)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel1.add(jLabel4, gridBagConstraints);

        ch_error.setSelected(true);
        ch_error.setText("Error");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel1.add(ch_error, gridBagConstraints);

        jLabel8.setText("Copias de seguridad");
        jLabel8.setFont(new java.awt.Font("Dialog", 1, 12)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel1.add(jLabel8, gridBagConstraints);

        b_copias_seguridad.setText("Copias de seguridad");
        b_copias_seguridad.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                b_copias_seguridadActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel1.add(b_copias_seguridad, gridBagConstraints);

        jTabbedPane1.addTab("General", jPanel1);

        jPanel3.setLayout(new java.awt.GridBagLayout());

        ch_automaticamente_pdf.setText("Abrir automaticamente las cotizaciones exportadas a pdf");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel3.add(ch_automaticamente_pdf, gridBagConstraints);

        ch_automaticamente_excel.setText("Abrir automaticamente las cotizaciones exportadas a hojas de calculo");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel3.add(ch_automaticamente_excel, gridBagConstraints);

        jLabel7.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel7.setText("Cotizaciones");
        jLabel7.setFont(new java.awt.Font("Dialog", 1, 12)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel3.add(jLabel7, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.ipadx = 135;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel3.add(t_iva, gridBagConstraints);

        jLabel14.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        jLabel14.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel14.setText("Porcentaje de IVA");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel3.add(jLabel14, gridBagConstraints);

        jTabbedPane1.addTab("Cotizaciones", jPanel3);

        jPanel4.setLayout(new java.awt.GridBagLayout());

        jLabel10.setText("Configuración de Calendar");
        jLabel10.setFont(new java.awt.Font("Dialog", 1, 12)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel4.add(jLabel10, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel4.add(d_hora_defecto, gridBagConstraints);

        jLabel11.setText("Hora por defecto para evento de inicio de trabajo");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel4.add(jLabel11, gridBagConstraints);

        ch_automaticamente_eventos.setText("Crear eventos automáticamente");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel4.add(ch_automaticamente_eventos, gridBagConstraints);

        ch_recordatorio_informe.setText("Crear recordatorio cuando un informe esté disponible");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel4.add(ch_recordatorio_informe, gridBagConstraints);

        jTabbedPane1.addTab("Calendario", jPanel4);

        jPanel5.setLayout(new java.awt.GridBagLayout());

        jLabel6.setText("Seguridad");
        jLabel6.setFont(new java.awt.Font("Dialog", 1, 12)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel5.add(jLabel6, gridBagConstraints);

        b_cambiar_contraseña.setText("Cambiar contraseña");
        b_cambiar_contraseña.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                b_cambiar_contraseñaActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.insets = new java.awt.Insets(10, 11, 10, 10);
        jPanel5.add(b_cambiar_contraseña, gridBagConstraints);

        jLabel13.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel13.setText("Intentos erroneos antes de desactivar el sonido");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel5.add(jLabel13, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel5.add(t_intentos, gridBagConstraints);

        jTabbedPane1.addTab("Seguridad", jPanel5);

        getContentPane().add(jTabbedPane1, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents
    
    public void cambio_tema(){
        tema_comparado = (c_tema.getSelectedItem() != null) 
                     ? c_tema.getSelectedItem().toString() 
                     : "";
    
        if (!tema_inicial.equals(tema_comparado)) {
            JOptionPane.showMessageDialog(this, "El tema seleccionado tendrá efecto después de reiniciar el programa");
        }
    }
    
    public class r_sonido {

        public static void reproducir(String ruta) {
            try {
                File archivo = new File(ruta);
                AudioInputStream audio = AudioSystem.getAudioInputStream(archivo);

                Clip clip = AudioSystem.getClip();
                clip.open(audio);
                clip.start();

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
    
    boolean error = false;

    /**
     * Agrega el boton de sincronizacion manual al panel de Calendar. Se crea
     * por codigo para no depender del editor de formularios.
     */
    private void configurarBotonSincronizarEventos() {
        b_sincronizar_eventos = new javax.swing.JButton("Sincronizar eventos ahora");
        b_sincronizar_eventos.addActionListener(evt -> sincronizarEventosAhora());

        java.awt.GridBagConstraints constraints = new java.awt.GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 12;
        constraints.gridwidth = 3;
        constraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        constraints.insets = new java.awt.Insets(10, 10, 10, 10);
        jPanel4.add(b_sincronizar_eventos, constraints);
    }

    /**
     * Sincroniza manualmente los eventos con Google Calendar. Con la creacion
     * automatica apagada elimina los eventos existentes; con la opcion activa
     * crea los faltantes y actualiza los existentes.
     */
    private void sincronizarEventosAhora() {
        if ("Guardar preferencias".equals(b_guardar_preferencias.getText())) {
            JOptionPane.showMessageDialog(this,
                    "Guarda los cambios antes de sincronizar los eventos.",
                    "Sincronizar eventos",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!GoogleServicesProvider.estaConectado()) {
            JOptionPane.showMessageDialog(this,
                    "No hay una cuenta de Google vinculada.\n"
                    + "Conéctala en Configuración > Copias de seguridad.",
                    "Sincronizar eventos",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean automatico = ch_automaticamente_eventos.isSelected();
        String mensaje = automatico
                ? "Se crearán o actualizarán los eventos de los trabajos con fecha de inicio, "
                  + "y se eliminarán los que ya no correspondan.\n¿Deseas continuar?"
                : "La creación automática está desactivada. Se eliminarán los eventos creados por el programa "
                  + "y se conservarán las fechas de inicio de los trabajos.\n¿Deseas continuar?";
        if (JOptionPane.showConfirmDialog(this, mensaje, "Sincronizar eventos",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }

        b_sincronizar_eventos.setEnabled(false);
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR));

        EjecutorGoogle.ejecutarSinReintento(GoogleServicesProvider::sincronizarEventosManual, resumen -> {
            setCursor(java.awt.Cursor.getDefaultCursor());
            b_sincronizar_eventos.setEnabled(true);
            mostrarResumenEventos(this, resumen, true);
        }, error -> {
            setCursor(java.awt.Cursor.getDefaultCursor());
            b_sincronizar_eventos.setEnabled(true);
            mostrarErrorSincronizacion(this, error);
        });
    }

    /**
     * Sincroniza despues de guardar un cambio de la creacion automatica. La
     * confirmacion ya se pidio antes de guardar.
     *
     * @param padre ventana sobre la que se muestran los dialogos
     */
    private void sincronizarEventosTrasGuardar(final java.awt.Component padre) {
        EjecutorGoogle.ejecutarSinReintento(GoogleServicesProvider::sincronizarEventosManual,
                resumen -> mostrarResumenEventos(padre, resumen, false),
                error -> mostrarErrorSincronizacion(padre, error));
    }

    /**
     * Muestra el resumen de una sincronizacion. Si no hubo cambios y el aviso
     * no es obligatorio, no muestra nada.
     *
     * @param padre            componente sobre el que se muestra el dialogo
     * @param resumen          resultado de la sincronizacion
     * @param mostrarSinCambios true para informar que ya estaba todo al dia
     */
    private void mostrarResumenEventos(java.awt.Component padre,
            GoogleServicesProvider.ResumenEventos resumen, boolean mostrarSinCambios) {

        if (!resumen.huboCambios() && resumen.getFallidos() == 0) {
            if (mostrarSinCambios) {
                JOptionPane.showMessageDialog(padre,
                        "Los eventos ya estaban sincronizados.",
                        "Sincronizar eventos",
                        JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }

        int tipo = resumen.getFallidos() > 0
                ? JOptionPane.WARNING_MESSAGE
                : JOptionPane.INFORMATION_MESSAGE;
        JOptionPane.showMessageDialog(padre,
                GoogleServicesProvider.mensajeResumen(resumen),
                "Sincronizar eventos",
                tipo);
    }

    /**
     * Informa al usuario de un fallo al sincronizar los eventos.
     *
     * @param padre componente sobre el que se muestra el dialogo
     * @param error causa del fallo
     */
    private void mostrarErrorSincronizacion(java.awt.Component padre, Throwable error) {
        JOptionPane.showMessageDialog(padre,
                "No se pudieron sincronizar los eventos de Google Calendar:\n"
                + EjecutorGoogle.mensajeDeError(error)
                + "\n\nSe reintentará al abrir el programa o con \"Sincronizar eventos ahora\".",
                "Sincronizar eventos",
                JOptionPane.WARNING_MESSAGE);
    }
    
    public void limpiar_text(){
        c_tema.setSelectedIndex(-1);
        ch_error.setSelected(false);
        t_carpeta_c.setText("");
        ch_automaticamente_pdf.setSelected(false);
        ch_automaticamente_excel.setSelected(false);
    }
    
    public void bloquear_text(){
        c_tema.setEnabled(false);
        t_carpeta_c.setEnabled(false);
        //t_logo.setEnabled(false);
        ch_error.setEnabled(false);
        ch_automaticamente_pdf.setEnabled(false);
        ch_automaticamente_excel.setEnabled(false);
        //Sl_volumen.setEnabled(false);
        d_hora_defecto.setEnabled(false);
        ch_automaticamente_eventos.setEnabled(false);
        ch_recordatorio_informe.setEnabled(false);
        t_intentos.setEnabled(false);
        t_iva.setEnabled(false);
        if (b_sincronizar_eventos != null) {
            b_sincronizar_eventos.setEnabled(true);
        }
    }
    
    public void desbloquear_text(){
        c_tema.setEnabled(true);
        //t_contraseña_a.setEnabled(true);
        //t_contraseña_n.setEnabled(true);
        t_carpeta_c.setEnabled(true);
        //t_logo.setEnabled(true);
        ch_error.setEnabled(true);
        ch_automaticamente_pdf.setEnabled(true);
        ch_automaticamente_excel.setEnabled(true);
        //Sl_volumen.setEnabled(true);
        d_hora_defecto.setEnabled(true);
        ch_automaticamente_eventos.setEnabled(true);
        ch_recordatorio_informe.setEnabled(true);
        t_intentos.setEnabled(true);
        t_iva.setEnabled(true);
        if (b_sincronizar_eventos != null) {
            b_sincronizar_eventos.setEnabled(false);
        }
        
    }
    
    public void bloquear_botones(){
        b_carpeta_c.setEnabled(false);
        //b_logo.setEnabled(false);
        //b_vista_previa.setEnabled(false);
        //b_copias_seguridad.setEnabled(false);
        //b_cambiar_contraseña.setEnabled(false);
        
    }
    
    public void desbloquear_botones(){
        b_carpeta_c.setEnabled(true);
        //b_logo.setEnabled(true);
        //b_vista_previa.setEnabled(true);
        //b_copias_seguridad.setEnabled(true);
        //b_cambiar_contraseña.setEnabled(true);
        
    }
       
    private void b_cerrarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_b_cerrarActionPerformed
        
        if("Guardar preferencias".equals(b_guardar_preferencias.getText())){
            
            javax.swing.JOptionPane.showMessageDialog(this, "Guarde los cambios realizados antes de salir.");
        }
        else{
            this.dispose();
        }
    }//GEN-LAST:event_b_cerrarActionPerformed

    private void b_guardar_preferenciasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_b_guardar_preferenciasActionPerformed
        if (b_guardar_preferencias.getText().equals("Editar configuraciones")) {
            desbloquear_text();
            desbloquear_botones();
            b_carpeta_c.setEnabled(true);
            b_guardar_preferencias.setText("Guardar preferencias");
        } else {
            boolean apagarEventos = automaticamenteEventosInicial && !ch_automaticamente_eventos.isSelected();
            if (apagarEventos) {
                int respuesta = JOptionPane.showConfirmDialog(this,
                        "Se eliminarán de Google Calendar los eventos creados para los trabajos.\n"
                        + "Los trabajos y sus fechas de inicio se conservan en Sistema EN.\n\n"
                        + "¿Deseas desactivar la creación automática de eventos?",
                        "Desactivar eventos automáticos",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (respuesta != JOptionPane.YES_OPTION) {
                    return;
                }
            }

            String tema = (c_tema.getSelectedItem() != null) ? c_tema.getSelectedItem().toString() : "";
            String sonido_error = String.valueOf(ch_error.isSelected());
            String carpeta_ce = t_carpeta_c.getText();
            
            Nombre_carpet_cotizaciones = "Cotizaciones";
            
            Carpetas.actualizarRutaCotizaciones(carpeta_obtenida, carpeta_ce, Nombre_carpet_cotizaciones);
            
            String automaticamente_ce = String.valueOf(ch_automaticamente_pdf.isSelected());
            String automaticamente_ce_excel = String.valueOf(ch_automaticamente_excel.isSelected());
            
            String automaticamente_eventos = String.valueOf(ch_automaticamente_eventos.isSelected());
            String recordatorio_informe = String.valueOf(ch_recordatorio_informe.isSelected());
            String hora_defecto = (d_hora_defecto.getTime() != null) ? d_hora_defecto.getTime().toString() : "09:00";
            String porcentaje_iva = t_iva.getText().trim();

            try {
                int valor_iva = Integer.parseInt(porcentaje_iva);

                if (valor_iva < 0 || valor_iva > 100) {
                    JOptionPane.showMessageDialog(this, "El IVA debe estar entre 0 y 100.", "IVA inválido", JOptionPane.ERROR_MESSAGE);
                    return;
                }

            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Solo se pueden ingresar números enteros.", "Formato inválido", JOptionPane.ERROR_MESSAGE);
                return;
            }

            String intentos_error_sonido = t_intentos.getText().trim();

            try {
                int valor_intentos = Integer.parseInt(intentos_error_sonido);

                if (valor_intentos < 0 || valor_intentos > 30) {
                    JOptionPane.showMessageDialog(this, "El numero de intentos debe estar entre 0 y 30.", "Intentos inválido", JOptionPane.ERROR_MESSAGE);
                    return;
                }

            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Solo se pueden ingresar números enteros.", "Formato inválido", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            if (Carpetas.Carpetas_cambio_cotizaciones() == true){
                carpeta_ce = t_carpeta_c.getText();
                cambio_carpeta_cotizaciones = true;
            }else{
                carpeta_ce = carpeta_obtenida;
                cambio_carpeta_cotizaciones = false;
            }
            
            ConfiguracionesDAO dao = new ConfiguracionesDAO();
            boolean guardadoExitoso = dao.actualizarConfiguraciones(tema, sonido_error, carpeta_ce, automaticamente_ce, automaticamente_ce_excel, porcentaje_iva, intentos_error_sonido);
            boolean guardadoCalendar = dao.actualizarConfiguracionesCalendar(automaticamente_eventos, recordatorio_informe, hora_defecto);
        
        if (guardadoExitoso && guardadoCalendar) {
            boolean cambioEventos = automaticamenteEventosInicial != ch_automaticamente_eventos.isSelected();
            automaticamenteEventosInicial = ch_automaticamente_eventos.isSelected();
            bloquear_text();
            bloquear_botones();
            b_guardar_preferencias.setText("Editar configuraciones");
            JOptionPane.showMessageDialog(this, "Configuraciones guardadas con éxito.");
            if (cambio_carpeta_cotizaciones == false){
                JOptionPane.showMessageDialog(this, "No se pudo cambiar la ubicación de las cotizaciones. La ruta anterior se conservará.");
            }
            cambio_tema();
            java.awt.Component padre = (getOwner() != null) ? getOwner() : this;
            dispose();
            if (cambioEventos) {
                sincronizarEventosTrasGuardar(padre);
            }
        } else {
            JOptionPane.showMessageDialog(this, "Error al guardar en la base de datos.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    }//GEN-LAST:event_b_guardar_preferenciasActionPerformed

    private void formWindowOpened(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowOpened
        bloquear_text();
        bloquear_botones();
        Object temaSeleccionado = c_tema.getSelectedItem();
        tema_inicial = (temaSeleccionado != null) ? temaSeleccionado.toString() : "Automatico";
        
    }//GEN-LAST:event_formWindowOpened
    
    private void b_acerca_deActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_b_acerca_deActionPerformed
       D_acerca_de acerca = new D_acerca_de((java.awt.Frame) this.getParent(), true);
       acerca.setLocationRelativeTo(D_configuraciones.this);
       acerca.setVisible(true);
    }//GEN-LAST:event_b_acerca_deActionPerformed

    private void b_copias_seguridadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_b_copias_seguridadActionPerformed
        D_copias_seguridad copia = new D_copias_seguridad((java.awt.Frame) this.getParent(), true);
        copia.setLocationRelativeTo(D_configuraciones.this);
        copia.setVisible(true);
    }//GEN-LAST:event_b_copias_seguridadActionPerformed

    private void b_cambiar_contraseñaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_b_cambiar_contraseñaActionPerformed
        D_cambiar_contraseña contra = new D_cambiar_contraseña((java.awt.Frame) this.getParent(), true);
        contra.setLocationRelativeTo(D_configuraciones.this);
        contra.setVisible(true);
    }//GEN-LAST:event_b_cambiar_contraseñaActionPerformed

    private void b_carpeta_cActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_b_carpeta_cActionPerformed
        JFileChooser selector = new JFileChooser();
        selector.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        selector.setAcceptAllFileFilterUsed(false);

        int resultado = selector.showOpenDialog(this);

        if (resultado == JFileChooser.APPROVE_OPTION) {
            File carpeta = selector.getSelectedFile();
            String ruta = carpeta.getAbsolutePath();
            t_carpeta_c.setText(ruta);
            System.out.println(ruta);
        }
    }//GEN-LAST:event_b_carpeta_cActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(D_configuraciones.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(D_configuraciones.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(D_configuraciones.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(D_configuraciones.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the dialog */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                D_configuraciones dialog = new D_configuraciones(new javax.swing.JFrame(), true);
                dialog.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowClosing(java.awt.event.WindowEvent e) {
                        System.exit(0);
                    }
                });
                dialog.setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton b_acerca_de;
    private javax.swing.JButton b_cambiar_contraseña;
    private javax.swing.JButton b_carpeta_c;
    private javax.swing.JButton b_cerrar;
    private javax.swing.JButton b_copias_seguridad;
    private javax.swing.JButton b_guardar_preferencias;
    private javax.swing.ButtonGroup buttonGroup1;
    private javax.swing.ButtonGroup buttonGroup2;
    private javax.swing.JComboBox<String> c_tema;
    private javax.swing.JCheckBox ch_automaticamente_eventos;
    private javax.swing.JCheckBox ch_automaticamente_excel;
    private javax.swing.JCheckBox ch_automaticamente_pdf;
    private javax.swing.JCheckBox ch_error;
    private javax.swing.JCheckBox ch_recordatorio_informe;
    private com.github.lgooddatepicker.components.TimePicker d_hora_defecto;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JTabbedPane jTabbedPane1;
    private javax.swing.JTextField t_carpeta_c;
    private javax.swing.JTextField t_intentos;
    private javax.swing.JTextField t_iva;
    // End of variables declaration//GEN-END:variables
}
