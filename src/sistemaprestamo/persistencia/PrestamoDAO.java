package sistemaprestamo.persistencia;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import sistemaprestamo.modelo.Cliente;
import sistemaprestamo.modelo.Prestamo;
import sistemaprestamo.modelo.TipoPrestamo;

public class PrestamoDAO {

    private static final String PREFIJO_CODIGO = "PR";
    private static final int CIFRAS_CODIGO = 4;

    private static final String SQL_MAXIMO_CODIGO = "SELECT MAX(PrestamosCodigo) FROM Prestamo.Prestamos";

    /** Fuerza el inicio de la transacción antes de pedir el bloqueo de aplicación. */
    private static final String SQL_INICIAR_TRANSACCION =
            "SELECT TOP (1) PrestamosCodigo FROM Prestamo.Prestamos";

    private static final String SQL_BLOQUEO_CODIGO = "{? = call sys.sp_getapplock(?, ?, ?, ?)}";
    private static final String RECURSO_BLOQUEO = "Prestamo.PrestamosCodigo";
    private static final int ESPERA_BLOQUEO_MS = 10000;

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

    public String registrar(Prestamo prestamo) throws SQLException {
        // RN-08: también bloquear inserciones que no pasen por PrestamoController.
        prestamo.validarFechaDesembolso();

        try (Connection conexion = Conexion.getConnection()) {
            conexion.setAutoCommit(false);
            try {
                iniciarTransaccion(conexion);
                bloquearCodigoPrestamo(conexion);

                // Comprobar de nuevo antes de insertar, dentro de la transacción.
                // No depender solamente de la selección realizada en el formulario.
                validarSituacionClienteEnTransaccion(conexion, prestamo.getClienteCodigo());

                String codigo = Conexion.siguienteCodigo(
                        conexion, SQL_MAXIMO_CODIGO, PREFIJO_CODIGO, CIFRAS_CODIGO);

                // RN-08: última verificación antes del INSERT, también si cambió el día.
                prestamo.validarFechaDesembolso();
                insertar(conexion, prestamo, codigo);

                conexion.commit();
                prestamo.setCodigo(codigo);
                return codigo;
            } catch (SQLException | RuntimeException excepcion) {
                revertir(conexion, excepcion);
                throw excepcion;
            }
        }
    }

