package sistemaprestamo.persistencia;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Punto único de acceso a la base de datos SQL Server.
 * Usa autenticación integrada de Windows (integratedSecurity) y conexión cifrada.
 *
 * <p>El servidor y la base de datos no están fijos en el código; se leen, en este orden:
 * <ol>
 *   <li>Variables de entorno {@value #ENV_SERVIDOR} y {@value #ENV_BASE_DATOS}.</li>
 *   <li>Archivo local {@value #ARCHIVO_CONFIG} en la carpeta del proyecto
 *       (claves {@code db.servidor} y {@code db.baseDatos}). No se versiona;
 *       ver {@code conexion.properties.example}.</li>
 *   <li>Valores por defecto: {@value #SERVIDOR_POR_DEFECTO} / {@value #BASE_DATOS_POR_DEFECTO}.</li>
 * </ol>
 */
public final class Conexion {

    static final String ENV_SERVIDOR = "PRESTAMO_DB_SERVIDOR";
    static final String ENV_BASE_DATOS = "PRESTAMO_DB_BASE_DATOS";
    static final String ARCHIVO_CONFIG = "conexion.properties";
    static final String SERVIDOR_POR_DEFECTO = "localhost\\SQL2025";
    static final String BASE_DATOS_POR_DEFECTO = "BDGestionCliente";

    private static final Properties CONFIG_LOCAL = cargarConfigLocal();

    private Conexion() {
        // Clase de utilidades: no se instancia.
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(construirUrl());
    }

    static String construirUrl() {
        String servidor = leer(ENV_SERVIDOR, "db.servidor", SERVIDOR_POR_DEFECTO);
        String baseDatos = leer(ENV_BASE_DATOS, "db.baseDatos", BASE_DATOS_POR_DEFECTO);
        return "jdbc:sqlserver://" + servidor + ";"
                + "databaseName=" + baseDatos + ";"
                + "integratedSecurity=true;"
                + "encrypt=true;"
                + "trustServerCertificate=true;";
    }

    private static String leer(String variableEntorno, String clave, String porDefecto) {
        String valor = System.getenv(variableEntorno);
        if (valor == null || valor.isBlank()) {
            valor = CONFIG_LOCAL.getProperty(clave);
        }
        return (valor == null || valor.isBlank()) ? porDefecto : valor.trim();
    }

    private static Properties cargarConfigLocal() {
        Properties propiedades = new Properties();
        Path archivo = Path.of(ARCHIVO_CONFIG);
        if (Files.isRegularFile(archivo)) {
            try (Reader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
                propiedades.load(lector);
            } catch (IOException excepcion) {
                System.err.println("No se pudo leer " + archivo.toAbsolutePath()
                        + ": " + excepcion.getMessage() + ". Se usan los valores por defecto.");
            }
        }
        return propiedades;
    }

    /**
     * Calcula el siguiente código correlativo a partir del máximo registrado.
     * Ejemplo: con el prefijo "PR" devuelve "PR0001" si aún no hay registros.
     *
     * @param conexion  conexión abierta sobre la que se ejecuta la consulta
     * @param sqlMaximo consulta que devuelve el código máximo actual
     * @param prefijo   prefijo del código (por ejemplo "PR")
     * @param cifras    cantidad de dígitos del correlativo (por ejemplo 4)
     * @return el código siguiente con el prefijo y el relleno indicados
     */
    public static String siguienteCodigo(Connection conexion, String sqlMaximo,
                                         String prefijo, int cifras) throws SQLException {
        int siguiente = 1;
        try (PreparedStatement sentencia = conexion.prepareStatement(sqlMaximo);
             ResultSet resultado = sentencia.executeQuery()) {
            if (resultado.next()) {
                String codigoMaximo = resultado.getString(1);
                if (codigoMaximo != null) {
                    siguiente = Integer.parseInt(codigoMaximo.trim().substring(prefijo.length())) + 1;
                }
            }
        }
        return prefijo + String.format("%0" + cifras + "d", siguiente);
    }
}
