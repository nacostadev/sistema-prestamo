package sistemaprestamo.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.Test;
import static org.junit.Assert.*;

public class CronogramaTest {

    private static final String MENSAJE_NO_VIGENTE =
            "Solo se puede generar el cronograma de un préstamo vigente";

    private static final String MENSAJE_FALTANTES =
            "Faltan datos obligatorios del préstamo";

    private static final String MENSAJE_PLAZO =
            "El plazo debe ser un número entero positivo";

    private static final String MENSAJE_DATOS =
            "Los datos del préstamo no son válidos";

    // MÉTODOS AUXILIARES

    private Prestamo crearPrestamo(
            String monto, int plazo, String tea, String estado) {

        Prestamo prestamo = new Prestamo();

        prestamo.setCodigo("PR0001");
        prestamo.setMontoSolicitado(new BigDecimal(monto));
        prestamo.setPlazoCuotas(plazo);
        prestamo.setTea(new BigDecimal(tea));
        prestamo.setFechaDesembolso(LocalDate.of(2026, 4, 1));
        prestamo.setEstadoNombre(estado);

        return prestamo;
    }

    private void assertValidacionFalla(
            Prestamo prestamo, String inicioMensaje) {

        try {

            prestamo.validarPuedeGenerarCronograma();

            fail("Debió lanzar IllegalArgumentException");

        } catch (IllegalArgumentException esperada) {

            assertTrue(
                    esperada.getMessage(),
                    esperada.getMessage().startsWith(inicioMensaje));
        }
    }

    private DetalleCronograma crearCuota(
            int numero,
            String saldoAnterior,
            String amortizacion,
            String saldoPendiente) {

        return new DetalleCronograma(
                numero,
                LocalDate.of(2026, 4, 1).plusMonths(numero),
                new BigDecimal(saldoAnterior),
                new BigDecimal("0.00"),
                new BigDecimal(amortizacion),
                new BigDecimal(amortizacion),
                new BigDecimal(saldoPendiente));
    }

    private Cronograma crearCronograma(
            DetalleCronograma... cuotas) {

        Cronograma cronograma = new Cronograma(
                crearPrestamo("1000", 2, "0.2000", "Vigente"));

        for (DetalleCronograma cuota : cuotas) {
            cronograma.agregarCuota(cuota);
        }

        return cronograma;
    }

    // =====================================================
    // VALIDACIONES DE LOS DATOS DEL PRÉSTAMO
    // =====================================================

    @Test
    public void testValidarPuedeGenerarCP01PrestamoNoVigente() {

        assertValidacionFalla(
                crearPrestamo("10000", 5, "0.2000", "Moroso"),
                MENSAJE_NO_VIGENTE);
    }

    @Test
    public void testValidarPuedeGenerarCP02MontoNulo() {

        Prestamo prestamo = crearPrestamo(
                "10000", 5, "0.2000", "Vigente");

        prestamo.setMontoSolicitado(null);

        assertValidacionFalla(prestamo, MENSAJE_FALTANTES);
    }

    @Test
    public void testValidarPuedeGenerarCP03MontoCero() {

        assertValidacionFalla(
                crearPrestamo("0", 5, "0.2000", "Vigente"),
                MENSAJE_DATOS);
    }

    @Test
    public void testValidarPuedeGenerarCP04PlazoCero() {

        assertValidacionFalla(
                crearPrestamo("10000", 0, "0.2000", "Vigente"),
                MENSAJE_DATOS);
    }

    @Test
    public void testValidarPuedeGenerarCP05TeaNula() {

        Prestamo prestamo = crearPrestamo(
                "10000", 5, "0.2000", "Vigente");

        prestamo.setTea(null);

        assertValidacionFalla(prestamo, MENSAJE_FALTANTES);
    }

    @Test
    public void testValidarPuedeGenerarCP06TeaCero() {

        assertValidacionFalla(
                crearPrestamo("10000", 5, "0", "Vigente"),
                MENSAJE_DATOS);
    }

    @Test
    public void testValidarPuedeGenerarCP07FechaNula() {

        Prestamo prestamo = crearPrestamo(
                "10000", 5, "0.2000", "Vigente");

        prestamo.setFechaDesembolso(null);

        assertValidacionFalla(prestamo, MENSAJE_FALTANTES);
    }

