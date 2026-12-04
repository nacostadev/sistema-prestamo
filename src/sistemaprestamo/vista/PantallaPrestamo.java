package sistemaprestamo.vista;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import sistemaprestamo.controlador.PrestamoController;
import sistemaprestamo.modelo.ItemCatalogo;
import sistemaprestamo.modelo.Prestamo;

/**
 * Lo que PrestamoController lee y muestra en {@link FrmRegistroPrestamo}: los catálogos de los
 * combos, los datos escritos en el formulario y los mensajes. También avisa, al elegir un
 * cliente, si tiene alguna restricción crediticia. Las reglas de negocio están en el modelo.
 */
public class PantallaPrestamo
{
  private static final ItemCatalogo SELECCIONAR = new ItemCatalogo("", "<<Seleccionar>>");
  private static final ItemCatalogo SIN_GARANTIA = new ItemCatalogo("", "<<Sin garantía>>");

  private final FrmRegistroPrestamo ventana;
  private PrestamoController controlador;
  private boolean cargandoClientes = false;
  private long versionVerificacion = 0;

  PantallaPrestamo(FrmRegistroPrestamo ventana)
  {
    this.ventana = ventana;
  }

  void setControlador(PrestamoController controlador)
  {
    this.controlador = controlador;
  }

  public void cargarClientes(List<ItemCatalogo> clientes)
  {
    // Mantener la selección al volver del módulo Gestionar Clientes.
    String codigoAnterior = codigoSeleccionado(ventana.cboCliente);
    cargandoClientes = true;
    try
    {
      cargarCombo(ventana.cboCliente, clientes, SELECCIONAR);
      if (!codigoAnterior.isEmpty())
      {
        for (int i = 1; i < ventana.cboCliente.getItemCount(); i++)
        {
          if (codigoAnterior.equals(ventana.cboCliente.getItemAt(i).getCodigo()))
          {
            ventana.cboCliente.setSelectedIndex(i);
            break;
          }
        }
      }
    }
    finally
    {
      cargandoClientes = false;
    }
    comprobarClienteSeleccionado();
  }

  /** Verifica sin bloquear la ventana y avisa inmediatamente al seleccionar un cliente. */
  void comprobarClienteSeleccionado()
  {
    if (cargandoClientes || controlador == null)
    {
      return;
    }
    final long versionActual = ++versionVerificacion;
    final String codigo = codigoSeleccionado(ventana.cboCliente);
    if (codigo.isEmpty())
    {
      ventana.btnRegistrar.setEnabled(true);  // La validación de campos obligatorios sigue activa.
      return;
    }
    // Evita registrar mientras se consulta la situación crediticia en SQL Server.
    ventana.btnRegistrar.setEnabled(false);
    new SwingWorker<String, Void>()
    {
      @Override
      protected String doInBackground() throws Exception
      {
        return controlador.consultarRestriccionCliente(codigo);
      }

      @Override
      protected void done()
      {
        // Si el usuario cambió de cliente, esta respuesta ya no corresponde.
        if (versionActual != versionVerificacion
            || !codigo.equals(codigoSeleccionado(ventana.cboCliente)))
        {
          return;
        }
        try
        {
          String advertencia = get();
          ventana.btnRegistrar.setEnabled(advertencia == null);
          if (advertencia != null)
          {
            mostrarMensaje(advertencia, "Restricción del cliente", JOptionPane.WARNING_MESSAGE);
          }
        }
        catch (InterruptedException excepcion)
        {
          Thread.currentThread().interrupt();
          ventana.btnRegistrar.setEnabled(false);
          mostrarMensaje("La validación del cliente fue interrumpida.",
              "Validación", JOptionPane.ERROR_MESSAGE);
        }
        catch (ExecutionException excepcion)
        {
          ventana.btnRegistrar.setEnabled(false);
          mostrarMensaje("No se pudo verificar la situación crediticia del cliente. "
              + "Intente nuevamente o seleccione el cliente otra vez.",
              "Error de consulta", JOptionPane.ERROR_MESSAGE);
        }
      }
    }.execute();
  }

  public void cargarTiposPrestamo(List<ItemCatalogo> tipos)
  {
    cargarCombo(ventana.cboTipoPrestamo, tipos, SELECCIONAR);
  }

  public void cargarModalidadesPago(List<ItemCatalogo> modalidades)
  {
    cargarCombo(ventana.cboModalidadPago, modalidades, SELECCIONAR);
  }

