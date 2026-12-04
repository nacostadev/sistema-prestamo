package sistemaprestamo.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class Cliente
{

  public static final String ESTADO_ACTIVO = "A";
  public static final String ESTADO_INACTIVO = "I";

  public static final List<ItemCatalogo> TIPOS_DOCUMENTO = List.of(
      new ItemCatalogo("TD01", "DNI"),
      new ItemCatalogo("TD02", "Pasaporte"),
      new ItemCatalogo("TD03", "Carnet de Extranjería"));
  public static final List<ItemCatalogo> ESTADOS_CIVILES = List.of(
      new ItemCatalogo("EC01", "Soltero(a)"),
      new ItemCatalogo("EC02", "Casado(a)"),
      new ItemCatalogo("EC03", "Divorciado(a)"),
      new ItemCatalogo("EC04", "Viudo(a)"),
      new ItemCatalogo("EC05", "Conviviente"));

  /**
   * Estados de préstamo que impiden desactivar al cliente: préstamos activos (vigente, moroso
   * o en incumplimiento) y solicitudes de crédito en evaluación.
   */
  public static final List<String> ESTADOS_QUE_IMPIDEN_DESACTIVAR = List.of(
      "EP01",   // Vigente
      "EP02",   // Moroso
      "EP03",   // Incumplimiento
      "EP04");  // En evaluación

  private String codigo;
  private String tipoDocumentoCodigo;
  private String numeroDocumento;
  private String apellidos;
  private String nombres;
  private LocalDate fechaNacimiento;
  private String estadoCivilCodigo;
  private String direccion;
  private String telefono;
  private String correo;
  private String condicionLaboral;
  private BigDecimal nivelIngresos;
  private String nombreConyuge;
  private String referenciasPersonales;
  private String observaciones;
  private String estado;
  private final DescripcionesCliente descripciones = new DescripcionesCliente();

  public boolean estaActivo()
  {
    return ESTADO_ACTIVO.equals(estado);
  }

  public String getCodigo()
  {
    return codigo;
  }

  public void setCodigo(String codigo)
  {
    this.codigo = codigo;
  }

  public String getTipoDocumentoCodigo()
  {
    return tipoDocumentoCodigo;
  }

  public void setTipoDocumentoCodigo(String tipoDocumentoCodigo)
  {
    this.tipoDocumentoCodigo = tipoDocumentoCodigo;
  }

  public String getNumeroDocumento()
  {
    return numeroDocumento;
  }

  public void setNumeroDocumento(String numeroDocumento)
  {
    this.numeroDocumento = numeroDocumento;
  }

  public String getApellidos()
  {
    return apellidos;
  }

  public void setApellidos(String apellidos)
  {
    this.apellidos = apellidos;
  }

  public String getNombres()
  {
    return nombres;
  }

  public void setNombres(String nombres)
  {
    this.nombres = nombres;
  }

  public LocalDate getFechaNacimiento()
  {
    return fechaNacimiento;
  }

  public void setFechaNacimiento(LocalDate fechaNacimiento)
  {
    this.fechaNacimiento = fechaNacimiento;
  }

  public String getEstadoCivilCodigo()
  {
    return estadoCivilCodigo;
  }

  public void setEstadoCivilCodigo(String estadoCivilCodigo)
  {
    this.estadoCivilCodigo = estadoCivilCodigo;
  }

  public String getDireccion()
  {
    return direccion;
  }

  public void setDireccion(String direccion)
  {
    this.direccion = direccion;
  }

  public String getTelefono()
  {
    return telefono;
  }

  public void setTelefono(String telefono)
  {
    this.telefono = telefono;
  }

  public String getCorreo()
  {
    return correo;
  }

  public void setCorreo(String correo)
  {
    this.correo = correo;
  }

  public String getCondicionLaboral()
  {
    return condicionLaboral;
  }

  public void setCondicionLaboral(String condicionLaboral)
  {
    this.condicionLaboral = condicionLaboral;
  }

  public BigDecimal getNivelIngresos()
  {
    return nivelIngresos;
  }

  public void setNivelIngresos(BigDecimal nivelIngresos)
  {
    this.nivelIngresos = nivelIngresos;
  }

  public String getNombreConyuge()
  {
    return nombreConyuge;
  }

  public void setNombreConyuge(String nombreConyuge)
  {
    this.nombreConyuge = nombreConyuge;
  }

  public String getReferenciasPersonales()
  {
    return referenciasPersonales;
  }

  public void setReferenciasPersonales(String referenciasPersonales)
  {
    this.referenciasPersonales = referenciasPersonales;
  }

  public String getObservaciones()
  {
    return observaciones;
  }

  public void setObservaciones(String observaciones)
  {
    this.observaciones = observaciones;
  }

  public String getEstado()
  {
    return estado;
  }

  public void setEstado(String estado)
  {
    this.estado = estado;
  }

  /** Nombres del tipo de documento y del estado civil, que se leen de los catálogos. */
  public DescripcionesCliente getDescripciones()
  {
    return descripciones;
  }

  @Override
  public String toString()
  {
    return codigo + " - " + nombres + " " + apellidos + " (" + numeroDocumento + ")";
  }
}
