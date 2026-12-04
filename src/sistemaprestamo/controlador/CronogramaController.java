package sistemaprestamo.controlador;

import java.sql.SQLException;
import javax.swing.JOptionPane;
import sistemaprestamo.modelo.CalculadoraCuotaFrancesa;
import sistemaprestamo.modelo.Cronograma;
import sistemaprestamo.modelo.CronogramaInconsistenteException;
import sistemaprestamo.modelo.Prestamo;
import sistemaprestamo.modelo.Sesion;
import sistemaprestamo.modelo.Usuario;
import sistemaprestamo.modelo.ValidadorPrestamo;
import sistemaprestamo.persistencia.CronogramaDAO;
import sistemaprestamo.persistencia.PrestamoDAO;
import sistemaprestamo.persistencia.UsuarioDAO;
import sistemaprestamo.vista.FrmCronogramaPagos;

public class CronogramaController
{
  static final String MENSAJE_SIN_CONEXION = "No fue posible generar el cronograma de pagos. "
      + "Detalle: problemas de conexión con la base de datos. "
      + "Verifique la conexión e intente nuevamente.";

  /** Clase de SQLState que el estándar SQL reserva para los errores de conexión. */
  private static final String CLASE_ERROR_CONEXION = "08";

  private final FrmCronogramaPagos vista;
  private final PrestamoDAO prestamoDAO;
  private final CronogramaDAO cronogramaDAO;
  private final UsuarioDAO usuarioDAO;

  public CronogramaController(FrmCronogramaPagos vista)
  {
    this(vista, new PrestamoDAO(), new CronogramaDAO(), new UsuarioDAO());
  }

  public CronogramaController(FrmCronogramaPagos vista, PrestamoDAO prestamoDAO,
                CronogramaDAO cronogramaDAO, UsuarioDAO usuarioDAO)
  {
    this.vista = vista;
    this.prestamoDAO = prestamoDAO;
    this.cronogramaDAO = cronogramaDAO;
    this.usuarioDAO = usuarioDAO;
  }

  public void iniciar()
  {
    try
    {
      vista.mostrarPrestamos(prestamoDAO.listar());
    }
    catch (IllegalStateException excepcion)
    {
      vista.mostrarMensaje("No se pudieron cargar los préstamos: " + excepcion.getMessage(),
          "Error de base de datos", JOptionPane.ERROR_MESSAGE);
    }
  }

  public void seleccionar()
  {
    String codigo = vista.obtenerCodigoPrestamo();
    if (codigo.isEmpty())
    {
      vista.mostrarPrestamo(null);
      vista.limpiarCronograma();
      return;
    }
    try
    {
      Prestamo prestamo = prestamoDAO.buscarPorCodigo(codigo);
      vista.mostrarPrestamo(prestamo);
      if (prestamo == null)
      {
        vista.limpiarCronograma();
        vista.mostrarMensaje("El préstamo no se encuentra registrado.", "Validación",
            JOptionPane.WARNING_MESSAGE);
        return;
      }
      Cronograma guardado = cronogramaDAO.buscarPorPrestamo(prestamo);
      if (guardado == null)
      {
        vista.limpiarCronograma();
      }
      else
      {
        vista.mostrarCronograma(guardado);
      }
    }
    catch (IllegalStateException | SQLException excepcion)
    {
      vista.mostrarMensaje("No se pudo consultar el préstamo: " + excepcion.getMessage(),
          "Error de base de datos", JOptionPane.ERROR_MESSAGE);
    }
  }

  public void generar()
  {
    String codigo = vista.obtenerCodigoPrestamo();
    if (codigo.isEmpty())
    {
      vista.mostrarMensaje("Seleccione un préstamo registrado para generar su cronograma de pagos.",
          "Validación", JOptionPane.WARNING_MESSAGE);
      return;
    }
    try
    {
      validarAnalista();
      Prestamo prestamo = prestamoDAO.buscarPorCodigo(codigo);
      if (prestamo == null)
      {
        vista.mostrarMensaje("El préstamo no se encuentra registrado.", "Validación",
            JOptionPane.WARNING_MESSAGE);
        return;
      }
      Cronograma existente = cronogramaDAO.buscarPorPrestamo(prestamo);
      if (existente != null)
      {
        vista.mostrarCronograma(existente);
        vista.mostrarMensaje("El préstamo ya tiene un cronograma generado y no puede modificarse.",
            "Validación", JOptionPane.WARNING_MESSAGE);
        return;
      }
      ValidadorPrestamo.validarPuedeGenerarCronograma(prestamo);
      if (!vista.confirmar("¿Desea generar y guardar el cronograma de pagos del préstamo "
          + prestamo.getCodigo() + "?", "Generar cronograma"))
      {
        return;
      }

      Cronograma cronograma = CalculadoraCuotaFrancesa.generarCronograma(prestamo);
      cronogramaDAO.guardar(cronograma);

      vista.mostrarCronograma(cronograma);
      vista.mostrarMensaje("El cronograma de pagos fue generado correctamente. Código: "
          + cronograma.getCodigo(), "Cronograma", JOptionPane.INFORMATION_MESSAGE);
    }
    catch (CronogramaInconsistenteException excepcion)
    {
      vista.mostrarMensaje(excepcion.getMessage(), "Error en el cronograma",
          JOptionPane.ERROR_MESSAGE);
    }
    catch (IllegalArgumentException excepcion)
    {
      vista.mostrarMensaje(excepcion.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
    }
    catch (ArithmeticException | IllegalStateException | SQLException excepcion)
    {
      if (esFallaDeConexion(excepcion))
      {
        vista.mostrarMensaje(MENSAJE_SIN_CONEXION, "Advertencia", JOptionPane.WARNING_MESSAGE);
        return;
      }
      vista.mostrarMensaje("No fue posible generar el cronograma de pagos. Detalle: "
          + excepcion.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
    catch (RuntimeException excepcion)
    {
      vista.mostrarMensaje("Ocurrió un error inesperado durante el cálculo del cronograma. "
          + "No se guardó el cronograma. Detalle: " + excepcion.getMessage(),
          "Error", JOptionPane.ERROR_MESSAGE);
    }
  }

  /**
   * Indica si la excepción, o alguna de sus causas, es un error de conexión con la base de datos
   * (por ejemplo, el servidor no responde porque se perdió la red).
   */
  static boolean esFallaDeConexion(Throwable excepcion)
  {
    for (Throwable actual = excepcion; actual != null; actual = actual.getCause())
    {
      if (actual instanceof SQLException sql && sql.getSQLState() != null
          && sql.getSQLState().startsWith(CLASE_ERROR_CONEXION))
      {
        return true;
      }
    }
    return false;
  }

  private void validarAnalista() throws SQLException
  {
    Usuario usuario = Sesion.getUsuario();
    Usuario.validarSesionAutorizada(usuario);
    if (!usuarioDAO.estaAutorizado(usuario))
    {
      throw new IllegalArgumentException(
          "El usuario ya no está activo o no está autorizado como Analista de Crédito.");
    }
  }
}
