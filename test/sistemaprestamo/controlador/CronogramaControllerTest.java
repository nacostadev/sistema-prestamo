package sistemaprestamo.controlador;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.sql.SQLException;
import org.junit.Test;

public class CronogramaControllerTest
{
  /** SQLState que devuelve el driver de SQL Server cuando se pierde el enlace con el servidor. */
  private static final String SIN_ENLACE = "08S01";

  @Test
  public void testEsFallaDeConexion_SQLExceptionDeConexion()
  {
    assertTrue("Un SQLState de clase 08 es un error de conexión",
        CronogramaController.esFallaDeConexion(new SQLException("enlace caído", SIN_ENLACE)));
  }

  @Test
  public void testEsFallaDeConexion_EnvueltaPorElDAO()
  {
    SQLException causa = new SQLException("enlace caído", SIN_ENLACE);
    assertTrue("PrestamoDAO envuelve la SQLException en IllegalStateException",
        CronogramaController.esFallaDeConexion(new IllegalStateException(causa.getMessage(), causa)));
  }

  @Test
  public void testEsFallaDeConexion_OtroErrorSql()
  {
    assertFalse("Una violación de restricción no es un error de conexión",
        CronogramaController.esFallaDeConexion(new SQLException("duplicado", "23000")));
  }

  @Test
  public void testEsFallaDeConexion_SinSqlState()
  {
    assertFalse("Una SQLException sin SQLState no se trata como error de conexión",
        CronogramaController.esFallaDeConexion(new SQLException("sin estado")));
  }

  @Test
  public void testEsFallaDeConexion_ErrorQueNoEsSql()
  {
    assertFalse("Un error de cálculo no es un error de conexión",
        CronogramaController.esFallaDeConexion(new ArithmeticException("división entre cero")));
  }
}