  public void cargarMonedas(List<ItemCatalogo> monedas)
  {
    cargarCombo(ventana.cboMoneda, monedas, SELECCIONAR);
  }

  public void cargarGarantias(List<ItemCatalogo> garantias)
  {
    cargarCombo(ventana.cboGarantia, garantias, SIN_GARANTIA);
  }

  /** Datos escritos en el formulario (las reglas las valida ValidadorPrestamo). */
  public Prestamo obtenerPrestamoFormulario()
  {
    Prestamo prestamo = new Prestamo();
    prestamo.setClienteCodigo(codigoSeleccionado(ventana.cboCliente));
    prestamo.setTipoPrestamoCodigo(codigoSeleccionado(ventana.cboTipoPrestamo));
    prestamo.setMontoSolicitado(leerDecimal(ventana.txtMonto.getText(), "El monto solicitado"));
    prestamo.setPlazo(BigDecimal.valueOf(leerEntero(ventana.txtPlazo.getText())));
    BigDecimal tea = leerDecimal(ventana.txtTea.getText(), "La TEA");
    prestamo.setTea(tea == null ? null : tea.movePointLeft(2));      // se escribe en % (20) y se guarda 0.2000
    prestamo.setModalidadPagoCodigo(codigoSeleccionado(ventana.cboModalidadPago));
    prestamo.setFechaDesembolso(leerFecha(ventana.dcFechaDesembolso.getDate()));
    prestamo.setMonedaCodigo(codigoSeleccionado(ventana.cboMoneda));
    String garantia = codigoSeleccionado(ventana.cboGarantia);
    prestamo.setGarantiaCodigo(garantia.isEmpty() ? null : garantia);
    prestamo.setDescripcionDestino(ventana.txtDestino.getText());
    prestamo.setObservaciones(ventana.txtObservaciones.getText());
    return prestamo;
  }

  public String obtenerCodigoTipoPrestamo()
  {
    return codigoSeleccionado(ventana.cboTipoPrestamo);
  }

  public void mostrarCondiciones(String texto)
  {
    ventana.lblCondiciones.setText(texto);
  }

  public void limpiarFormulario()
  {
    ventana.cboCliente.setSelectedIndex(0);
    ventana.cboTipoPrestamo.setSelectedIndex(0);
    ventana.cboModalidadPago.setSelectedIndex(0);
    ventana.cboMoneda.setSelectedIndex(0);
    ventana.cboGarantia.setSelectedIndex(0);
    ventana.txtMonto.setText("");
    ventana.txtPlazo.setText("");
    ventana.txtTea.setText("");
    ventana.dcFechaDesembolso.setDate(null);
    ventana.txtDestino.setText("");
    ventana.txtObservaciones.setText("");
  }

  public void mostrarMensaje(String mensaje, String titulo, int tipo)
  {
    JOptionPane.showMessageDialog(ventana, mensaje, titulo, tipo);
  }

  public boolean confirmar(String mensaje, String titulo)
  {
    return JOptionPane.showConfirmDialog(ventana, mensaje, titulo,
        JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
  }

  private static void cargarCombo(JComboBox<ItemCatalogo> combo, List<ItemCatalogo> items, ItemCatalogo marcador)
  {
    combo.removeAllItems();
    combo.addItem(marcador);
    for (ItemCatalogo item : items)
    {
      combo.addItem(item);
    }
    combo.setSelectedIndex(0);
  }

  private static String codigoSeleccionado(JComboBox<ItemCatalogo> combo)
  {
    ItemCatalogo item = (ItemCatalogo) combo.getSelectedItem();
    return item == null ? "" : item.getCodigo();
  }

  private static LocalDate leerFecha(Date fecha)
  {
    return fecha == null ? null : fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
  }

  private static BigDecimal leerDecimal(String texto, String campo)
  {
    String limpio = texto.replace("%", "").trim();
    if (limpio.isEmpty())
    {
      return null;
    }
    try
    {
      return new BigDecimal(limpio);
    }
    catch (NumberFormatException excepcion)
    {
      throw new IllegalArgumentException(campo + " debe ser un número válido (por ejemplo 20.5).");
    }
  }

  private static int leerEntero(String texto)
  {
    String limpio = texto.trim();
    if (limpio.isEmpty())
    {
      return 0;
    }
    try
    {
      return Integer.parseInt(limpio);
    }
    catch (NumberFormatException excepcion)
    {
      throw new IllegalArgumentException("El plazo debe ser un número entero de cuotas.");
    }
  }
}
