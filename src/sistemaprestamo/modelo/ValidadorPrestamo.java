package sistemaprestamo.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Validaciones de un {@link Prestamo}: datos del registro, condiciones del tipo de préstamo
 * y datos necesarios para generar el cronograma.
 *
 * <p>Las reglas que dependen de la fecha actual la reciben como parámetro: quien llama
 * (controlador o DAO) decide qué día es hoy, y las pruebas no dependen del reloj del sistema.
 */
public final class ValidadorPrestamo
{

  /** Días que se permite programar un desembolso a partir de hoy. */
  public static final int MAX_DIAS_PROGRAMACION_DESEMBOLSO = 30;

  public static final String MENSAJE_PLAZO_ENTERO =
      "El plazo debe ser un número entero positivo de cuotas "
      + "(sin decimales). No se generó el cronograma.";

  /** Decimales con los que se guarda el monto solicitado. */
  private static final int ESCALA_MONEDA = 2;

  /** Decimales con los que se guarda la TEA (fracción decimal, por ejemplo 0.2000). */
  private static final int ESCALA_TEA = 4;

  /** Longitud máxima de observaciones y descripción del destino (NVARCHAR(255)). */
  private static final int LONGITUD_MAXIMA_TEXTO = 255;

  private static final BigDecimal CIEN = new BigDecimal("100");

  private ValidadorPrestamo()
  {
    // Clase de utilidades: no se instancia.
  }

  /** Valida los datos del formulario de registro. */
  public static void validar(Prestamo prestamo, LocalDate fechaActual)
  {
    exigirCamposObligatorios(prestamo);

    validarFechaDesembolso(prestamo, fechaActual);

    if (!prestamo.tienePlazoEntero())
    {
      throw new IllegalArgumentException(MENSAJE_PLAZO_ENTERO);
    }

    // Se normaliza antes de validar para que un importe positivo que redondea
    // a cero (por ejemplo 0.001 con 2 decimales) no se acepte como válido.
    normalizarImportes(prestamo);
    exigirImportesPositivos(prestamo);

    validarLongitud(prestamo.getObservaciones(), "observaciones");
    validarLongitud(prestamo.getDescripcionDestino(), "descripción del destino del crédito");
  }

  /** La fecha de desembolso va de hoy hasta {@value #MAX_DIAS_PROGRAMACION_DESEMBOLSO} días después. */
  public static void validarFechaDesembolso(Prestamo prestamo, LocalDate fechaActual)
  {
    LocalDate fechaDesembolso = prestamo.getFechaDesembolso();

    if (fechaDesembolso == null)
    {
      throw new IllegalArgumentException(
          "Complete los campos obligatorios: fecha de desembolso.");
    }

    if (fechaDesembolso.isBefore(fechaActual))
    {
      throw new IllegalArgumentException(
          "La fecha de desembolso no puede ser anterior "
          + "a la fecha actual.");
    }

    if (fechaDesembolso.isAfter(
        fechaActual.plusDays(MAX_DIAS_PROGRAMACION_DESEMBOLSO)))
    {

      throw new IllegalArgumentException(
          "La fecha de desembolso no puede superar los "
          + MAX_DIAS_PROGRAMACION_DESEMBOLSO
          + " días posteriores a la fecha actual.");
    }
  }

  /** Primero valida plazo y TEA, después el monto. */
  public static void validarCondiciones(Prestamo prestamo, TipoPrestamo tipo)
  {
    validarPlazoYTasa(prestamo, tipo);
    validarMonto(prestamo, tipo);
  }

  /** El monto debe estar dentro de la política crediticia del tipo de préstamo. */
  public static void validarMonto(Prestamo prestamo, TipoPrestamo tipo)
  {

    exigirTipo(tipo);

    if (tipo.getMontoMinimo() == null
        || tipo.getMontoMaximo() == null)
    {

      throw new IllegalArgumentException(
          "No existe una política crediticia definida "
          + "para el tipo de préstamo.");
    }

    if (!montoCumple(prestamo, tipo))
    {
      throw new MontoInvalidoException(
          "El monto no es válido: debe estar entre "
          + tipo.getMontoMinimo()
          + " y " + tipo.getMontoMaximo() + ".");
    }
  }

  /** Plazo y TEA dentro de los límites del tipo de préstamo. */
  public static void validarPlazoYTasa(Prestamo prestamo, TipoPrestamo tipo)
  {

    exigirTipo(tipo);

    if (!plazoCumple(prestamo, tipo))
    {
      throw new IllegalArgumentException(
          "El plazo no cumple con las condiciones "
          + "del tipo de préstamo ("
          + tipo.getPlazoMinimo() + " a "
          + tipo.getPlazoMaximo() + " cuotas).");
    }

    if (!teaCumple(prestamo, tipo))
    {
      throw new IllegalArgumentException(
          "La TEA no cumple con las condiciones "
          + "del tipo de préstamo ("
          + comoPorcentaje(tipo.getTasaMinima())
          + " a "
          + comoPorcentaje(tipo.getTasaMaxima())
          + ").");
    }
  }

  public static boolean montoCumple(Prestamo prestamo, TipoPrestamo tipo)
  {

    BigDecimal monto = prestamo.getMontoSolicitado();

    return tipo.getMontoMinimo() != null
        && tipo.getMontoMaximo() != null
        && monto.compareTo(tipo.getMontoMinimo()) >= 0
        && monto.compareTo(tipo.getMontoMaximo()) <= 0;
  }

