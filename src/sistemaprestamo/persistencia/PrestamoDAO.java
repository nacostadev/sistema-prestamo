package sistemaprestamo.persistencia;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import sistemaprestamo.modelo.Cliente;
import sistemaprestamo.modelo.ElegibilidadCliente;
import sistemaprestamo.modelo.Prestamo;
import sistemaprestamo.modelo.TipoPrestamo;
import sistemaprestamo.modelo.ValidadorPrestamo;

/**
 * Acceso a datos de préstamos (HU-02 / HU-03).
 *
 * <p>No propaga excepciones verificadas: un {@link SQLException} se traduce a
 * {@link IllegalStateException} conservando el mensaje y la causa original.
 */
public class PrestamoDAO
{

  private static final String PREFIJO_CODIGO = "PR";
  private static final int CIFRAS_CODIGO = 4;

  private static final String SQL_MAXIMO_CODIGO = "SELECT MAX(PrestamosCodigo) FROM Prestamo.Prestamos";

  /** Fuerza el inicio de la transacción antes de pedir el bloqueo de aplicación. */
  private static final String SQL_INICIAR_TRANSACCION =
      "SELECT TOP (1) PrestamosCodigo FROM Prestamo.Prestamos";

  private static final String SQL_BLOQUEO_CODIGO = "{? = call sys.sp_getapplock(?, ?, ?, ?)}";
  private static final String RECURSO_BLOQUEO = "Prestamo.PrestamosCodigo";
  private static final int ESPERA_BLOQUEO_MS = 10000;
  private static final String MODO_BLOQUEO = "Exclusive";
  private static final String PROPIETARIO_BLOQUEO = "Transaction";

  // Posiciones de los parámetros de sys.sp_getapplock.
  private static final int PARAM_BLOQUEO_RESULTADO = 1;
  private static final int PARAM_BLOQUEO_RECURSO = 2;
  private static final int PARAM_BLOQUEO_MODO = 3;
  private static final int PARAM_BLOQUEO_PROPIETARIO = 4;
  private static final int PARAM_BLOQUEO_ESPERA = 5;

  // Posiciones de los parámetros de SQL_INSERTAR.
  private static final int PARAM_CODIGO = 1;
  private static final int PARAM_CLIENTE = 2;
  private static final int PARAM_TIPO_PRESTAMO = 3;
  private static final int PARAM_MONTO = 4;
  private static final int PARAM_PLAZO = 5;
  private static final int PARAM_TEA = 6;
  private static final int PARAM_MODALIDAD_PAGO = 7;
  private static final int PARAM_FECHA_DESEMBOLSO = 8;
  private static final int PARAM_MONEDA = 9;
  private static final int PARAM_GARANTIA = 10;
  private static final int PARAM_OBSERVACIONES = 11;
  private static final int PARAM_DESTINO = 12;
  private static final int PARAM_ESTADO = 13;

  /** Posición del único parámetro de las consultas filtradas. */
  private static final int PARAM_FILTRO = 1;

  private static final String SQL_INSERTAR =
      "INSERT INTO Prestamo.Prestamos "
      + "(PrestamosCodigo, ClientesCodigo, TiposPrestamoCodigo, PrestamosMontoSolicitado, "
      + "PrestamosPlazoCuotas, PrestamosTEA, ModalidadesPagoCodigo, PrestamosFechaDesembolso, "
      + "MonedasCodigo, GarantiasCodigo, PrestamosObservaciones, PrestamosDescripcionDestino, "
      + "EstadosPrestamoCodigo) "
      + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, "
      + "(SELECT EstadosPrestamoCodigo FROM Prestamo.EstadosPrestamo WHERE EstadosPrestamoNombre = ?))";

