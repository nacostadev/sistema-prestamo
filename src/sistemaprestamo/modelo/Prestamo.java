package sistemaprestamo.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entidad préstamo financiero (HU-02 / HU-03): solo datos y consultas de estado.
 *
 * <p>Las reglas que antes vivían en esta clase se separaron por responsabilidad (CS-01, SO-01,
 * GR-04 del informe de análisis):
 * <ul>
 *   <li>{@link ValidadorPrestamo}: validaciones del registro (RN-02, RN-04, RN-05, RN-08) y de
 *       los datos para generar el cronograma (CP04 a CP08).</li>
 *   <li>{@link ElegibilidadCliente}: situación del cliente (RN-01 y RN-06).</li>
 *   <li>{@link CalculadoraCuotaFrancesa}: TEM, cuota fija y cronograma (método francés).</li>
 *   <li>{@link NombresPrestamo}: textos descriptivos de los códigos para mostrarlos.</li>
 * </ul>
 */
public class Prestamo
{

  public static final String ESTADO_VIGENTE = "Vigente";
  public static final String ESTADO_MOROSO = "Moroso";
  public static final String ESTADO_INCUMPLIMIENTO = "Incumplimiento";

  private static final BigDecimal PLAZO_MINIMO_ENTERO = BigDecimal.valueOf(Integer.MIN_VALUE);
  private static final BigDecimal PLAZO_MAXIMO_ENTERO = BigDecimal.valueOf(Integer.MAX_VALUE);

  private final NombresPrestamo nombres = new NombresPrestamo();

  private String codigo;
  private String clienteCodigo;
  private String tipoPrestamoCodigo;
  private BigDecimal montoSolicitado;
  private BigDecimal plazo;
  private BigDecimal tea;
  private String modalidadPagoCodigo;
  private LocalDate fechaDesembolso;
  private String monedaCodigo;
  private String garantiaCodigo;
  private String observaciones;
  private String descripcionDestino;
  private String estadoCodigo;
  private String estadoNombre;

  public boolean estaVigente()
  {
    return ESTADO_VIGENTE.equals(estadoNombre);
  }

  public boolean estaEnMora()
  {
    return ESTADO_MOROSO.equals(estadoNombre)
        || ESTADO_INCUMPLIMIENTO.equals(estadoNombre);
  }

  /** Nombres legibles del cliente, tipo, modalidad y moneda (los llena PrestamoDAO). */
  public NombresPrestamo getNombres()
  {
    return nombres;
  }

  // GETTERS Y SETTERS

  public String getCodigo()
  {
    return codigo;
  }

  public void setCodigo(String codigo)
  {
    this.codigo = codigo;
  }

  public String getClienteCodigo()
  {
    return clienteCodigo;
  }

  public void setClienteCodigo(String clienteCodigo)
  {
    this.clienteCodigo = clienteCodigo;
  }

  public String getTipoPrestamoCodigo()
  {
    return tipoPrestamoCodigo;
  }

  public void setTipoPrestamoCodigo(String tipoPrestamoCodigo)
  {
    this.tipoPrestamoCodigo = tipoPrestamoCodigo;
  }

  public BigDecimal getMontoSolicitado()
  {
    return montoSolicitado;
  }

  public void setMontoSolicitado(BigDecimal montoSolicitado)
  {
    this.montoSolicitado = montoSolicitado;
  }

  /** Plazo como número de cuotas, o 0 si el plazo no es un entero válido. */
  public int getPlazoCuotas()
  {
    return tienePlazoEntero() ? plazo.intValueExact() : 0;
  }

  public BigDecimal getPlazo()
  {
    return plazo;
  }

  public void setPlazo(BigDecimal plazo)
  {
    this.plazo = plazo;
  }

  /** true si el plazo existe, no tiene parte decimal y cabe en un entero. */
  public boolean tienePlazoEntero()
  {
    if (plazo == null || plazo.stripTrailingZeros().scale() > 0)
    {
      return false;
    }
    return plazo.compareTo(PLAZO_MINIMO_ENTERO) >= 0
        && plazo.compareTo(PLAZO_MAXIMO_ENTERO) <= 0;
  }

  public BigDecimal getTea()
  {
    return tea;
  }

  public void setTea(BigDecimal tea)
  {
    this.tea = tea;
  }

  public String getModalidadPagoCodigo()
  {
    return modalidadPagoCodigo;
  }

  public void setModalidadPagoCodigo(String modalidadPagoCodigo)
  {
    this.modalidadPagoCodigo = modalidadPagoCodigo;
  }

  public LocalDate getFechaDesembolso()
  {
    return fechaDesembolso;
  }

  public void setFechaDesembolso(LocalDate fechaDesembolso)
  {
    this.fechaDesembolso = fechaDesembolso;
  }

  public String getMonedaCodigo()
  {
    return monedaCodigo;
  }

  public void setMonedaCodigo(String monedaCodigo)
  {
    this.monedaCodigo = monedaCodigo;
  }

  public String getGarantiaCodigo()
  {
    return garantiaCodigo;
  }

  public void setGarantiaCodigo(String garantiaCodigo)
  {
    this.garantiaCodigo = garantiaCodigo;
  }

  public String getObservaciones()
  {
    return observaciones;
  }

  public void setObservaciones(String observaciones)
  {
    this.observaciones = observaciones;
  }

  public String getDescripcionDestino()
  {
    return descripcionDestino;
  }

  public void setDescripcionDestino(String descripcionDestino)
  {
    this.descripcionDestino = descripcionDestino;
  }

  public String getEstadoCodigo()
  {
    return estadoCodigo;
  }

  public void setEstadoCodigo(String estadoCodigo)
  {
    this.estadoCodigo = estadoCodigo;
  }

  public String getEstadoNombre()
  {
    return estadoNombre;
  }

  public void setEstadoNombre(String estadoNombre)
  {
    this.estadoNombre = estadoNombre;
  }

  @Override
  public String toString()
  {
    return codigo + " - " + nombres.getClienteNombre() + " (" + estadoNombre + ")";
  }
}
