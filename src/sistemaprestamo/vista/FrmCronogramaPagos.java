package sistemaprestamo.vista;

import sistemaprestamo.controlador.CronogramaController;

/**
 * Pantalla del cronograma de pagos. El diseño se edita en FrmCronogramaPagos.form; lo que se lee y
 * se muestra está en {@link PantallaCronograma} y los cálculos se mantienen en el modelo.
 */
public class FrmCronogramaPagos extends javax.swing.JFrame
{
  private final PantallaCronograma pantalla = new PantallaCronograma(this);
  private CronogramaController controlador;

  public FrmCronogramaPagos()
  {
    this(true);
  }

  public FrmCronogramaPagos(boolean cargarDatos)
  {
    initComponents();
    tblCronograma.getTableHeader().setReorderingAllowed(false);
    scrollDetalle.setColumnHeaderView(tblCronograma.getTableHeader());
    tblCronograma.setRowHeight(24);
    var scroll = new javax.swing.JScrollPane(panelPrincipal);
    scroll.getVerticalScrollBar().setUnitIncrement(20);
    setContentPane(scroll);
    controlador = new CronogramaController(pantalla);
    if (cargarDatos)
    {
      controlador.iniciar();
    }
  }

  public void seleccionarPrestamo(String codigo)
  {
    pantalla.seleccionarPrestamo(codigo);
  }