    @Test
    public void testValidarPuedeGenerarCP08DatosValidos() {

        Prestamo prestamo = crearPrestamo(
                "10000", 5, "0.2000", "Vigente");

        prestamo.validarPuedeGenerarCronograma();

        assertTrue(prestamo.estaVigente());
    }

    // =====================================================
    // GENERACIÓN DEL CRONOGRAMA
    // =====================================================

    @Test
    public void testGenerarCP09UnaSolaCuota() {

        Cronograma cronograma = crearPrestamo(
                "1000", 1, "0.2000", "Vigente")
                .generarCronograma();

        assertEquals(1, cronograma.getDetalle().size());

        DetalleCronograma cuota = cronograma.getDetalle().get(0);

        assertEquals(1, cuota.getNumeroCuota());

        assertEquals(
                LocalDate.of(2026, 5, 1),
                cuota.getFechaVencimiento());

        assertEquals(
                new BigDecimal("1000.00"),
                cuota.getSaldoAnterior());

        assertEquals(
                new BigDecimal("15.31"),
                cuota.getInteres());

        assertEquals(
                new BigDecimal("1000.00"),
                cuota.getAmortizacion());

        assertEquals(
                new BigDecimal("1015.31"),
                cuota.getCuota());

        assertEquals(
                new BigDecimal("0.00"),
                cuota.getSaldoPendiente());

        assertTrue(cronograma.esConsistente());
    }

    @Test
    public void testGenerarCP10VariasCuotasConAjusteFinal() {

        Cronograma cronograma = crearPrestamo(
                "10000", 5, "0.2000", "Vigente")
                .generarCronograma();

        assertEquals(5, cronograma.getDetalle().size());

        for (int i = 0; i < 4; i++) {

            assertEquals(
                    new BigDecimal("2092.79"),
                    cronograma.getDetalle().get(i).getCuota());
        }

        DetalleCronograma ultima =
                cronograma.getDetalle().get(4);

        assertEquals(
                new BigDecimal("2092.78"),
                ultima.getCuota());

        assertEquals(
                ultima.getSaldoAnterior(),
                ultima.getAmortizacion());

        assertEquals(
                new BigDecimal("0.00"),
                ultima.getSaldoPendiente());

        assertTrue(cronograma.esConsistente());
    }

    @Test
    public void testGenerarCP11CronogramaInconsistente() {

        Prestamo prestamo = crearPrestamo(
                "199329.80", 320, "0.5776", "Vigente");

        try {

            prestamo.generarCronograma();

            fail("Debió lanzar IllegalArgumentException");

        } catch (IllegalArgumentException esperada) {

            assertTrue(
                    esperada instanceof
                            CronogramaInconsistenteException);

            assertTrue(
                    esperada.getMessage().contains(
                            "No se guardó el cronograma."));
        }
    }

    // =====================================================
    // VALIDACIÓN DE CONSISTENCIA MATEMÁTICA
    // =====================================================

    @Test
    public void testEsConsistenteCP12SinCuotas() {

        assertFalse(crearCronograma().esConsistente());
    }

    @Test
    public void testEsConsistenteCP13TotalDistintoDelMonto() {

        Cronograma cronograma = crearCronograma(
                crearCuota(1, "1000.00", "400.00", "600.00"),
                crearCuota(2, "600.00", "400.00", "0.00"));

        assertFalse(cronograma.esConsistente());
    }

    @Test
    public void testEsConsistenteCP14SaldoFinalDistintoDeCero() {

        Cronograma cronograma = crearCronograma(
                crearCuota(1, "1000.00", "1000.00", "5.00"));

        assertFalse(cronograma.esConsistente());
    }

    @Test
    public void testEsConsistenteCP15TodoCuadra() {

        Cronograma cronograma = crearCronograma(
                crearCuota(1, "1000.00", "600.00", "400.00"),
                crearCuota(2, "400.00", "400.00", "0.00"));

        assertTrue(cronograma.esConsistente());
    }

    @Test
    public void testEsConsistenteCP16AmortizacionNegativa() {

        Cronograma cronograma = crearCronograma(
                crearCuota(1, "1000.00", "-50.00", "1050.00"),
                crearCuota(2, "1050.00", "1050.00", "0.00"));

        assertFalse(cronograma.esConsistente());
    }

