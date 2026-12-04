package sistemaprestamo.vista;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import sistemaprestamo.controlador.ClienteController;
import sistemaprestamo.modelo.Cliente;
import sistemaprestamo.modelo.ItemCatalogo;

/**
 * Lo que ClienteController lee y muestra en {@link FrmClientes}: los datos del formulario, el
 * listado de clientes y los mensajes. También conecta los botones del formulario con el
 * controlador.
 */
public class PantallaClientes
{
  private final FrmClientes ventana;
  private final DefaultTableModel modeloTabla;
  private List<Cliente> clientesMostrados = new ArrayList<>();

  PantallaClientes(FrmClientes ventana)
  {
    this.ventana = ventana;
    modeloTabla = (DefaultTableModel) ventana.tblClientes.getModel();
    modeloTabla.setRowCount(0);
    ventana.tblClientes.setDefaultEditor(Object.class, null);
    ventana.tblClientes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    ventana.txtCodigo.setEditable(false);
    ventana.cboEstado.setEnabled(false);
  }

  /** Asocia los botones y el buscador del formulario con las acciones del controlador. */
  void conectar(ClienteController controlador)
  {
    ventana.txtBusqueda.addActionListener(e -> controlador.listar());
    // Al limpiar completamente el buscador se restaura la lista general.
    ventana.txtBusqueda.getDocument().addDocumentListener(new DocumentListener()
    {
      @Override public void insertUpdate(DocumentEvent e) { revisarBusqueda(); }
      @Override public void removeUpdate(DocumentEvent e) { revisarBusqueda(); }
      @Override public void changedUpdate(DocumentEvent e) { revisarBusqueda(); }
      private void revisarBusqueda()
      {
        if (ventana.txtBusqueda.getText().trim().isEmpty())
        {
          SwingUtilities.invokeLater(controlador::listar);
        }
      }
    });
    ventana.btnNuevo.addActionListener(e -> limpiarFormulario());
    ventana.btnLimpiar.addActionListener(e -> limpiarFormulario());
    ventana.btnBuscar.addActionListener(e -> controlador.listar());
    ventana.btnEditar.addActionListener(e -> cargarClienteSeleccionado());
    ventana.btnDesactivar.addActionListener(e -> cargarClienteSeleccionadoParaDesactivar(controlador));
    ventana.btnGuardar.addActionListener(e -> guardar(controlador));
  }

  public Cliente obtenerClienteFormulario()
  {
    Cliente cliente = new Cliente();
    cliente.setCodigo(obtenerCodigoFormulario());
    cliente.setTipoDocumentoCodigo(codigoSeleccionado(ventana.cboTipoDocumento, Cliente.TIPOS_DOCUMENTO));
    cliente.setNumeroDocumento(ventana.txtNumeroDocumento.getText());
    cliente.setApellidos(ventana.txtApellidos.getText());
    cliente.setNombres(ventana.txtNombres.getText());
    cliente.setFechaNacimiento(leerFecha(ventana.dcFechaNacimiento.getDate()));
    cliente.setEstadoCivilCodigo(codigoSeleccionado(ventana.cboEstadoCivil, Cliente.ESTADOS_CIVILES));
    cliente.setDireccion(ventana.txtDireccion.getText());
    cliente.setTelefono(ventana.txtTelefono.getText());
    cliente.setCorreo(ventana.txtCorreo.getText());
    cliente.setCondicionLaboral(ventana.txtCondicionLaboral.getText());
    cliente.setNivelIngresos(leerMonto(ventana.txtNivelIngresos.getText()));
    cliente.setNombreConyuge(ventana.txtConyuge.getText());
    cliente.setReferenciasPersonales(ventana.txtReferencias.getText());
    cliente.setObservaciones(ventana.txtObservaciones.getText());
    return cliente;
  }

  public String obtenerCodigoFormulario()
  {
    return ventana.txtCodigo.getText().trim();
  }

  public String obtenerNombreCompletoFormulario()
  {
    return (ventana.txtNombres.getText().trim() + " " + ventana.txtApellidos.getText().trim()).trim();
  }

  public String obtenerBusqueda()
  {
    return ventana.txtBusqueda.getText().trim();
  }

  public void mostrarClientes(List<Cliente> clientes)
  {
    clientesMostrados = new ArrayList<>(clientes);
    modeloTabla.setRowCount(0);
    for (Cliente cliente : clientesMostrados)
    {
      modeloTabla.addRow(new Object[]
      {
        cliente.getCodigo(),
        cliente.getDescripciones().getTipoDocumentoNombre() + " " + cliente.getNumeroDocumento(),
        cliente.getApellidos(),
        cliente.getNombres(),
        cliente.getTelefono(),
        cliente.getCorreo(),
        cliente.getCondicionLaboral(),
        cliente.estaActivo() ? "Activo" : "Inactivo"
      });
    }
  }