  public static void main(String[] args)
  {
    try
    {
      for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels())
      {
        if ("Nimbus".equals(info.getName()))
        {
          javax.swing.UIManager.setLookAndFeel(info.getClassName());
          break;
        }
      }
    }
    catch (ClassNotFoundException | InstantiationException | IllegalAccessException
        | javax.swing.UnsupportedLookAndFeelException ex)
    {
      java.util.logging.Logger.getLogger(FrmCronogramaPagos.class.getName())
          .log(java.util.logging.Level.SEVERE, null, ex);
    }
    java.awt.EventQueue.invokeLater(() -> new FrmCronogramaPagos().setVisible(true));
  }

  /**
   * Código generado por el editor de formularios de NetBeans a partir de FrmCronogramaPagos.form.
   */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        panelPrincipal = new javax.swing.JPanel();
        panelHeader = new javax.swing.JPanel();
        lblTitulo = new javax.swing.JLabel();
        lblSubtitulo = new javax.swing.JLabel();
        panelPrestamo = new javax.swing.JPanel();
        lblPrestamo = new javax.swing.JLabel();
        cboPrestamo = new javax.swing.JComboBox<>();
        btnActualizar = new javax.swing.JButton();
        lblMonto = new javax.swing.JLabel();
        txtMonto = new javax.swing.JTextField();
        lblPlazo = new javax.swing.JLabel();
        txtPlazo = new javax.swing.JTextField();
        lblTea = new javax.swing.JLabel();
        txtTea = new javax.swing.JTextField();
        lblFecha = new javax.swing.JLabel();
        txtFecha = new javax.swing.JTextField();
        lblEstado = new javax.swing.JLabel();
        btnGenerar = new javax.swing.JButton();
        lblTem = new javax.swing.JLabel();
        panelCronograma = new javax.swing.JPanel();
        lblDetalle = new javax.swing.JLabel();
        scrollDetalle = new javax.swing.JScrollPane();
        tblCronograma = new javax.swing.JTable();
        lblResumen = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        panelPrincipal.setBackground(new java.awt.Color(240, 244, 248));
        panelPrincipal.setPreferredSize(new java.awt.Dimension(1100, 850));
        panelPrincipal.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        panelHeader.setBackground(new java.awt.Color(24, 69, 131));
        panelHeader.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblTitulo.setText("CRONOGRAMA DE PAGOS");
        lblTitulo.setForeground(new java.awt.Color(255, 255, 255));
        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        panelHeader.add(lblTitulo, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 12, 1000, 28));

        lblSubtitulo.setText("Seleccione un préstamo registrado para generar o consultar sus cuotas");
        lblSubtitulo.setForeground(new java.awt.Color(255, 255, 255));
        panelHeader.add(lblSubtitulo, new org.netbeans.lib.awtextra.AbsoluteConstraints(30, 43, 1000, 20));

        panelPrincipal.add(panelHeader, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1100, 75));

        panelPrestamo.setBackground(new java.awt.Color(255, 255, 255));
        panelPrestamo.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblPrestamo.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPrestamo.setText("Préstamo registrado *");
        panelPrestamo.add(lblPrestamo, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 12, 750, 20));

        cboPrestamo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboPrestamoActionPerformed(evt);
            }
        });
        panelPrestamo.add(cboPrestamo, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 36, 800, 30));

        btnActualizar.setText("Actualizar préstamos");
        btnActualizar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnActualizarActionPerformed(evt);
            }
        });
        panelPrestamo.add(btnActualizar, new org.netbeans.lib.awtextra.AbsoluteConstraints(840, 36, 210, 30));

        lblMonto.setText("Monto del préstamo");
        lblMonto.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        panelPrestamo.add(lblMonto, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 82, 245, 18));

        txtMonto.setEditable(false);
        panelPrestamo.add(txtMonto, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 105, 245, 28));

        lblPlazo.setText("Plazo (número de cuotas)");
        lblPlazo.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        panelPrestamo.add(lblPlazo, new org.netbeans.lib.awtextra.AbsoluteConstraints(285, 82, 245, 18));

        txtPlazo.setEditable(false);
        panelPrestamo.add(txtPlazo, new org.netbeans.lib.awtextra.AbsoluteConstraints(285, 105, 245, 28));

        lblTea.setText("TEA (%)");
        lblTea.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        panelPrestamo.add(lblTea, new org.netbeans.lib.awtextra.AbsoluteConstraints(550, 82, 245, 18));

        txtTea.setEditable(false);
        panelPrestamo.add(txtTea, new org.netbeans.lib.awtextra.AbsoluteConstraints(550, 105, 245, 28));

        lblFecha.setText("Fecha de desembolso");
        lblFecha.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        panelPrestamo.add(lblFecha, new org.netbeans.lib.awtextra.AbsoluteConstraints(815, 82, 245, 18));

        txtFecha.setEditable(false);
        panelPrestamo.add(txtFecha, new org.netbeans.lib.awtextra.AbsoluteConstraints(815, 105, 245, 28));

        lblEstado.setText("Seleccione un préstamo para ver sus datos.");
        panelPrestamo.add(lblEstado, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 145, 1030, 20));

        btnGenerar.setText("Generar cronograma de pagos");
        btnGenerar.setBackground(new java.awt.Color(30, 74, 138));
        btnGenerar.setForeground(new java.awt.Color(255, 255, 255));
        btnGenerar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnGenerarActionPerformed(evt);
            }
        });
        panelPrestamo.add(btnGenerar, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 180, 290, 32));

        lblTem.setText("TEM y cuota fija se calcularán al generar.");
        panelPrestamo.add(lblTem, new org.netbeans.lib.awtextra.AbsoluteConstraints(335, 185, 700, 24));

        panelPrincipal.add(panelPrestamo, new org.netbeans.lib.awtextra.AbsoluteConstraints(15, 90, 1070, 230));

        panelCronograma.setBackground(new java.awt.Color(255, 255, 255));
        panelCronograma.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblDetalle.setText("Detalle del cronograma");
        lblDetalle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        panelCronograma.add(lblDetalle, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 12, 1000, 24));

        tblCronograma.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "N° de cuota", "Fecha de vencimiento", "Saldo anterior", "Interés", "Amortización", "Cuota", "Saldo pendiente"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        scrollDetalle.setViewportView(tblCronograma);

        panelCronograma.add(scrollDetalle, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 48, 1030, 370));

        lblResumen.setText("El cronograma guardado se mostrará aquí.");
        lblResumen.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        panelCronograma.add(lblResumen, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 435, 1030, 40));

        panelPrincipal.add(panelCronograma, new org.netbeans.lib.awtextra.AbsoluteConstraints(15, 335, 1070, 495));

        getContentPane().add(panelPrincipal, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1100, 850));

        pack();
    }// </editor-fold>//GEN-END:initComponents
    private void cboPrestamoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboPrestamoActionPerformed
      if (!pantalla.estaCargando() && controlador != null)
      {
        controlador.seleccionar();
      }
    }//GEN-LAST:event_cboPrestamoActionPerformed
    private void btnActualizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActualizarActionPerformed
      controlador.iniciar();
    }//GEN-LAST:event_btnActualizarActionPerformed
    private void btnGenerarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGenerarActionPerformed
      controlador.generar();
    }//GEN-LAST:event_btnGenerarActionPerformed
    // Variables declaration - do not modify//GEN-BEGIN:variables
    javax.swing.JButton btnActualizar;
    javax.swing.JButton btnGenerar;
    javax.swing.JComboBox<String> cboPrestamo;
    javax.swing.JPanel panelPrincipal;
    javax.swing.JLabel lblDetalle;
    javax.swing.JLabel lblEstado;
    javax.swing.JLabel lblFecha;
    javax.swing.JLabel lblMonto;
    javax.swing.JLabel lblPlazo;
    javax.swing.JLabel lblPrestamo;
    javax.swing.JLabel lblResumen;
    javax.swing.JLabel lblSubtitulo;
    javax.swing.JLabel lblTea;
    javax.swing.JLabel lblTem;
    javax.swing.JLabel lblTitulo;
    javax.swing.JPanel panelCronograma;
    javax.swing.JPanel panelHeader;
    javax.swing.JPanel panelPrestamo;
    javax.swing.JScrollPane scrollDetalle;
    javax.swing.JTable tblCronograma;
    javax.swing.JTextField txtFecha;
    javax.swing.JTextField txtMonto;
    javax.swing.JTextField txtPlazo;
    javax.swing.JTextField txtTea;
    // End of variables declaration//GEN-END:variables
}
