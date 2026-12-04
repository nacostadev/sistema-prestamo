package sistemaprestamo.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Reglas de validación de los datos de un {@link Cliente}: campos obligatorios, formato del
 * documento, nombres, edad, contacto e ingresos. Cada regla lanza IllegalArgumentException con el
 * mensaje que se muestra al usuario.
 */
public final class ValidadorCliente
{
  private static final String TIPO_DOCUMENTO_DNI = "TD01";
  private static final String TIPO_DOCUMENTO_PASAPORTE = "TD02";
  private static final String TIPO_DOCUMENTO_CARNET = "TD03";
  private static final String EXPRESION_NOMBRE = "^[\\p{L}]+(?:[ '’-][\\p{L}]+)*$";

  private static final int EDAD_MINIMA = 18;

  private static final String EXPRESION_DNI = "^\\d{8}$";
  /**
   * Correo: con UNICODE_CHARACTER_CLASS, \w aceptaría letras con tilde. La clase se escribe
   * de forma explícita para admitir solo caracteres ASCII.
   */
  private static final Pattern PATRON_CORREO = Pattern.compile(
      "^[A-Za-z0-9_.+-]+@([A-Za-z0-9_-]+\\.)++[A-Za-z0-9_-]+$", Pattern.UNICODE_CHARACTER_CLASS);
  private static final Pattern PATRON_PASAPORTE = Pattern.compile(
      "^[A-Za-z0-9]{6,12}$", Pattern.UNICODE_CHARACTER_CLASS);
  private static final String EXPRESION_TELEFONO = "^\\d{9}$";

  private ValidadorCliente()
  {
    // Clase de utilidades: no se instancia.
  }

  /** Valida todos los datos del cliente y les quita los espacios de los extremos. */
  public static void validar(Cliente cliente)
  {
    String faltantes = obtenerCamposObligatoriosFaltantes(cliente);
    if (!faltantes.isEmpty())
    {
      throw new IllegalArgumentException("Complete los campos obligatorios: " + faltantes + ".");
    }

    quitarEspacios(cliente);

    validarDocumento(cliente);
    validarNombres(cliente);
    validarFechaNacimiento(cliente);
    validarLongitud(cliente.getDireccion(), "dirección", 150);
    validarLongitud(cliente.getCondicionLaboral(), "condición laboral", 50);
    validarContacto(cliente);
    validarIngresos(cliente);
    validarLongitud(cliente.getNombreConyuge(), "nombre del cónyuge", 200);
    validarLongitud(cliente.getReferenciasPersonales(), "referencias personales", 255);
    validarLongitud(cliente.getObservaciones(), "observaciones", 255);
  }

  public static void validarDocumentoUnico(Cliente cliente, List<Cliente> clientesConElMismoDocumento)
  {
    for (Cliente existente : clientesConElMismoDocumento)
    {
      if (!Objects.equals(existente.getCodigo(), cliente.getCodigo()))
      {
        throw new IllegalArgumentException(
            "Ya existe un cliente registrado con ese número de documento.");
      }
    }
  }

  public static void validarRegistrado(Cliente clienteRegistrado)
  {
    if (clienteRegistrado == null)
    {
      throw new IllegalArgumentException("El cliente no está registrado en el sistema.");
    }
  }

  /** @param codigosEstadoPrestamos código de estado de cada préstamo del cliente (EP01...EP04) */
  public static void validarPuedeDesactivarse(List<String> codigosEstadoPrestamos)
  {
    for (String codigoEstado : codigosEstadoPrestamos)
    {
      if (Cliente.ESTADOS_QUE_IMPIDEN_DESACTIVAR.contains(codigoEstado))
      {
        throw new IllegalArgumentException(
            "No se puede desactivar al cliente porque tiene préstamos activos "
            + "o solicitudes de crédito en evaluación.");
      }
    }
  }

  static String obtenerCamposObligatoriosFaltantes(Cliente cliente)
  {
    List<String> faltantes = new ArrayList<>();
    CamposObligatorios.agregarSiVacio(faltantes, cliente.getTipoDocumentoCodigo(), "tipo de documento");
    CamposObligatorios.agregarSiVacio(faltantes, cliente.getNumeroDocumento(), "número de documento");
    CamposObligatorios.agregarSiVacio(faltantes, cliente.getNombres(), "nombres");
    CamposObligatorios.agregarSiVacio(faltantes, cliente.getApellidos(), "apellidos");
    if (cliente.getFechaNacimiento() == null)
    {
      faltantes.add("fecha de nacimiento");
    }
    CamposObligatorios.agregarSiVacio(faltantes, cliente.getEstadoCivilCodigo(), "estado civil");
    CamposObligatorios.agregarSiVacio(faltantes, cliente.getDireccion(), "dirección");
    CamposObligatorios.agregarSiVacio(faltantes, cliente.getTelefono(), "teléfono");
    CamposObligatorios.agregarSiVacio(faltantes, cliente.getCorreo(), "correo electrónico");
    CamposObligatorios.agregarSiVacio(faltantes, cliente.getCondicionLaboral(), "condición laboral");
    if (cliente.getNivelIngresos() == null)
    {
      faltantes.add("nivel de ingresos");
    }
    return String.join(", ", faltantes);
  }

