package sistemaprestamo.modelo;

/**
 * Textos descriptivos que acompañan a los códigos de un {@link Prestamo}: nombre del cliente,
 * del tipo de préstamo y de la modalidad de pago, y símbolo de la moneda.
 *
 * <p>No intervienen en ninguna regla de negocio; PrestamoDAO los obtiene de los JOIN con los
 * catálogos y la vista los usa para mostrar el préstamo. Se separaron de Prestamo al dividir
 * la clase (regla de Sonar "Classes should not have too many methods").
 */
public class NombresPrestamo
{

  private String clienteNombre;
  private String tipoPrestamoNombre;
  private String modalidadPagoNombre;
  private String monedaSimbolo;

  public String getClienteNombre()
  {
    return clienteNombre;
  }

  public void setClienteNombre(String clienteNombre)
  {
    this.clienteNombre = clienteNombre;
  }

  public String getTipoPrestamoNombre()
  {
    return tipoPrestamoNombre;
  }

  public void setTipoPrestamoNombre(String tipoPrestamoNombre)
  {
    this.tipoPrestamoNombre = tipoPrestamoNombre;
  }

  public String getModalidadPagoNombre()
  {
    return modalidadPagoNombre;
  }

  public void setModalidadPagoNombre(String modalidadPagoNombre)
  {
    this.modalidadPagoNombre = modalidadPagoNombre;
  }

  public String getMonedaSimbolo()
  {
    return monedaSimbolo;
  }

  public void setMonedaSimbolo(String monedaSimbolo)
  {
    this.monedaSimbolo = monedaSimbolo;
  }
}
