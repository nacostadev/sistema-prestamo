package sistemaprestamo.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

public class Cronograma
{

  private String codigo;
  private final Prestamo prestamo;
  private final List<DetalleCronograma> detalle = new ArrayList<>();

  public Cronograma(Prestamo prestamo)
  {
    this.prestamo = prestamo;
  }

  public String getCodigo()
  {
    return codigo;
  }

  public void setCodigo(String codigo)
  {
    this.codigo = codigo;
  }

  public Prestamo getPrestamo()
  {
    return prestamo;
  }

  public List<DetalleCronograma> getDetalle()
  {
    return Collections.unmodifiableList(detalle);
  }

  public static Cronograma reconstruir(
      String codigo, Prestamo prestamo,
      List<DetalleCronograma> cuotas)
  {

    Cronograma cronograma = new Cronograma(prestamo);
    cronograma.codigo = codigo;
    cronograma.detalle.addAll(cuotas);
    return cronograma;
  }

  void agregarCuota(DetalleCronograma cuota)
  {
    detalle.add(cuota);
  }

  public BigDecimal calcularTotalAmortizado()
  {
    return sumarImportes(DetalleCronograma::getAmortizacion);
  }

  public BigDecimal calcularTotalIntereses()
  {
    return sumarImportes(DetalleCronograma::getInteres);
  }

  public BigDecimal calcularTotalPagado()
  {
    return sumarImportes(DetalleCronograma::getCuota);
  }

  /** Suma los importes indicados ignorando las cuotas sin valor. */
  private BigDecimal sumarImportes(Function<DetalleCronograma, BigDecimal> importe)
  {
    BigDecimal total = BigDecimal.ZERO;

    for (DetalleCronograma cuota : detalle)
    {
      BigDecimal valor = importe.apply(cuota);
      if (valor != null)
      {
        total = total.add(valor);
      }
    }

    return total;
  }

  /** true si el cronograma puede devolverse o guardarse. */
  public boolean esConsistente()
  {
    return obtenerErrorConsistencia() == null;
  }

  /** Devuelve el motivo del rechazo, o null si el cronograma es consistente. */
  public String obtenerErrorConsistencia()
  {
    if (!datosPrestamoPermitenValidar())
    {
      return "Los datos del préstamo no permiten validar el cronograma.";
    }
    if (detalle.size() != prestamo.getPlazoCuotas())
    {
      return "La cantidad de cuotas no coincide con el plazo del préstamo.";
    }

    BigDecimal monto = prestamo.getMontoSolicitado();
    BigDecimal saldo = monto;
    BigDecimal totalAmortizado = BigDecimal.ZERO;
    for (int i = 0; i < detalle.size(); i++)
    {
      DetalleCronograma cuota = detalle.get(i);
      String error = obtenerErrorCuota(cuota, i + 1, saldo);
      if (error != null)
      {
        return error;
      }
      totalAmortizado = totalAmortizado.add(cuota.getAmortizacion());
      saldo = cuota.getSaldoPendiente();
    }

    if (totalAmortizado.compareTo(monto) != 0)
    {
      return "El total de amortizaciones no coincide con el monto del préstamo.";
    }
    if (saldo.signum() != 0)
    {
      return "El saldo pendiente final no es cero.";
    }
    return null;
  }

  private boolean datosPrestamoPermitenValidar()
  {
    return prestamo != null
        && importeValido(prestamo.getMontoSolicitado())
        && prestamo.getMontoSolicitado().signum() > 0
        && prestamo.tienePlazoEntero()
        && prestamo.getPlazoCuotas() > 0
        && prestamo.getFechaDesembolso() != null;
  }

  /**
   * Revisa una cuota del detalle: su número, su fecha de vencimiento (un mes por cuota desde el
   * desembolso), que sus importes cuadren y que su saldo anterior sea el saldo esperado.
   *
   * @return el mensaje del primer error encontrado, o null si la cuota es consistente
   */
  private String obtenerErrorCuota(DetalleCronograma cuota, int numero, BigDecimal saldoEsperado)
  {
    if (cuota == null || cuota.getNumeroCuota() != numero)
    {
      return "La numeración de las cuotas es incorrecta.";
    }
    if (!prestamo.getFechaDesembolso().plusMonths(numero).equals(cuota.getFechaVencimiento()))
    {
      return "La fecha de vencimiento de la cuota " + numero + " es incorrecta.";
    }
    if (!cuotaCuadra(cuota))
    {
      return "Los importes de la cuota " + numero + " son inconsistentes.";
    }
    if (cuota.getSaldoAnterior().compareTo(saldoEsperado) != 0)
    {
      return "El saldo anterior de la cuota " + numero + " no coincide con el saldo esperado.";
    }
    return null;
  }


  /**
   * Comprueba la integridad matemática de una cuota,
   * sin tolerancia de un céntimo.
   */
  private boolean cuotaCuadra(DetalleCronograma cuota)
  {

    if (!importeValido(cuota.getSaldoAnterior())
        || !importeValido(cuota.getInteres())
        || !importeValido(cuota.getAmortizacion())
        || !importeValido(cuota.getCuota())
        || !importeValido(cuota.getSaldoPendiente()))
    {

      return false;
    }

    return cuota.getSaldoAnterior()
          .subtract(cuota.getAmortizacion())
          .compareTo(cuota.getSaldoPendiente()) == 0

        && cuota.getInteres()
          .add(cuota.getAmortizacion())
          .compareTo(cuota.getCuota()) == 0;
  }

  private boolean importeValido(BigDecimal importe)
  {

    return importe != null
        && importe.signum() >= 0
        && importe.stripTrailingZeros().scale() <= 2;
  }

  /** Lanza CronogramaInconsistenteException si el cronograma no es consistente. */
  public void validarConsistencia()
  {

    String error = obtenerErrorConsistencia();

    if (error != null)
    {

      throw new CronogramaInconsistenteException(
          error + " No se guardó el cronograma.");
    }
  }
}