  private static final String SQL_CONSULTAR =
      "SELECT p.PrestamosCodigo, p.ClientesCodigo, c.ClientesApellidos, c.ClientesNombres, "
      + "p.TiposPrestamoCodigo, t.TiposPrestamoNombre, p.PrestamosMontoSolicitado, "
      + "p.PrestamosPlazoCuotas, p.PrestamosTEA, p.ModalidadesPagoCodigo, mp.ModalidadesPagoNombre, "
      + "p.PrestamosFechaDesembolso, p.MonedasCodigo, m.MonedasSimbolo, p.GarantiasCodigo, "
      + "p.PrestamosObservaciones, p.PrestamosDescripcionDestino, p.EstadosPrestamoCodigo, "
      + "e.EstadosPrestamoNombre "
      + "FROM Prestamo.Prestamos AS p "
      + "INNER JOIN Cliente.Clientes AS c ON c.ClientesCodigo = p.ClientesCodigo "
      + "INNER JOIN Prestamo.TiposPrestamo AS t ON t.TiposPrestamoCodigo = p.TiposPrestamoCodigo "
      + "INNER JOIN Prestamo.ModalidadesPago AS mp ON mp.ModalidadesPagoCodigo = p.ModalidadesPagoCodigo "
      + "INNER JOIN Prestamo.Monedas AS m ON m.MonedasCodigo = p.MonedasCodigo "
      + "INNER JOIN Prestamo.EstadosPrestamo AS e ON e.EstadosPrestamoCodigo = p.EstadosPrestamoCodigo ";

  private static final String SQL_LISTAR =
      SQL_CONSULTAR + "ORDER BY p.PrestamosCodigo";

  private static final String SQL_BUSCAR_POR_CODIGO =
      SQL_CONSULTAR + "WHERE p.PrestamosCodigo = ? ORDER BY p.PrestamosCodigo";

  private static final String SQL_LISTAR_POR_CLIENTE =
      SQL_CONSULTAR + "WHERE p.ClientesCodigo = ? ORDER BY p.PrestamosCodigo";

  /** Tipos de préstamo con su plazo, TEA (RN-05) y los límites de monto de su política crediticia (RN-04). */
  private static final String SQL_TIPOS_PRESTAMO =
      "SELECT t.TiposPrestamoCodigo, t.TiposPrestamoNombre, "
      + "t.TiposPrestamoPlazoMinimo, t.TiposPrestamoPlazoMaximo, "
      + "t.TiposPrestamoTasaMinima, t.TiposPrestamoTasaMaxima, "
      + "p.PoliticaCreditoMontoMinimo, p.PoliticaCreditoMontoMaximo "
      + "FROM Prestamo.TiposPrestamo AS t "
      + "LEFT JOIN Prestamo.PoliticaCredito AS p ON p.TiposPrestamoCodigo = t.TiposPrestamoCodigo ";

  private static final String SQL_CLIENTE =
      "SELECT ClientesApellidos, ClientesNombres, ClientesEstado "
      + "FROM Cliente.Clientes WHERE ClientesCodigo = ?";

  private static final String SQL_ESTADOS_PRESTAMOS_CLIENTE =
      "SELECT e.EstadosPrestamoNombre "
      + "FROM Prestamo.Prestamos AS p "
      + "INNER JOIN Prestamo.EstadosPrestamo AS e "
      + "ON e.EstadosPrestamoCodigo = p.EstadosPrestamoCodigo "
      + "WHERE p.ClientesCodigo = ?";

  /**
   * Registra el préstamo como Vigente dentro de una transacción.
   *
   * @return el código asignado al préstamo
   * @throws IllegalArgumentException si no se cumple una regla de negocio (RN-06, RN-08)
   * @throws IllegalStateException si ocurre un error de base de datos (CA-07)
   */
  public String registrar(Prestamo prestamo)
  {
    // RN-08: también bloquear inserciones que no pasen por PrestamoController.
    ValidadorPrestamo.validarFechaDesembolso(prestamo, LocalDate.now());

    try (Connection conexion = Conexion.getConnection())
    {
      conexion.setAutoCommit(false);
      return registrarEnTransaccion(conexion, prestamo);
    }
    catch (SQLException excepcion)
    {
      throw errorDeBaseDeDatos(excepcion);
    }
  }