  public void limpiarFormulario()
  {
    ventana.txtCodigo.setText("");
    ventana.cboTipoDocumento.setSelectedIndex(0);
    ventana.txtNumeroDocumento.setText("");
    ventana.txtApellidos.setText("");
    ventana.txtNombres.setText("");
    ventana.dcFechaNacimiento.setDate(null);
    ventana.cboEstadoCivil.setSelectedIndex(0);
    ventana.txtDireccion.setText("");
    ventana.txtTelefono.setText("");
    ventana.txtCorreo.setText("");
    ventana.txtCondicionLaboral.setText("");
    ventana.txtNivelIngresos.setText("");
    ventana.cboEstado.setSelectedIndex(0);
    ventana.txtConyuge.setText("");
    ventana.txtReferencias.setText("");
    ventana.txtObservaciones.setText("");
    ventana.tblClientes.clearSelection();
    ventana.txtNumeroDocumento.requestFocusInWindow();
  }

  public void mostrarMensaje(String mensaje, String titulo, int tipo)
  {
    JOptionPane.showMessageDialog(ventana, mensaje, titulo, tipo);
  }

  /** Pregunta Sí/No al usuario y devuelve true si responde Sí. */
  public boolean confirmar(String mensaje, String titulo)
  {
    return JOptionPane.showConfirmDialog(ventana, mensaje, titulo, JOptionPane.YES_NO_OPTION,
        JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
  }

  private void guardar(ClienteController controlador)
  {
    if (obtenerCodigoFormulario().isEmpty())
    {
      controlador.registrar();
    }
    else
    {
      controlador.actualizar();
    }
  }

  private void cargarClienteSeleccionado()
  {
    int fila = ventana.tblClientes.getSelectedRow();
    if (fila >= 0)
    {
      fila = ventana.tblClientes.convertRowIndexToModel(fila);
    }
    if (fila < 0 || fila >= clientesMostrados.size())
    {
      mostrarMensaje("Seleccione un cliente de la lista para editarlo.", "Editar cliente",
          JOptionPane.WARNING_MESSAGE);
      return;
    }
    Cliente cliente = clientesMostrados.get(fila);
    ventana.txtCodigo.setText(cliente.getCodigo());
    ventana.cboTipoDocumento.setSelectedIndex(posicionDe(Cliente.TIPOS_DOCUMENTO, cliente.getTipoDocumentoCodigo()));
    ventana.txtNumeroDocumento.setText(cliente.getNumeroDocumento());
    ventana.txtApellidos.setText(cliente.getApellidos());
    ventana.txtNombres.setText(cliente.getNombres());
    ventana.dcFechaNacimiento.setDate(Date.from(
        cliente.getFechaNacimiento().atStartOfDay(ZoneId.systemDefault()).toInstant()));
    ventana.cboEstadoCivil.setSelectedIndex(posicionDe(Cliente.ESTADOS_CIVILES, cliente.getEstadoCivilCodigo()));
    ventana.txtDireccion.setText(cliente.getDireccion());
    ventana.txtTelefono.setText(cliente.getTelefono());
    ventana.txtCorreo.setText(cliente.getCorreo());
    ventana.txtCondicionLaboral.setText(cliente.getCondicionLaboral());
    ventana.txtNivelIngresos.setText(cliente.getNivelIngresos().toPlainString());
    ventana.cboEstado.setSelectedIndex(cliente.estaActivo() ? 1 : 2);
    ventana.txtConyuge.setText(textoOVacio(cliente.getNombreConyuge()));
    ventana.txtReferencias.setText(textoOVacio(cliente.getReferenciasPersonales()));
    ventana.txtObservaciones.setText(textoOVacio(cliente.getObservaciones()));
  }

  private void cargarClienteSeleccionadoParaDesactivar(ClienteController controlador)
  {
    if (ventana.tblClientes.getSelectedRow() < 0)
    {
      mostrarMensaje("Seleccione un cliente de la lista antes de desactivarlo.",
          "Desactivación", JOptionPane.WARNING_MESSAGE);
      return;
    }
    // No cargar los datos en el formulario de edición al desactivar.
    int fila = ventana.tblClientes.convertRowIndexToModel(ventana.tblClientes.getSelectedRow());
    if (fila >= 0 && fila < clientesMostrados.size())
    {
      controlador.desactivar(clientesMostrados.get(fila));
    }
  }

  /** Código de la opción elegida, o null si está en "&lt;&lt;Seleccionar&gt;&gt;" (posición 0). */
  private static String codigoSeleccionado(JComboBox<String> combo, List<ItemCatalogo> opciones)
  {
    int posicion = combo.getSelectedIndex();
    return posicion <= 0 ? null : opciones.get(posicion - 1).getCodigo();
  }

  /** Posición del combo (contando "&lt;&lt;Seleccionar&gt;&gt;") de la opción con ese código. */
  private static int posicionDe(List<ItemCatalogo> opciones, String codigo)
  {
    for (int i = 0; i < opciones.size(); i++)
    {
      if (opciones.get(i).getCodigo().equals(codigo))
      {
        return i + 1;
      }
    }
    return 0;
  }

  private static LocalDate leerFecha(Date fecha)
  {
    return fecha == null ? null : fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
  }

  private static BigDecimal leerMonto(String texto)
  {
    if (texto.trim().isEmpty())
    {
      return null;
    }
    try
    {
      return new BigDecimal(texto.trim());
    }
    catch (NumberFormatException excepcion)
    {
      throw new IllegalArgumentException("El nivel de ingresos debe ser un número válido.");
    }
  }

  private static String textoOVacio(String texto)
  {
    return texto == null ? "" : texto;
  }
}