    @Test
    public void testEsConsistenteCP17SaldoPendienteNegativo() {

        Cronograma cronograma = crearCronograma(
                crearCuota(1, "1000.00", "500.00", "-1.00"),
                crearCuota(2, "500.00", "500.00", "0.00"));

        assertFalse(cronograma.esConsistente());
    }

    // =====================================================
    // VALIDACIÓN DE PLAZOS DECIMALES Y NULOS
    // =====================================================

    @Test
    public void testValidarPlazoDecimalNoPermitido() {

        Prestamo prestamo = crearPrestamo(
                "10000", 5, "0.2000", "Vigente");

        prestamo.setPlazo(new BigDecimal("12.5"));

        assertValidacionFalla(prestamo, MENSAJE_PLAZO);
    }

    @Test
    public void testValidarPlazoEnteroConDecimalesCeroEsValido() {

        Prestamo prestamo = crearPrestamo(
                "10000", 5, "0.2000", "Vigente");

        prestamo.setPlazo(new BigDecimal("6.00"));

        prestamo.validarPuedeGenerarCronograma();

        assertEquals(
                6,
                prestamo.generarCronograma().getDetalle().size());
    }

    @Test
    public void testValidarPlazoNuloEsDatoFaltante() {

        Prestamo prestamo = crearPrestamo(
                "10000", 5, "0.2000", "Vigente");

        prestamo.setPlazo(null);

        assertValidacionFalla(prestamo, MENSAJE_FALTANTES);
    }

    @Test
    public void testGenerarConPlazoDecimalNoGeneraCronograma() {

        Prestamo prestamo = crearPrestamo(
                "10000", 5, "0.2000", "Vigente");

        prestamo.setPlazo(new BigDecimal("5.7"));

        try {

            prestamo.generarCronograma();

            fail("Debió lanzar IllegalArgumentException");

        } catch (IllegalArgumentException esperada) {

            assertTrue(
                    esperada.getMessage().startsWith(MENSAJE_PLAZO));
        }
    }

    // =====================================================
    // CONTROL DE ERRORES DURANTE EL CÁLCULO
    // =====================================================

    @Test(expected = ArithmeticException.class)
    public void testCalcularTemConTeaMuyGrandeLanzaArithmeticException() {

        crearPrestamo(
                "10000", 5, "1E+400", "Vigente")
                .calcularTem();
    }

    @Test(expected = ArithmeticException.class)
    public void testCalcularTemSinTeaLanzaArithmeticException() {

        Prestamo prestamo = crearPrestamo(
                "10000", 5, "0.2000", "Vigente");

        prestamo.setTea(null);

        prestamo.calcularTem();
    }

    // =====================================================
    // NUEVAS VALIDACIONES DE CONSISTENCIA
    // =====================================================

    @Test
    public void testEsConsistenteRechazaDiferenciaDeRedondeo() {

        Cronograma cronograma = crearCronograma(
                crearCuota(1, "1000.00", "600.00", "400.00"),
                crearCuota(2, "400.00", "399.99", "0.01"));

        assertFalse(cronograma.esConsistente());
    }

    @Test
    public void testEsConsistenteRechazaValoresNulos() {

        Cronograma cronograma = crearCronograma(

                new DetalleCronograma(
                        1,
                        LocalDate.of(2026, 5, 1),
                        new BigDecimal("1000.00"),
                        null,
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("0.00")));

        assertFalse(cronograma.esConsistente());
    }

    @Test
    public void testRechazaCuotaDistintaDeInteresMasAmortizacion() {

        Cronograma cronograma = crearCronograma(

                new DetalleCronograma(
                        1,
                        LocalDate.of(2026, 5, 1),
                        new BigDecimal("1000"),
                        new BigDecimal("10"),
                        new BigDecimal("600"),
                        new BigDecimal("609.99"),
                        new BigDecimal("400")),

                crearCuota(2, "400", "400", "0"));

        assertFalse(cronograma.esConsistente());
    }

    @Test
    public void testRechazaMenosCuotasQuePlazo() {

        assertFalse(
                crearCronograma(
                        crearCuota(1, "1000", "1000", "0"))
                        .esConsistente());
    }