  private String registrarEnTransaccion(Connection conexion, Prestamo prestamo)
  {
    try
    {
      iniciarTransaccion(conexion);
      bloquearCodigoPrestamo(conexion);

      // Comprobar de nuevo antes de insertar, dentro de la transacción.
      // No depender solamente de la selección realizada en el formulario.
      validarSituacionClienteEnTransaccion(conexion, prestamo.getClienteCodigo());

      String codigo = Conexion.siguienteCodigo(
          conexion, SQL_MAXIMO_CODIGO, PREFIJO_CODIGO, CIFRAS_CODIGO);

      // RN-08: última verificación antes del INSERT, también si cambió el día.
      ValidadorPrestamo.validarFechaDesembolso(prestamo, LocalDate.now());
      insertar(conexion, prestamo, codigo);

      conexion.commit();
      prestamo.setCodigo(codigo);
      return codigo;
    }
    catch (SQLException excepcion)
    {
      IllegalStateException error = errorDeBaseDeDatos(excepcion);
      revertir(conexion, error);
      throw error;
    }
    catch (RuntimeException excepcion)
    {
      revertir(conexion, excepcion);
      throw excepcion;
    }
  }

  /** Traduce el error de JDBC sin perder el mensaje ni la causa original. */
  private static IllegalStateException errorDeBaseDeDatos(SQLException excepcion)
  {
    return new IllegalStateException(excepcion.getMessage(), excepcion);
  }

  /** Fuerza el inicio de la transacción (owner "Transaction" de sp_getapplock). */
  private static void iniciarTransaccion(Connection conexion) throws SQLException
  {
    try (PreparedStatement sentencia = conexion.prepareStatement(SQL_INICIAR_TRANSACCION))
    {
      sentencia.execute();
    }
  }

  /** Bloqueo exclusivo del correlativo para evitar códigos duplicados con registros simultáneos. */
  private static void bloquearCodigoPrestamo(Connection conexion) throws SQLException
  {
    try (CallableStatement bloqueo = conexion.prepareCall(SQL_BLOQUEO_CODIGO))
    {
      bloqueo.registerOutParameter(PARAM_BLOQUEO_RESULTADO, Types.INTEGER);
      bloqueo.setString(PARAM_BLOQUEO_RECURSO, RECURSO_BLOQUEO);
      bloqueo.setString(PARAM_BLOQUEO_MODO, MODO_BLOQUEO);
      bloqueo.setString(PARAM_BLOQUEO_PROPIETARIO, PROPIETARIO_BLOQUEO);
      bloqueo.setInt(PARAM_BLOQUEO_ESPERA, ESPERA_BLOQUEO_MS);
      bloqueo.execute();

      int resultado = bloqueo.getInt(PARAM_BLOQUEO_RESULTADO);
      if (resultado < 0)
      {
        throw new IllegalStateException("No se pudo obtener el bloqueo. Código: " + resultado);
      }
    }
  }

  private void insertar(Connection conexion, Prestamo prestamo, String codigo) throws SQLException
  {
    try (PreparedStatement sentencia = conexion.prepareStatement(SQL_INSERTAR))
    {
      sentencia.setString(PARAM_CODIGO, codigo);
      sentencia.setString(PARAM_CLIENTE, prestamo.getClienteCodigo());
      sentencia.setString(PARAM_TIPO_PRESTAMO, prestamo.getTipoPrestamoCodigo());
      sentencia.setBigDecimal(PARAM_MONTO, prestamo.getMontoSolicitado());
      sentencia.setInt(PARAM_PLAZO, prestamo.getPlazoCuotas());
      sentencia.setBigDecimal(PARAM_TEA, prestamo.getTea());
      sentencia.setString(PARAM_MODALIDAD_PAGO, prestamo.getModalidadPagoCodigo());
      sentencia.setDate(PARAM_FECHA_DESEMBOLSO, java.sql.Date.valueOf(prestamo.getFechaDesembolso()));
      sentencia.setString(PARAM_MONEDA, prestamo.getMonedaCodigo());
      asignarOpcional(sentencia, PARAM_GARANTIA, prestamo.getGarantiaCodigo());
      asignarOpcional(sentencia, PARAM_OBSERVACIONES, prestamo.getObservaciones());
      asignarOpcional(sentencia, PARAM_DESTINO, prestamo.getDescripcionDestino());
      sentencia.setString(PARAM_ESTADO, Prestamo.ESTADO_VIGENTE);

      int filas = sentencia.executeUpdate();
      if (filas != 1)
      {
        throw new IllegalStateException("No se pudo insertar el préstamo.");
      }
    }
  }

