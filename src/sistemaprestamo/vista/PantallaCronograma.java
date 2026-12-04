package sistemaprestamo.vista;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import sistemaprestamo.modelo.CalculadoraCuotaFrancesa;
import sistemaprestamo.modelo.Cronograma;
import sistemaprestamo.modelo.DetalleCronograma;
import sistemaprestamo.modelo.Prestamo;

/**
 * Lo que CronogramaController lee y muestra en {@link FrmCronogramaPagos}: la lista de préstamos,
 * los datos del préstamo elegido, el cronograma y los mensajes. El formulario solo contiene los
 * componentes que genera NetBeans.
 */
public class PantallaCronograma
{
  private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final String SELECCIONAR = "<<Seleccionar>>";

  private final FrmCronogramaPagos ventana;
  private List<Prestamo> prestamos = new ArrayList<>();
  private boolean cargando;

  PantallaCronograma(FrmCronogramaPagos ventana)
  {
    this.ventana = ventana;
  }

  /** Indica si el combo de préstamos se está llenando, para no tomarlo como una selección. */
  boolean estaCargando()
  {
    return cargando;
  }

  public void seleccionarPrestamo(String codigo)
  {
    for (int i = 0; i < prestamos.size(); i++)
    {
      if (prestamos.get(i).getCodigo().equals(codigo))
      {
        ventana.cboPrestamo.setSelectedIndex(i + 1);
        return;
      }
    }
    mostrarMensaje("El préstamo no se encuentra registrado.", "Validación", JOptionPane.WARNING_MESSAGE);
  }

  public void mostrarPrestamos(List<Prestamo> lista)
  {
    cargando = true;
    prestamos = new ArrayList<>(lista);
    ventana.cboPrestamo.removeAllItems();
    ventana.cboPrestamo.addItem(SELECCIONAR);
    for (Prestamo prestamo : prestamos)
    {
      ventana.cboPrestamo.addItem(prestamo.toString());
    }
    cargando = false;
    mostrarPrestamo(null);
    limpiarCronograma();
  }

  public String obtenerCodigoPrestamo()
  {
    int indice = ventana.cboPrestamo.getSelectedIndex() - 1;
    return indice < 0 ? "" : prestamos.get(indice).getCodigo();
  }

  public void mostrarPrestamo(Prestamo prestamo)
  {
    if (prestamo == null)
    {
      ventana.txtMonto.setText("");
      ventana.txtPlazo.setText("");
      ventana.txtTea.setText("");
      ventana.txtFecha.setText("");
      ventana.lblEstado.setText("Seleccione un préstamo para ver sus datos.");
      return;
    }
    String moneda = prestamo.getNombres().getMonedaSimbolo();
    ventana.txtMonto.setText(prestamo.getMontoSolicitado() == null ? "" : dinero(moneda, prestamo.getMontoSolicitado()));
    ventana.txtPlazo.setText(prestamo.getPlazo() == null ? "" : sinCerosFinales(prestamo.getPlazo()));
    ventana.txtTea.setText(prestamo.getTea() == null ? "" : sinCerosFinales(prestamo.getTea().movePointRight(2)));
    ventana.txtFecha.setText(prestamo.getFechaDesembolso() == null ? "" : prestamo.getFechaDesembolso().format(FECHA));
    ventana.lblEstado.setText("Cliente: " + prestamo.getNombres().getClienteNombre()
        + " | Estado del préstamo: " + prestamo.getEstadoNombre());
  }

  public void mostrarCronograma(Cronograma cronograma)
  {
    Prestamo prestamo = cronograma.getPrestamo();
    String moneda = prestamo.getNombres().getMonedaSimbolo();

    DefaultTableModel modelo = (DefaultTableModel) ventana.tblCronograma.getModel();
    modelo.setRowCount(0);
    for (DetalleCronograma cuota : cronograma.getDetalle())
    {
      modelo.addRow(new Object[] {
        cuota.getNumeroCuota(),
        cuota.getFechaVencimiento() == null ? "" : cuota.getFechaVencimiento().format(FECHA),
        dinero(moneda, cuota.getSaldoAnterior()),
        dinero(moneda, cuota.getInteres()),
        dinero(moneda, cuota.getAmortizacion()),
        dinero(moneda, cuota.getCuota()),
        dinero(moneda, cuota.getSaldoPendiente())
      });
    }

    ventana.lblResumen.setText("Cronograma " + cronograma.getCodigo()
        + " | Total amortizado: " + dinero(moneda, cronograma.calcularTotalAmortizado())
        + " | Intereses: " + dinero(moneda, cronograma.calcularTotalIntereses()));
    try
    {
      BigDecimal temPorcentaje = CalculadoraCuotaFrancesa.calcularTem(prestamo)
          .movePointRight(2).setScale(6, RoundingMode.HALF_UP);
      ventana.lblTem.setText("TEM: " + temPorcentaje + " % | Cuota fija: "
          + dinero(moneda, CalculadoraCuotaFrancesa.calcularCuotaFija(prestamo)));
    }
    catch (RuntimeException excepcion)
    {
      ventana.lblTem.setText("TEM: | Cuota fija:");
    }
  }

  public void limpiarCronograma()
  {
    ((DefaultTableModel) ventana.tblCronograma.getModel()).setRowCount(0);
    ventana.lblResumen.setText("El cronograma guardado se mostrará aquí.");
    ventana.lblTem.setText("TEM y cuota fija se calcularán al generar.");
  }

  public void mostrarMensaje(String mensaje, String titulo, int tipo)
  {
    JOptionPane.showMessageDialog(ventana, mensaje, titulo, tipo);
  }

  public boolean confirmar(String mensaje, String titulo)
  {
    return JOptionPane.showConfirmDialog(ventana, mensaje, titulo, JOptionPane.YES_NO_OPTION)
        == JOptionPane.YES_OPTION;
  }

  /** Importe con símbolo de moneda y separador de miles, por ejemplo "S/ 2,092.79". */
  private static String dinero(String simbolo, BigDecimal valor)
  {
    if (valor == null)
    {
      return "";
    }
    String prefijo = simbolo == null ? "" : simbolo + " ";
    return prefijo + String.format(Locale.US, "%,.2f", valor);
  }

  private static String sinCerosFinales(BigDecimal valor)
  {
    return valor.stripTrailingZeros().toPlainString();
  }
}
