package sistemaprestamo.modelo;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Prestamo {

    public static final String ESTADO_VIGENTE = "Vigente";
    public static final String ESTADO_MOROSO = "Moroso";
    public static final String ESTADO_INCUMPLIMIENTO = "Incumplimiento";

    private static final MathContext PRECISION =
            new MathContext(30, RoundingMode.HALF_UP);

    private static final int ESCALA_MONEDA = 2;
    private static final BigDecimal PLAZO_MINIMO_ENTERO = BigDecimal.valueOf(Integer.MIN_VALUE);
    private static final BigDecimal PLAZO_MAXIMO_ENTERO = BigDecimal.valueOf(Integer.MAX_VALUE);
    /** RN-08 (propuesta): días que se permite programar un desembolso nuevo. */
    public static final int MAX_DIAS_PROGRAMACION_DESEMBOLSO = 30;

    public static final String MENSAJE_PLAZO_ENTERO =
            "El plazo debe ser un número entero positivo de cuotas "
            + "(sin decimales). No se generó el cronograma.";

    private String codigo;
    private String clienteCodigo;
    private String clienteNombre;
    private String tipoPrestamoCodigo;
    private String tipoPrestamoNombre;
    private BigDecimal montoSolicitado;
    private BigDecimal plazo;
    private BigDecimal tea;
    private String modalidadPagoCodigo;
    private String modalidadPagoNombre;
    private LocalDate fechaDesembolso;
    private String monedaCodigo;
    private String monedaSimbolo;
    private String garantiaCodigo;
    private String observaciones;
    private String descripcionDestino;
    private String estadoCodigo;
    private String estadoNombre;

    public Prestamo() {
    }

    public boolean estaVigente() {
        return ESTADO_VIGENTE.equals(estadoNombre);
    }

    public boolean estaEnMora() {
        return ESTADO_MOROSO.equals(estadoNombre)
                || ESTADO_INCUMPLIMIENTO.equals(estadoNombre);
    }

    // GETTERS Y SETTERS

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getClienteCodigo() {
        return clienteCodigo;
    }

    public void setClienteCodigo(String clienteCodigo) {
        this.clienteCodigo = clienteCodigo;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getTipoPrestamoCodigo() {
        return tipoPrestamoCodigo;
    }

    public void setTipoPrestamoCodigo(String tipoPrestamoCodigo) {
        this.tipoPrestamoCodigo = tipoPrestamoCodigo;
    }

    public String getTipoPrestamoNombre() {
        return tipoPrestamoNombre;
    }

    public void setTipoPrestamoNombre(String tipoPrestamoNombre) {
        this.tipoPrestamoNombre = tipoPrestamoNombre;
    }

    public BigDecimal getMontoSolicitado() {
        return montoSolicitado;
    }

    public void setMontoSolicitado(BigDecimal montoSolicitado) {
        this.montoSolicitado = montoSolicitado;
    }

    public int getPlazoCuotas() {
        return tienePlazoEntero() ? plazo.intValueExact() : 0;
    }

    public void setPlazoCuotas(int plazoCuotas) {
        this.plazo = BigDecimal.valueOf(plazoCuotas);
    }

    public BigDecimal getPlazo() {
        return plazo;
    }

    public void setPlazo(BigDecimal plazo) {
        this.plazo = plazo;
    }

    /** true si el plazo existe, no tiene parte decimal y cabe en un entero. */
    public boolean tienePlazoEntero() {
        if (plazo == null || plazo.stripTrailingZeros().scale() > 0) {
            return false;
        }
        return plazo.compareTo(PLAZO_MINIMO_ENTERO) >= 0
                && plazo.compareTo(PLAZO_MAXIMO_ENTERO) <= 0;
    }

    public BigDecimal getTea() {
        return tea;
    }

    public void setTea(BigDecimal tea) {
        this.tea = tea;
    }

    public String getModalidadPagoCodigo() {
        return modalidadPagoCodigo;
    }

    public void setModalidadPagoCodigo(String modalidadPagoCodigo) {
        this.modalidadPagoCodigo = modalidadPagoCodigo;
    }

    public String getModalidadPagoNombre() {
        return modalidadPagoNombre;
    }

    public void setModalidadPagoNombre(String modalidadPagoNombre) {
        this.modalidadPagoNombre = modalidadPagoNombre;
    }

    public LocalDate getFechaDesembolso() {
        return fechaDesembolso;
    }

    public void setFechaDesembolso(LocalDate fechaDesembolso) {
        this.fechaDesembolso = fechaDesembolso;
    }

    public String getMonedaCodigo() {
        return monedaCodigo;
    }

    public void setMonedaCodigo(String monedaCodigo) {
        this.monedaCodigo = monedaCodigo;
    }

    public String getMonedaSimbolo() {
        return monedaSimbolo;
    }

    public void setMonedaSimbolo(String monedaSimbolo) {
        this.monedaSimbolo = monedaSimbolo;
    }

    public String getGarantiaCodigo() {
        return garantiaCodigo;
    }

    public void setGarantiaCodigo(String garantiaCodigo) {
        this.garantiaCodigo = garantiaCodigo;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public String getDescripcionDestino() {
        return descripcionDestino;
    }

    public void setDescripcionDestino(String descripcionDestino) {
        this.descripcionDestino = descripcionDestino;
    }

    public String getEstadoCodigo() {
        return estadoCodigo;
    }

    public void setEstadoCodigo(String estadoCodigo) {
        this.estadoCodigo = estadoCodigo;
    }

    public String getEstadoNombre() {
        return estadoNombre;
    }

    public void setEstadoNombre(String estadoNombre) {
        this.estadoNombre = estadoNombre;
    }

    @Override
    public String toString() {
        return codigo + " - " + clienteNombre + " (" + estadoNombre + ")";
    }

    public void validar() {
        exigirCamposObligatorios();

        // RN-08: evitar registrar desembolsos con fechas pasadas o demasiado futuras.
        validarFechaDesembolso();

        if (!tienePlazoEntero()) {
            throw new IllegalArgumentException(MENSAJE_PLAZO_ENTERO);
        }

        // RN-02: normalizar antes de validar, para que un importe positivo que redondea
        // a cero (por ejemplo 0.001 con 2 decimales) no se acepte como válido.
        normalizarImportes();
        exigirImportesPositivos();

        validarLongitud(observaciones, "observaciones");
        validarLongitud(descripcionDestino, "descripción del destino del crédito");
    }

    /** Redondea el monto a 2 decimales y la TEA a 4, según la política del producto. */
    private void normalizarImportes() {
        montoSolicitado = montoSolicitado.setScale(2, RoundingMode.HALF_UP);
        tea = tea.setScale(4, RoundingMode.HALF_UP);
    }

    /** Tras el redondeo, un importe positivo no puede haber quedado en cero. */
    private void exigirImportesPositivos() {
        if (montoSolicitado.signum() <= 0) {
            throw new IllegalArgumentException("El monto solicitado debe ser mayor que cero.");
        }
        if (tea.signum() <= 0) {
            throw new IllegalArgumentException("La TEA debe ser mayor que cero.");
        }
    }

    /** Acumula los campos obligatorios que faltan y lanza una sola excepción con el detalle. */
    private void exigirCamposObligatorios() {
        List<String> faltantes = new ArrayList<>();

        agregarSiVacio(faltantes, clienteCodigo, "cliente");
        agregarSiVacio(faltantes, tipoPrestamoCodigo, "tipo de préstamo");

        if (montoSolicitado == null) {
            faltantes.add("monto solicitado");
        }

        if (plazo == null || plazo.signum() <= 0) {
            faltantes.add("plazo (número de cuotas)");
        }

        if (tea == null) {
            faltantes.add("TEA");
        }

        agregarSiVacio(faltantes, modalidadPagoCodigo, "modalidad de pago");

        if (fechaDesembolso == null) {
            faltantes.add("fecha de desembolso");
        }

        agregarSiVacio(faltantes, monedaCodigo, "moneda");

        if (!faltantes.isEmpty()) {
            throw new IllegalArgumentException(
                    "Complete los campos obligatorios: "
                    + String.join(", ", faltantes) + ".");
        }
    }

    public void validarFechaDesembolso() {
        validarFechaDesembolso(LocalDate.now());
    }

    void validarFechaDesembolso(LocalDate fechaActual) {

        if (fechaDesembolso == null) {
            throw new IllegalArgumentException(
                    "Complete los campos obligatorios: fecha de desembolso.");
        }

        if (fechaDesembolso.isBefore(fechaActual)) {
            throw new IllegalArgumentException(
                    "La fecha de desembolso no puede ser anterior "
                    + "a la fecha actual.");
        }

        if (fechaDesembolso.isAfter(
                fechaActual.plusDays(MAX_DIAS_PROGRAMACION_DESEMBOLSO))) {

            throw new IllegalArgumentException(
                    "La fecha de desembolso no puede superar los "
                    + MAX_DIAS_PROGRAMACION_DESEMBOLSO
                    + " días posteriores a la fecha actual.");
        }
    }

    // VALIDACIONES DEL CLIENTE

    public static String obtenerRestriccionCliente(
            Cliente cliente, List<Prestamo> prestamosDelCliente) {

        if (cliente == null) {
            return "El cliente no existe en el sistema.";
        }

        String nombre = cliente.getApellidos()
                + ", " + cliente.getNombres();

        if (!cliente.estaActivo()) {
            return "El cliente " + nombre
                    + " se encuentra inactivo en el sistema. "
                    + "No se permite registrar un nuevo préstamo.";
        }

        boolean tieneMorosidad = false;
        boolean tieneIncumplimiento = false;
        boolean tieneVigente = false;

        for (Prestamo existente : prestamosDelCliente) {

            String estado = existente.getEstadoNombre();

            if (ESTADO_INCUMPLIMIENTO.equals(estado)) {
                tieneIncumplimiento = true;

            } else if (ESTADO_MOROSO.equals(estado)) {
                tieneMorosidad = true;

            } else if (ESTADO_VIGENTE.equals(estado)) {
                tieneVigente = true;
            }
        }

        if (tieneIncumplimiento) {
            return "El cliente " + nombre
                    + " presenta un préstamo en estado de incumplimiento. "
                    + "No se permite registrar un nuevo préstamo.";
        }

        if (tieneMorosidad) {
            return "El cliente " + nombre
                    + " presenta un préstamo en estado de morosidad. "
                    + "No se permite registrar un nuevo préstamo.";
        }

        if (tieneVigente) {
            return "El cliente " + nombre
                    + " ya tiene un préstamo vigente. "
                    + "Debe cancelarlo antes de solicitar uno nuevo.";
        }

        return null;
    }

    public void validarCliente(
            Cliente cliente, List<Prestamo> prestamosDelCliente) {

        String restriccion = obtenerRestriccionCliente(
                cliente, prestamosDelCliente);

        if (restriccion != null) {
            throw new IllegalArgumentException(restriccion);
        }
    }

    public void validarCondiciones(TipoPrestamo tipo) {
        validarPlazoYTasa(tipo);
        validarMonto(tipo);
    }

    public void validarMonto(TipoPrestamo tipo) {

        exigirTipo(tipo);

        if (tipo.getMontoMinimo() == null
                || tipo.getMontoMaximo() == null) {

            throw new IllegalArgumentException(
                    "No existe una política crediticia definida "
                    + "para el tipo de préstamo.");
        }

        if (!montoCumple(tipo)) {
            throw new MontoInvalidoException(
                    "El monto no es válido: debe estar entre "
                    + tipo.getMontoMinimo()
                    + " y " + tipo.getMontoMaximo() + ".");
        }
    }

    public void validarPlazoYTasa(TipoPrestamo tipo) {

        exigirTipo(tipo);

        if (!plazoCumple(tipo)) {
            throw new IllegalArgumentException(
                    "El plazo no cumple con las condiciones "
                    + "del tipo de préstamo ("
                    + tipo.getPlazoMinimo() + " a "
                    + tipo.getPlazoMaximo() + " cuotas).");
        }

        if (!teaCumple(tipo)) {
            throw new IllegalArgumentException(
                    "La TEA no cumple con las condiciones "
                    + "del tipo de préstamo ("
                    + comoPorcentaje(tipo.getTasaMinima())
                    + " a "
                    + comoPorcentaje(tipo.getTasaMaxima())
                    + ").");
        }
    }

    public boolean montoCumple(TipoPrestamo tipo) {

        return tipo.getMontoMinimo() != null
                && tipo.getMontoMaximo() != null
                && montoSolicitado.compareTo(
                        tipo.getMontoMinimo()) >= 0
                && montoSolicitado.compareTo(
                        tipo.getMontoMaximo()) <= 0;
    }

    public boolean plazoCumple(TipoPrestamo tipo) {

        return tienePlazoEntero()
                && getPlazoCuotas() >= tipo.getPlazoMinimo()
                && getPlazoCuotas() <= tipo.getPlazoMaximo();
    }

    public boolean teaCumple(TipoPrestamo tipo) {

        return tea.compareTo(tipo.getTasaMinima()) >= 0
                && tea.compareTo(tipo.getTasaMaxima()) <= 0;
    }

    private void exigirTipo(TipoPrestamo tipo) {

        if (tipo == null) {
            throw new IllegalArgumentException(
                    "El tipo de préstamo seleccionado no está registrado.");
        }
    }

    // =====================================================
    // HU03: GENERAR CRONOGRAMA DE PAGOS
    // =====================================================

    /**
     * Valida los datos necesarios para generar el cronograma.
     * CP04, CP05, CP06, CP07 y CP08.
     */
    public void validarPuedeGenerarCronograma() {

        // CP04: préstamo no vigente.
        if (!estaVigente()) {
            throw new IllegalArgumentException(
                    "Solo se puede generar el cronograma "
                    + "de un préstamo vigente.");
        }

        // CP08: datos obligatorios vacíos.
        List<String> faltantes = new ArrayList<>();

        if (montoSolicitado == null) {
            faltantes.add("monto");
        }

        if (plazo == null) {
            faltantes.add("plazo");
        }

        if (tea == null) {
            faltantes.add("TEA");
        }

        if (fechaDesembolso == null) {
            faltantes.add("fecha de desembolso");
        }

        if (!faltantes.isEmpty()) {
            throw new IllegalArgumentException(
                    "Faltan datos obligatorios del préstamo: "
                    + String.join(", ", faltantes)
                    + ". No se generó el cronograma.");
        }

        // CP06: plazo decimal.
        if (!tienePlazoEntero()) {
            throw new IllegalArgumentException(MENSAJE_PLAZO_ENTERO);
        }

        // CP05 y CP07: valores iguales o menores a cero.
        if (montoSolicitado.signum() <= 0
                || plazo.signum() <= 0
                || tea.signum() <= 0) {

            throw new IllegalArgumentException(
                    "Los datos del préstamo no son válidos "
                    + "(monto, plazo o TEA). "
                    + "No se generó el cronograma.");
        }
    }

    /**
     * Calcula la Tasa Efectiva Mensual.
     * TEM = (1 + TEA)^(1/12) - 1.
     *
     * La TEA se representa como fracción decimal.
     * Ejemplo: 20 % = 0.20.
     */
    public BigDecimal calcularTem() {
        if (tea == null) {
            throw new ArithmeticException(
                    "No se pudo calcular la TEM: "
                    + "la TEA no está definida.");
        }

        double tem = Math.pow(
                1.0 + tea.doubleValue(),
                1.0 / 12.0) - 1.0;

        if (Double.isNaN(tem)
                || Double.isInfinite(tem)
                || tem <= 0) {

            throw new ArithmeticException(
                    "No se pudo calcular la TEM con la TEA indicada.");
        }

        return BigDecimal.valueOf(tem);
    }

    /**
     * Calcula la cuota fija mensual mediante el método francés.
     */
    public BigDecimal calcularCuotaFija() {

        if (montoSolicitado == null
                || !tienePlazoEntero()
                || getPlazoCuotas() <= 0) {

            throw new ArithmeticException(
                    "No se pudo calcular la cuota: "
                    + "monto o plazo no válidos.");
        }

        BigDecimal tem = calcularTem();

        BigDecimal factor = BigDecimal.ONE
                .add(tem)
                .pow(getPlazoCuotas(), PRECISION);

        BigDecimal denominador = factor.subtract(BigDecimal.ONE);

        if (denominador.signum() <= 0) {
            throw new ArithmeticException(
                    "No se pudo calcular la cuota mensual.");
        }

        BigDecimal cuota = montoSolicitado
                .multiply(tem, PRECISION)
                .multiply(factor, PRECISION)
                .divide(denominador, PRECISION);

        cuota = cuota.setScale(
                ESCALA_MONEDA,
                RoundingMode.HALF_UP);

        if (cuota.signum() <= 0) {
            throw new ArithmeticException(
                    "La cuota mensual calculada no es válida.");
        }

        return cuota;
    }

    /**
     * Calcula el interés mensual sobre el saldo anterior.
     */
    public BigDecimal calcularInteres(BigDecimal saldoAnterior) {
        return saldoAnterior.multiply(calcularTem(), PRECISION).setScale(ESCALA_MONEDA, RoundingMode.HALF_UP);
    }

    /**
     * Genera el cronograma de pagos.
     * CP02, CP03, CP09 y CP10.
     */
    public Cronograma generarCronograma() {

        // Validar los datos del préstamo.
        validarPuedeGenerarCronograma();

        Cronograma cronograma = new Cronograma(this);

        BigDecimal cuotaFija = calcularCuotaFija();

        BigDecimal saldo = montoSolicitado.setScale(
                ESCALA_MONEDA,
                RoundingMode.HALF_UP);

        int plazoCuotas = getPlazoCuotas();

        for (int numero = 1; numero <= plazoCuotas; numero++) {

            BigDecimal interes = calcularInteres(saldo);
            BigDecimal amortizacion;
            BigDecimal cuota;

            // Ajuste de la última cuota para cerrar el saldo en cero.
            if (numero == plazoCuotas) {

                amortizacion = saldo;
                cuota = interes.add(amortizacion);

            } else {

                amortizacion = cuotaFija.subtract(interes);
                cuota = cuotaFija;
            }

            BigDecimal saldoPendiente =
                    saldo.subtract(amortizacion);

            cronograma.agregarCuota(
                    new DetalleCronograma(
                            numero,
                            fechaDesembolso.plusMonths(numero),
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

    // MÉTODOS AUXILIARES

    private String comoPorcentaje(BigDecimal fraccion) {

        return fraccion
                .multiply(new BigDecimal("100"))
                .stripTrailingZeros()
                .toPlainString() + " %";
    }

    private void agregarSiVacio(
            List<String> faltantes,
            String valor,
            String campo) {

        if (valor == null || valor.trim().isEmpty()) {
            faltantes.add(campo);
        }
    }

    private void validarLongitud(String valor, String campo) {

        if (valor != null && valor.length() > 255) {

            throw new IllegalArgumentException(
                    "El campo '" + campo
                    + "' no puede superar los 255 caracteres.");
        }
    }
}