  public static boolean plazoCumple(Prestamo prestamo, TipoPrestamo tipo)
  {

    return prestamo.tienePlazoEntero()
        && prestamo.getPlazoCuotas() >= tipo.getPlazoMinimo()
        && prestamo.getPlazoCuotas() <= tipo.getPlazoMaximo();
  }

  public static boolean teaCumple(Prestamo prestamo, TipoPrestamo tipo)
  {

    BigDecimal tea = prestamo.getTea();

    return tea.compareTo(tipo.getTasaMinima()) >= 0
        && tea.compareTo(tipo.getTasaMaxima()) <= 0;
  }

  /** Valida los datos necesarios para generar el cronograma. */
  public static void validarPuedeGenerarCronograma(Prestamo prestamo)
  {

    if (!prestamo.estaVigente())
    {
      throw new IllegalArgumentException(
          "Solo se puede generar el cronograma "
          + "de un préstamo vigente.");
    }

    List<String> faltantes = datosFaltantesParaCronograma(prestamo);
    if (!faltantes.isEmpty())
    {
      throw new IllegalArgumentException(
          "Faltan datos obligatorios del préstamo: "
          + String.join(", ", faltantes)
          + ". No se generó el cronograma.");
    }

    if (!prestamo.tienePlazoEntero())
    {
      throw new IllegalArgumentException(MENSAJE_PLAZO_ENTERO);
    }

    if (prestamo.getMontoSolicitado().signum() <= 0
        || prestamo.getPlazo().signum() <= 0
        || prestamo.getTea().signum() <= 0)
    {

      throw new IllegalArgumentException(
          "Los datos del préstamo no son válidos "
          + "(monto, plazo o TEA). "
          + "No se generó el cronograma.");
    }
  }
  /** Datos que el cronograma necesita y que el préstamo no tiene, en el orden del mensaje. */
  private static List<String> datosFaltantesParaCronograma(Prestamo prestamo)
  {
    List<String> faltantes = new ArrayList<>();
    if (prestamo.getMontoSolicitado() == null)
    {
      faltantes.add("monto");
    }
    if (prestamo.getPlazo() == null)
    {
      faltantes.add("plazo");
    }
    if (prestamo.getTea() == null)
    {
      faltantes.add("TEA");
    }
    if (prestamo.getFechaDesembolso() == null)
    {
      faltantes.add("fecha de desembolso");
    }
    return faltantes;
  }


  /** Redondea el monto a 2 decimales y la TEA a 4, según la política del producto. */
  private static void normalizarImportes(Prestamo prestamo)
  {
    prestamo.setMontoSolicitado(
        prestamo.getMontoSolicitado().setScale(ESCALA_MONEDA, RoundingMode.HALF_UP));
    prestamo.setTea(prestamo.getTea().setScale(ESCALA_TEA, RoundingMode.HALF_UP));
  }

  /** Tras el redondeo, un importe positivo no puede haber quedado en cero. */
  private static void exigirImportesPositivos(Prestamo prestamo)
  {
    if (prestamo.getMontoSolicitado().signum() <= 0)
    {
      throw new IllegalArgumentException("El monto solicitado debe ser mayor que cero.");
    }
    if (prestamo.getTea().signum() <= 0)
    {
      throw new IllegalArgumentException("La TEA debe ser mayor que cero.");
    }
  }

  /** Acumula los campos obligatorios que faltan y lanza una sola excepción con el detalle. */
  private static void exigirCamposObligatorios(Prestamo prestamo)
  {
    List<String> faltantes = new ArrayList<>();

    CamposObligatorios.agregarSiVacio(faltantes, prestamo.getClienteCodigo(), "cliente");
    CamposObligatorios.agregarSiVacio(faltantes, prestamo.getTipoPrestamoCodigo(), "tipo de préstamo");

    if (prestamo.getMontoSolicitado() == null)
    {
      faltantes.add("monto solicitado");
    }

    if (prestamo.getPlazo() == null || prestamo.getPlazo().signum() <= 0)
    {
      faltantes.add("plazo (número de cuotas)");
    }

    if (prestamo.getTea() == null)
    {
      faltantes.add("TEA");
    }

    CamposObligatorios.agregarSiVacio(faltantes, prestamo.getModalidadPagoCodigo(), "modalidad de pago");

    if (prestamo.getFechaDesembolso() == null)
    {
      faltantes.add("fecha de desembolso");
    }

    CamposObligatorios.agregarSiVacio(faltantes, prestamo.getMonedaCodigo(), "moneda");

    if (!faltantes.isEmpty())
    {
      throw new IllegalArgumentException(
          "Complete los campos obligatorios: "
          + String.join(", ", faltantes) + ".");
    }
  }

  private static void exigirTipo(TipoPrestamo tipo)
  {

    if (tipo == null)
    {
      throw new IllegalArgumentException(
          "El tipo de préstamo seleccionado no está registrado.");
    }
  }

  private static String comoPorcentaje(BigDecimal fraccion)
  {

    return fraccion
        .multiply(CIEN)
        .stripTrailingZeros()
        .toPlainString() + " %";
  }

  private static void validarLongitud(String valor, String campo)
  {

    if (valor != null && valor.length() > LONGITUD_MAXIMA_TEXTO)
    {

      throw new IllegalArgumentException(
          "El campo '" + campo
          + "' no puede superar los " + LONGITUD_MAXIMA_TEXTO + " caracteres.");
    }
  }
}