  private static void revertir(Connection conexion, RuntimeException excepcion)
  {
    try
    {
      conexion.rollback();
    }
    catch (SQLException errorRollback)
    {
      excepcion.addSuppressed(errorRollback);
    }
  }

  /** Segunda validación de cliente bajo la transacción de registro. */
  private void validarSituacionClienteEnTransaccion(Connection conexion, String codigoCliente)
      throws SQLException
  {
    Cliente cliente = null;
    try (PreparedStatement sentencia = conexion.prepareStatement(SQL_CLIENTE))
    {
      sentencia.setString(PARAM_FILTRO, codigoCliente);
      try (ResultSet resultado = sentencia.executeQuery())
      {
        if (resultado.next())
        {
          cliente = new Cliente();
          cliente.setCodigo(codigoCliente);
          cliente.setApellidos(resultado.getString("ClientesApellidos"));
          cliente.setNombres(resultado.getString("ClientesNombres"));
          cliente.setEstado(resultado.getString("ClientesEstado").trim());
        }
      }
    }

    List<Prestamo> prestamos = new ArrayList<>();
    try (PreparedStatement sentencia = conexion.prepareStatement(SQL_ESTADOS_PRESTAMOS_CLIENTE))
    {
      sentencia.setString(PARAM_FILTRO, codigoCliente);
      try (ResultSet resultado = sentencia.executeQuery())
      {
        while (resultado.next())
        {
          Prestamo anterior = new Prestamo();
          anterior.setEstadoNombre(resultado.getString("EstadosPrestamoNombre"));
          prestamos.add(anterior);
        }
      }
    }
    ElegibilidadCliente.validarCliente(cliente, prestamos);
  }

  public List<Prestamo> listar()
  {
    return consultar(SQL_LISTAR, null);
  }

  public Prestamo buscarPorCodigo(String codigoPrestamo)
  {
    List<Prestamo> encontrados = consultar(SQL_BUSCAR_POR_CODIGO, codigoPrestamo);
    return encontrados.isEmpty() ? null : encontrados.get(0);
  }

  public List<Prestamo> listarPorCliente(String codigoCliente)
  {
    return consultar(SQL_LISTAR_POR_CLIENTE, codigoCliente);
  }

  public TipoPrestamo buscarTipoPrestamo(String codigoTipo)
  {
    try (Connection conexion = Conexion.getConnection();
        PreparedStatement sentencia = conexion.prepareStatement(
            SQL_TIPOS_PRESTAMO + "WHERE t.TiposPrestamoCodigo = ?"))
    {
      sentencia.setString(PARAM_FILTRO, codigoTipo);
      try (ResultSet resultado = sentencia.executeQuery())
      {
        return resultado.next() ? mapearTipo(resultado) : null;
      }
    }
    catch (SQLException excepcion)
    {
      throw errorDeBaseDeDatos(excepcion);
    }
  }

  public List<TipoPrestamo> listarTiposPrestamo()
  {
    List<TipoPrestamo> tipos = new ArrayList<>();
    try (Connection conexion = Conexion.getConnection();
        PreparedStatement sentencia = conexion.prepareStatement(
            SQL_TIPOS_PRESTAMO + "ORDER BY t.TiposPrestamoCodigo");
        ResultSet resultado = sentencia.executeQuery())
    {
      while (resultado.next())
      {
        tipos.add(mapearTipo(resultado));
      }
    }
    catch (SQLException excepcion)
    {
      throw errorDeBaseDeDatos(excepcion);
    }
    return tipos;
  }

