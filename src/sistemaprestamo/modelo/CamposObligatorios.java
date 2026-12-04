package sistemaprestamo.modelo;

import java.util.List;

/**
 * Apoyo para acumular los campos obligatorios vacíos de un formulario y reportarlos en un
 * solo mensaje.
 */
final class CamposObligatorios
{

  private CamposObligatorios()
  {
    // Clase de utilidades: no se instancia.
  }

  /** Agrega el nombre del campo a la lista si el valor es nulo o solo tiene espacios. */
  static void agregarSiVacio(List<String> faltantes, String valor, String campo)
  {
    if (valor == null || valor.trim().isEmpty())
    {
      faltantes.add(campo);
    }
  }
}
