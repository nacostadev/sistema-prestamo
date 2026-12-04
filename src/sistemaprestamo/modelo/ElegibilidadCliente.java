package sistemaprestamo.modelo;

import java.util.List;

/**
 * Situación del cliente frente a un préstamo nuevo: cliente activo, sin mora y sin préstamo vigente.
 *
 * <p>La usan PrestamoController (antes de registrar) y PrestamoDAO (otra vez dentro de la
 * transacción de registro).
 */
public final class ElegibilidadCliente
{

  private ElegibilidadCliente()
  {
    // Clase de utilidades: no se instancia.
  }

  /**
   * Devuelve la advertencia que impide registrar un préstamo al cliente,
   * o null si el cliente es apto.
   */
  public static String obtenerRestriccionCliente(
      Cliente cliente, List<Prestamo> prestamosDelCliente)
  {

    if (cliente == null)
    {
      return "El cliente no existe en el sistema.";
    }

    String nombre = cliente.getApellidos()
        + ", " + cliente.getNombres();

    if (!cliente.estaActivo())
    {
      return "El cliente " + nombre
          + " se encuentra inactivo en el sistema. "
          + "No se permite registrar un nuevo préstamo.";
    }

    boolean tieneMorosidad = false;
    boolean tieneIncumplimiento = false;
    boolean tieneVigente = false;

    for (Prestamo existente : prestamosDelCliente)
    {

      String estado = existente.getEstadoNombre();

      if (Prestamo.ESTADO_INCUMPLIMIENTO.equals(estado))
      {
        tieneIncumplimiento = true;

      }
      else if (Prestamo.ESTADO_MOROSO.equals(estado))
      {
        tieneMorosidad = true;

      }
      else if (Prestamo.ESTADO_VIGENTE.equals(estado))
      {
        tieneVigente = true;
      }
    }

    if (tieneIncumplimiento)
    {
      return "El cliente " + nombre
          + " presenta un préstamo en estado de incumplimiento. "
          + "No se permite registrar un nuevo préstamo.";
    }

    if (tieneMorosidad)
    {
      return "El cliente " + nombre
          + " presenta un préstamo en estado de morosidad. "
          + "No se permite registrar un nuevo préstamo.";
    }

    if (tieneVigente)
    {
      return "El cliente " + nombre
          + " ya tiene un préstamo vigente. "
          + "Debe cancelarlo antes de solicitar uno nuevo.";
    }

    return null;
  }

  /** Lanza IllegalArgumentException con la restricción del cliente, si la hay. */
  public static void validarCliente(
      Cliente cliente, List<Prestamo> prestamosDelCliente)
  {

    String restriccion = obtenerRestriccionCliente(
        cliente, prestamosDelCliente);

    if (restriccion != null)
    {
      throw new IllegalArgumentException(restriccion);
    }
  }
}