  private TipoPrestamo mapearTipo(ResultSet resultado) throws SQLException
  {
    return new TipoPrestamo(
        resultado.getString("TiposPrestamoCodigo").trim(),
        resultado.getString("TiposPrestamoNombre"),
        resultado.getInt("TiposPrestamoPlazoMinimo"),
        resultado.getInt("TiposPrestamoPlazoMaximo"),
        resultado.getBigDecimal("TiposPrestamoTasaMinima"),
        resultado.getBigDecimal("TiposPrestamoTasaMaxima"),
        resultado.getBigDecimal("PoliticaCreditoMontoMinimo"),
        resultado.getBigDecimal("PoliticaCreditoMontoMaximo"));
  }

  private List<Prestamo> consultar(String sql, String valor)
  {
    List<Prestamo> prestamos = new ArrayList<>();
    try (Connection conexion = Conexion.getConnection();
        PreparedStatement sentencia = conexion.prepareStatement(sql))
    {
      if (valor != null)
      {
        sentencia.setString(PARAM_FILTRO, valor);
      }
      try (ResultSet resultado = sentencia.executeQuery())
      {
        while (resultado.next())
        {
          prestamos.add(mapearPrestamo(resultado));
        }
      }
    }
    catch (SQLException excepcion)
    {
      throw errorDeBaseDeDatos(excepcion);
    }
    return prestamos;
  }

  private void asignarOpcional(PreparedStatement sentencia, int posicion, String valor)
      throws SQLException
  {
    if (valor == null || valor.trim().isEmpty())
    {
      sentencia.setNull(posicion, Types.NVARCHAR);
    }
    else
    {
      sentencia.setString(posicion, valor.trim());
    }
  }

  private Prestamo mapearPrestamo(ResultSet resultado) throws SQLException
  {
    Prestamo prestamo = new Prestamo();
    prestamo.setCodigo(resultado.getString("PrestamosCodigo").trim());
    prestamo.setClienteCodigo(resultado.getString("ClientesCodigo").trim());
    prestamo.getNombres().setClienteNombre(resultado.getString("ClientesNombres") + " "
        + resultado.getString("ClientesApellidos"));
    prestamo.setTipoPrestamoCodigo(resultado.getString("TiposPrestamoCodigo").trim());
    prestamo.getNombres().setTipoPrestamoNombre(resultado.getString("TiposPrestamoNombre"));
    prestamo.setMontoSolicitado(resultado.getBigDecimal("PrestamosMontoSolicitado"));
    prestamo.setPlazo(resultado.getBigDecimal("PrestamosPlazoCuotas"));
    prestamo.setTea(resultado.getBigDecimal("PrestamosTEA"));
    prestamo.setModalidadPagoCodigo(resultado.getString("ModalidadesPagoCodigo").trim());
    prestamo.getNombres().setModalidadPagoNombre(resultado.getString("ModalidadesPagoNombre"));
    java.sql.Date fechaDesembolso = resultado.getDate("PrestamosFechaDesembolso");
    prestamo.setFechaDesembolso(fechaDesembolso == null ? null : fechaDesembolso.toLocalDate());
    prestamo.setMonedaCodigo(resultado.getString("MonedasCodigo").trim());
    prestamo.getNombres().setMonedaSimbolo(resultado.getString("MonedasSimbolo"));
    String garantia = resultado.getString("GarantiasCodigo");
    prestamo.setGarantiaCodigo(garantia == null ? null : garantia.trim());
    prestamo.setObservaciones(resultado.getString("PrestamosObservaciones"));
    prestamo.setDescripcionDestino(resultado.getString("PrestamosDescripcionDestino"));
    prestamo.setEstadoCodigo(resultado.getString("EstadosPrestamoCodigo").trim());
    prestamo.setEstadoNombre(resultado.getString("EstadosPrestamoNombre"));
    return prestamo;
  }
}