    @Test
    public void testRechazaMasCuotasQuePlazo() {

        assertFalse(
                crearCronograma(
                        crearCuota(1, "1000", "300", "700"),
                        crearCuota(2, "700", "300", "400"),
                        crearCuota(3, "400", "400", "0"))
                        .esConsistente());
    }

    @Test
    public void testRechazaDiscontinuidadDeSaldos() {

        assertFalse(
                crearCronograma(
                        crearCuota(1, "1000", "600", "400"),
                        crearCuota(2, "401", "401", "0"))
                        .esConsistente());
    }

    @Test
    public void testRechazaSaldoInicialIncorrecto() {

        assertFalse(
                crearCronograma(
                        crearCuota(1, "999.99", "599.99", "400"),
                        crearCuota(2, "400", "400", "0"))
                        .esConsistente());
    }

    @Test
    public void testRechazaNumeracionIncorrecta() {

        assertFalse(
                crearCronograma(
                        crearCuota(1, "1000", "600", "400"),
                        crearCuota(1, "400", "400", "0"))
                        .esConsistente());
    }

    @Test
    public void testRechazaFechaIncorrecta() {

        assertFalse(
                crearCronograma(

                        new DetalleCronograma(
                                1,
                                LocalDate.of(2026, 5, 2),
                                new BigDecimal("1000"),
                                BigDecimal.ZERO,
                                new BigDecimal("600"),
                                new BigDecimal("600"),
                                new BigDecimal("400")),

                        crearCuota(2, "400", "400", "0"))
                        .esConsistente());
    }

    @Test
    public void testRechazaInteresNegativo() {

        assertFalse(
                crearCronograma(

                        new DetalleCronograma(
                                1,
                                LocalDate.of(2026, 5, 1),
                                new BigDecimal("1000"),
                                new BigDecimal("-1"),
                                new BigDecimal("600"),
                                new BigDecimal("599"),
                                new BigDecimal("400")),

                        crearCuota(2, "400", "400", "0"))
                        .esConsistente());
    }

    @Test
    public void testRechazaImporteSubcentimo() {

        assertFalse(
                crearCronograma(
                        crearCuota(1, "1000", "600.001", "399.999"),
                        crearCuota(2, "399.999", "399.999", "0"))
                        .esConsistente());
    }

    @Test
    public void testRechazaCuotaNula() {

        assertFalse(
                crearCronograma(
                        null,
                        crearCuota(2, "400", "400", "0"))
                        .esConsistente());
    }

    // =====================================================
    // CP10: IMPEDIR EL GUARDADO DE CÁLCULOS INCONSISTENTES
    // =====================================================

    @Test
    public void testCP10FuncionalRechazaAntesDeConectarDAO()
            throws java.sql.SQLException {

        Prestamo prestamo = crearPrestamo(
                "15000", 12, "0.24", "Vigente");

        prestamo.setCodigo("PR0005");

        Cronograma valido = prestamo.generarCronograma();

        java.util.List<DetalleCronograma> cuotas =
                new java.util.ArrayList<>(valido.getDetalle());

        DetalleCronograma ultima = cuotas.get(11);

        BigDecimal centimo = new BigDecimal("0.01");

        // Simular una diferencia de un céntimo.
        cuotas.set(

                11,

                new DetalleCronograma(
                        12,
                        ultima.getFechaVencimiento(),
                        ultima.getSaldoAnterior(),
                        ultima.getInteres(),
                        ultima.getAmortizacion().subtract(centimo),
                        ultima.getCuota().subtract(centimo),
                        centimo));

        Cronograma inconsistente =
                Cronograma.reconstruir(null, prestamo, cuotas);

        try {

            new sistemaprestamo.persistencia.CronogramaDAO()
                    .guardar(inconsistente);

            fail("Debe rechazar antes de abrir "
                    + "una conexión SQL Server");

        } catch (CronogramaInconsistenteException esperada) {

            assertEquals(
                    "El total de amortizaciones no coincide "
                    + "con el monto del préstamo. "
                    + "No se guardó el cronograma.",

                    esperada.getMessage());

            assertNull(inconsistente.getCodigo());
        }
    }
}