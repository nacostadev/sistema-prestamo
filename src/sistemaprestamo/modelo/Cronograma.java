package sistemaprestamo.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Cronograma {

    private String codigo;
    private final Prestamo prestamo;
    private final List<DetalleCronograma> detalle = new ArrayList<>();

    public Cronograma(Prestamo prestamo) {
        this.prestamo = prestamo;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public Prestamo getPrestamo() {
        return prestamo;
    }

    public List<DetalleCronograma> getDetalle() {
        return Collections.unmodifiableList(detalle);
    }

    public static Cronograma reconstruir(
            String codigo, Prestamo prestamo,
            List<DetalleCronograma> cuotas) {

        Cronograma cronograma = new Cronograma(prestamo);
        cronograma.codigo = codigo;
        cronograma.detalle.addAll(cuotas);
        return cronograma;
    }

    void agregarCuota(DetalleCronograma cuota) {
        detalle.add(cuota);
    }

    // REGLAS DE NEGOCIO

    public BigDecimal calcularTotalAmortizado() {
        BigDecimal total = BigDecimal.ZERO;

        for (DetalleCronograma cuota : detalle) {
            if (cuota.getAmortizacion() != null) {
                total = total.add(cuota.getAmortizacion());
            }
        }

        return total;
    }

    public BigDecimal calcularTotalIntereses() {
        BigDecimal total = BigDecimal.ZERO;

        for (DetalleCronograma cuota : detalle) {
            if (cuota.getInteres() != null) {
                total = total.add(cuota.getInteres());
            }
        }

        return total;
    }

    public BigDecimal calcularTotalPagado() {
        BigDecimal total = BigDecimal.ZERO;

        for (DetalleCronograma cuota : detalle) {
            if (cuota.getCuota() != null) {
                total = total.add(cuota.getCuota());
            }
        }

        return total;
    }

    /**
     * Valida el cronograma antes de devolverlo
     * o persistirlo (HU-03).
     */
    public boolean esConsistente() {
        return obtenerErrorConsistencia() == null;
    }

    /**
     * Devuelve el motivo del rechazo o null
     * si el cronograma es consistente.
     */
    public String obtenerErrorConsistencia() {

        if (prestamo == null
                || !importeValido(prestamo.getMontoSolicitado())
                || prestamo.getMontoSolicitado().signum() <= 0
                || !prestamo.tienePlazoEntero()
                || prestamo.getPlazoCuotas() <= 0
                || prestamo.getFechaDesembolso() == null) {

            return "Los datos del préstamo no permiten validar el cronograma.";
        }

        // Validar cantidad de cuotas.
        if (detalle.size() != prestamo.getPlazoCuotas()) {
            return "La cantidad de cuotas no coincide con el plazo del préstamo.";
        }

        BigDecimal monto = prestamo.getMontoSolicitado();
        BigDecimal saldo = monto;
        BigDecimal totalAmortizado = BigDecimal.ZERO;

        LocalDate fechaDesembolso = prestamo.getFechaDesembolso();

        for (int i = 0; i < detalle.size(); i++) {

            DetalleCronograma cuota = detalle.get(i);
            int numero = i + 1;

            // Validar numeración de las cuotas.
            if (cuota == null || cuota.getNumeroCuota() != numero) {
                return "La numeración de las cuotas es incorrecta.";
            }

            // Validar fechas de vencimiento.
            if (!fechaDesembolso.plusMonths(numero)
                    .equals(cuota.getFechaVencimiento())) {

                return "La fecha de vencimiento de la cuota "
                        + numero + " es incorrecta.";
            }

            // Validar consistencia matemática.
            if (!cuotaCuadra(cuota)) {
                return "Los importes de la cuota "
                        + numero + " son inconsistentes.";
            }

            // Validar continuidad de saldos.
            if (cuota.getSaldoAnterior().compareTo(saldo) != 0) {
                return "El saldo anterior de la cuota "
                        + numero
                        + " no coincide con el saldo esperado.";
            }

            totalAmortizado = totalAmortizado.add(
                    cuota.getAmortizacion());

            saldo = cuota.getSaldoPendiente();
        }

        // Validar total amortizado.
        if (totalAmortizado.compareTo(monto) != 0) {
            return "El total de amortizaciones no coincide "
                    + "con el monto del préstamo.";
        }

        // Validar saldo pendiente final.
        if (saldo.signum() != 0) {
            return "El saldo pendiente final no es cero.";
        }

        return null;
    }

    /**
     * Comprueba la integridad matemática de una cuota,
     * sin tolerancia de un céntimo.
     */
    private boolean cuotaCuadra(DetalleCronograma cuota) {

        if (!importeValido(cuota.getSaldoAnterior())
                || !importeValido(cuota.getInteres())
                || !importeValido(cuota.getAmortizacion())
                || !importeValido(cuota.getCuota())
                || !importeValido(cuota.getSaldoPendiente())) {

            return false;
        }

        return cuota.getSaldoAnterior()
                    .subtract(cuota.getAmortizacion())
                    .compareTo(cuota.getSaldoPendiente()) == 0

                && cuota.getInteres()
                    .add(cuota.getAmortizacion())
                    .compareTo(cuota.getCuota()) == 0;
    }

    private boolean importeValido(BigDecimal importe) {

        return importe != null
                && importe.signum() >= 0
                && importe.stripTrailingZeros().scale() <= 2;
    }

    /**
     * Validación reutilizada por el modelo y el DAO
     * para impedir guardados inválidos.
     */
    public void validarConsistencia() {

        String error = obtenerErrorConsistencia();

        if (error != null) {

            throw new CronogramaInconsistenteException(
                    error + " No se guardó el cronograma.");
        }
    }
}