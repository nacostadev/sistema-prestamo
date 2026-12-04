package sistemaprestamo.modelo;

/**
 * Textos descriptivos que acompañan a los códigos de un {@link Cliente}: nombre del tipo de
 * documento y del estado civil.
 *
 * <p>No intervienen en ninguna regla de negocio; ClienteDAO los obtiene de los JOIN con los
 * catálogos y la vista los usa para mostrar el cliente.
 */
public class DescripcionesCliente
{

  private String tipoDocumentoNombre;
  private String estadoCivilNombre;

  public String getTipoDocumentoNombre()
  {
    return tipoDocumentoNombre;
  }

  public void setTipoDocumentoNombre(String tipoDocumentoNombre)
  {
    this.tipoDocumentoNombre = tipoDocumentoNombre;
  }

  public String getEstadoCivilNombre()
  {
    return estadoCivilNombre;
  }

  public void setEstadoCivilNombre(String estadoCivilNombre)
  {
    this.estadoCivilNombre = estadoCivilNombre;
  }
}
