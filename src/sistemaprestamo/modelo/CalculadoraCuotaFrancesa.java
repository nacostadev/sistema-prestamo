package sistemaprestamo.modelo;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Cálculo financiero del método francés (HU-03), extraído de Prestamo según la
 * recomendación R8 del informe de análisis: TEM, cuota fija, interés y cronograma.
 */
public final class CalculadoraCuotaFrancesa
{

  private static final MathContext PRECISION =
      new MathContext(30, RoundingMode.HALF_UP);

  /** Decimales de los importes en moneda. */
  private static final int ESCALA_MONEDA = 2;

  /** Meses del año: exponente 1/12 de la conversión TEA a TEM. */
  private static final double MESES_POR_ANIO = 12.0;

  private CalculadoraCuotaFrancesa()
  {
    // Clase de utilidades: no se instancia.
  }

  /**
   * Calcula la Tasa Efectiva Mensual.
   * TEM = (1 + TEA)^(1/12) - 1.
   *
   * La TEA se representa como fracción decimal.
   * Ejemplo: 20 % = 0.20.
   */
  public static BigDecimal calcularTem(Prestamo prestamo)
  {
    BigDecimal tea = prestamo.getTea();

    if (tea == null)
    {
      throw new ArithmeticException(
          "No se pudo calcular la TEM: "
          + "la TEA no está definida.");
    }

    double tem = Math.pow(
        1.0 + tea.doubleValue(),
        1.0 / MESES_POR_ANIO) - 1.0;

    if (Double.isNaN(tem)
        || Double.isInfinite(tem)
        || tem <= 0)
    {

      throw new ArithmeticException(
          "No se pudo calcular la TEM con la TEA indicada.");
    }

    return BigDecimal.valueOf(tem);
  }

  /**
   * Calcula la cuota fija mensual mediante el método francés.
   */
  public static BigDecimal calcularCuotaFija(Prestamo prestamo)
  {

    if (prestamo.getMontoSolicitado() == null
        || !prestamo.tienePlazoEntero()
        || prestamo.getPlazoCuotas() <= 0)
    {

      throw new ArithmeticException(
          "No se pudo calcular la cuota: "
          + "monto o plazo no válidos.");
    }

    BigDecimal tem = calcularTem(prestamo);

    BigDecimal factor = BigDecimal.ONE
        .add(tem)
        .pow(prestamo.getPlazoCuotas(), PRECISION);

    BigDecimal denominador = factor.subtract(BigDecimal.ONE);

    if (denominador.signum() <= 0)
    {
      throw new ArithmeticException(
          "No se pudo calcular la cuota mensual.");
    }

    BigDecimal cuota = prestamo.getMontoSolicitado()
        .multiply(tem, PRECISION)
        .multiply(factor, PRECISION)
        .divide(denominador, PRECISION);

    cuota = cuota.setScale(
        ESCALA_MONEDA,
        RoundingMode.HALF_UP);

    if (cuota.signum() <= 0)
    {
      throw new ArithmeticException(
          "La cuota mensual calculada no es válida.");
    }

    return cuota;
  }

  /**
   * Calcula el interés mensual sobre el saldo anterior.
   */
  public static BigDecimal calcularInteres(Prestamo prestamo, BigDecimal saldoAnterior)
  {
    return saldoAnterior.multiply(calcularTem(prestamo), PRECISION)
        .setScale(ESCALA_MONEDA, RoundingMode.HALF_UP);
  }

  /**
   * Genera el cronograma de pagos.
   * CP02, CP03, CP09 y CP10.
   */
  public static Cronograma generarCronograma(Prestamo prestamo)
  {

    // Validar los datos del préstamo.
    ValidadorPrestamo.validarPuedeGenerarCronograma(prestamo);

    Cronograma cronograma = new Cronograma(prestamo);

    BigDecimal cuotaFija = calcularCuotaFija(prestamo);

    BigDecimal saldo = prestamo.getMontoSolicitado().setScale(
        ESCALA_MONEDA,
        RoundingMode.HALF_UP);

    int plazoCuotas = prestamo.getPlazoCuotas();

    for (int numero = 1; numero <= plazoCuotas; numero++)
    {

      BigDecimal interes = calcularInteres(prestamo, saldo);
      BigDecimal amortizacion;
      BigDecimal cuota;

      // Ajuste de la última cuota para cerrar el saldo en cero.
      if (numero == plazoCuotas)
      {

        amortizacion = saldo;
        cuota = interes.add(amortizacion);

      }
      else
      {

        amortizacion = cuotaFija.subtract(interes);
        cuota = cuotaFija;
      }

      BigDecimal saldoPendiente =
          saldo.subtract(amortizacion);

      cronograma.agregarCuota(
          new DetalleCronograma(
              numero,
              prestamo.getFechaDesembolso().plusMonths(numero),
              saldo,
              interes,
              amortizacion,
              cuota,
              saldoPendiente));

      saldo = saldoPendiente;
    }

    // CP10: impedir cronogramas inconsistentes.
    cronograma.validarConsistencia();

    return cronograma;
  }
}