  static void quitarEspacios(Cliente cliente)
  {
    cliente.setNumeroDocumento(cliente.getNumeroDocumento().trim());
    cliente.setNombres(cliente.getNombres().trim());
    cliente.setApellidos(cliente.getApellidos().trim());
    cliente.setDireccion(cliente.getDireccion().trim());
    cliente.setTelefono(cliente.getTelefono().trim());
    cliente.setCorreo(cliente.getCorreo().trim());
    cliente.setCondicionLaboral(cliente.getCondicionLaboral().trim());
    cliente.setNombreConyuge(sinEspaciosExtremos(cliente.getNombreConyuge()));
    cliente.setReferenciasPersonales(sinEspaciosExtremos(cliente.getReferenciasPersonales()));
    cliente.setObservaciones(sinEspaciosExtremos(cliente.getObservaciones()));
  }

  static void validarMayorDeEdad(Cliente cliente)
  {
    if (Period.between(cliente.getFechaNacimiento(), LocalDate.now()).getYears() < EDAD_MINIMA)
    {
      throw new IllegalArgumentException("El cliente debe ser mayor de edad (18 años o más).");
    }
  }

  static void validarDocumento(Cliente cliente)
  {
    String tipo = cliente.getTipoDocumentoCodigo();
    String numero = cliente.getNumeroDocumento();
    if (TIPO_DOCUMENTO_DNI.equals(tipo))
    {
      if (!numero.matches(EXPRESION_DNI))
      {
        throw new IllegalArgumentException("El DNI debe contener exactamente 8 dígitos.");
      }
    }
    else if (TIPO_DOCUMENTO_CARNET.equals(tipo))
    {
      if (!numero.matches("^[0-9]{9}$"))
      {
        throw new IllegalArgumentException(
            "El carné de extranjería debe contener exactamente 9 dígitos, sin letras ni espacios.");
      }
    }
    else if (TIPO_DOCUMENTO_PASAPORTE.equals(tipo))
    {
      if (!PATRON_PASAPORTE.matcher(numero).matches())
      {
        throw new IllegalArgumentException("El pasaporte debe contener entre 6 y 12 letras o números, sin espacios.");
      }
    }
    else
    {
      throw new IllegalArgumentException("Seleccione un tipo de documento válido.");
    }
  }

  static void validarLongitud(String valor, String campo, int maximo)
  {
    if (valor != null && valor.length() > maximo)
    {
      throw new IllegalArgumentException(
          "El campo '" + campo + "' no puede superar los " + maximo + " caracteres.");
    }
  }

  /** Longitud máxima y solo letras, primero en nombres y luego en apellidos. */
  private static void validarNombres(Cliente cliente)
  {
    validarLongitud(cliente.getNombres(), "nombres", 100);
    validarLongitud(cliente.getApellidos(), "apellidos", 100);
    if (!cliente.getNombres().matches(EXPRESION_NOMBRE))
    {
      throw new IllegalArgumentException("El campo Nombres solo permite letras.");
    }
    if (!cliente.getApellidos().matches(EXPRESION_NOMBRE))
    {
      throw new IllegalArgumentException("El campo Apellidos solo permite letras.");
    }
  }

  private static void validarFechaNacimiento(Cliente cliente)
  {
    if (cliente.getFechaNacimiento().isAfter(LocalDate.now()))
    {
      throw new IllegalArgumentException("La fecha de nacimiento no puede ser futura.");
    }
    validarMayorDeEdad(cliente);
  }

  private static void validarContacto(Cliente cliente)
  {
    if (!cliente.getTelefono().matches(EXPRESION_TELEFONO))
    {
      throw new IllegalArgumentException("El teléfono debe contener exactamente 9 dígitos.");
    }
    String correo = cliente.getCorreo();
    if (correo.length() > 100 || !PATRON_CORREO.matcher(correo).matches())
    {
      throw new IllegalArgumentException("El correo electrónico no tiene un formato válido.");
    }
  }

  private static void validarIngresos(Cliente cliente)
  {
    BigDecimal ingresos = cliente.getNivelIngresos();
    if (ingresos.compareTo(BigDecimal.ZERO) <= 0)
    {
      throw new IllegalArgumentException("Los ingresos mensuales deben ser mayores a cero.");
    }
    if (ingresos.scale() > 2 && ingresos.stripTrailingZeros().scale() > 2)
    {
      throw new IllegalArgumentException("Los ingresos mensuales admiten como máximo dos decimales.");
    }
  }

  private static String sinEspaciosExtremos(String valor)
  {
    return valor == null ? null : valor.trim();
  }
}