    /** Fuerza el inicio de la transacción (owner "Transaction" de sp_getapplock). */
    private void iniciarTransaccion(Connection conexion) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(SQL_INICIAR_TRANSACCION)) {
            sentencia.execute();
        }
    }

    /** Bloqueo exclusivo del correlativo para evitar códigos duplicados con registros simultáneos. */
    private void bloquearCodigoPrestamo(Connection conexion) throws SQLException {
        try (CallableStatement bloqueo = conexion.prepareCall(SQL_BLOQUEO_CODIGO)) {
            bloqueo.registerOutParameter(1, Types.INTEGER);
            bloqueo.setString(2, RECURSO_BLOQUEO);
            bloqueo.setString(3, "Exclusive");
            bloqueo.setString(4, "Transaction");
            bloqueo.setInt(5, ESPERA_BLOQUEO_MS);
            bloqueo.execute();

            int resultado = bloqueo.getInt(1);
            if (resultado < 0) {
                throw new SQLException("No se pudo obtener el bloqueo. Código: " + resultado);
            }
        }
    }

    private void insertar(Connection conexion, Prestamo prestamo, String codigo) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(SQL_INSERTAR)) {
            sentencia.setString(1, codigo);
            sentencia.setString(2, prestamo.getClienteCodigo());
            sentencia.setString(3, prestamo.getTipoPrestamoCodigo());
            sentencia.setBigDecimal(4, prestamo.getMontoSolicitado());
            sentencia.setInt(5, prestamo.getPlazoCuotas());
            sentencia.setBigDecimal(6, prestamo.getTea());
            sentencia.setString(7, prestamo.getModalidadPagoCodigo());
            sentencia.setDate(8, java.sql.Date.valueOf(prestamo.getFechaDesembolso()));
            sentencia.setString(9, prestamo.getMonedaCodigo());
            asignarOpcional(sentencia, 10, prestamo.getGarantiaCodigo());
            asignarOpcional(sentencia, 11, prestamo.getObservaciones());
            asignarOpcional(sentencia, 12, prestamo.getDescripcionDestino());
            sentencia.setString(13, Prestamo.ESTADO_VIGENTE);

            int filas = sentencia.executeUpdate();
            if (filas != 1) {
                throw new SQLException("No se pudo insertar el préstamo.");
            }
        }
    }

    private void revertir(Connection conexion, Exception excepcion) {
        try {
            conexion.rollback();
        } catch (SQLException errorRollback) {
            excepcion.addSuppressed(errorRollback);
        }
    }

    /** Segunda validación de cliente bajo la transacción de registro. */
    private void validarSituacionClienteEnTransaccion(Connection conexion, String codigoCliente)
            throws SQLException {
        Cliente cliente = null;
        try (PreparedStatement sentencia = conexion.prepareStatement(SQL_CLIENTE)) {
            sentencia.setString(1, codigoCliente);
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    cliente = new Cliente();
                    cliente.setCodigo(codigoCliente);
                    cliente.setApellidos(resultado.getString("ClientesApellidos"));
                    cliente.setNombres(resultado.getString("ClientesNombres"));
                    cliente.setEstado(resultado.getString("ClientesEstado").trim());
                }
            }
        }

        List<Prestamo> prestamos = new ArrayList<>();
        try (PreparedStatement sentencia = conexion.prepareStatement(SQL_ESTADOS_PRESTAMOS_CLIENTE)) {
            sentencia.setString(1, codigoCliente);
            try (ResultSet resultado = sentencia.executeQuery()) {
                while (resultado.next()) {
                    Prestamo anterior = new Prestamo();
                    anterior.setEstadoNombre(resultado.getString("EstadosPrestamoNombre"));
                    prestamos.add(anterior);
                }
            }
        }
        new Prestamo().validarCliente(cliente, prestamos);
    }

    public List<Prestamo> listar() throws SQLException {
        return consultar(SQL_LISTAR, null);
    }

    public Prestamo buscarPorCodigo(String codigoPrestamo) throws SQLException {
        List<Prestamo> encontrados = consultar(SQL_BUSCAR_POR_CODIGO, codigoPrestamo);
        return encontrados.isEmpty() ? null : encontrados.get(0);
    }

    public List<Prestamo> listarPorCliente(String codigoCliente) throws SQLException {
        return consultar(SQL_LISTAR_POR_CLIENTE, codigoCliente);
    }

    public TipoPrestamo buscarTipoPrestamo(String codigoTipo) throws SQLException {
        try (Connection conexion = Conexion.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(
                     SQL_TIPOS_PRESTAMO + "WHERE t.TiposPrestamoCodigo = ?")) {
            sentencia.setString(1, codigoTipo);
            try (ResultSet resultado = sentencia.executeQuery()) {
                return resultado.next() ? mapearTipo(resultado) : null;
            }
        }
    }

    public List<TipoPrestamo> listarTiposPrestamo() throws SQLException {
        List<TipoPrestamo> tipos = new ArrayList<>();
        try (Connection conexion = Conexion.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(
                     SQL_TIPOS_PRESTAMO + "ORDER BY t.TiposPrestamoCodigo");
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                tipos.add(mapearTipo(resultado));
            }
        }
        return tipos;
    }

    private TipoPrestamo mapearTipo(ResultSet resultado) throws SQLException {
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

    private List<Prestamo> consultar(String sql, String valor) throws SQLException {
        List<Prestamo> prestamos = new ArrayList<>();
        try (Connection conexion = Conexion.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            if (valor != null) {
                sentencia.setString(1, valor);
            }
            try (ResultSet resultado = sentencia.executeQuery()) {
                while (resultado.next()) {
                    prestamos.add(mapearPrestamo(resultado));
                }
            }
        }
        return prestamos;
    }

    private void asignarOpcional(PreparedStatement sentencia, int posicion, String valor)
            throws SQLException {
        if (valor == null || valor.trim().isEmpty()) {
            sentencia.setNull(posicion, Types.NVARCHAR);
        } else {
            sentencia.setString(posicion, valor.trim());
        }
    }

    private Prestamo mapearPrestamo(ResultSet resultado) throws SQLException {
        Prestamo prestamo = new Prestamo();
        prestamo.setCodigo(resultado.getString("PrestamosCodigo").trim());
        prestamo.setClienteCodigo(resultado.getString("ClientesCodigo").trim());
        prestamo.setClienteNombre(resultado.getString("ClientesNombres") + " "
                + resultado.getString("ClientesApellidos"));
        prestamo.setTipoPrestamoCodigo(resultado.getString("TiposPrestamoCodigo").trim());
        prestamo.setTipoPrestamoNombre(resultado.getString("TiposPrestamoNombre"));
        prestamo.setMontoSolicitado(resultado.getBigDecimal("PrestamosMontoSolicitado"));
        prestamo.setPlazo(resultado.getBigDecimal("PrestamosPlazoCuotas"));
        prestamo.setTea(resultado.getBigDecimal("PrestamosTEA"));
        prestamo.setModalidadPagoCodigo(resultado.getString("ModalidadesPagoCodigo").trim());
        prestamo.setModalidadPagoNombre(resultado.getString("ModalidadesPagoNombre"));
        java.sql.Date fechaDesembolso = resultado.getDate("PrestamosFechaDesembolso");
        prestamo.setFechaDesembolso(fechaDesembolso == null ? null : fechaDesembolso.toLocalDate());
        prestamo.setMonedaCodigo(resultado.getString("MonedasCodigo").trim());
        prestamo.setMonedaSimbolo(resultado.getString("MonedasSimbolo"));
        String garantia = resultado.getString("GarantiasCodigo");
        prestamo.setGarantiaCodigo(garantia == null ? null : garantia.trim());
        prestamo.setObservaciones(resultado.getString("PrestamosObservaciones"));
        prestamo.setDescripcionDestino(resultado.getString("PrestamosDescripcionDestino"));
        prestamo.setEstadoCodigo(resultado.getString("EstadosPrestamoCodigo").trim());
        prestamo.setEstadoNombre(resultado.getString("EstadosPrestamoNombre"));
        return prestamo;
    }
}
