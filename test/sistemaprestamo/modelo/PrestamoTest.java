package sistemaprestamo.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class PrestamoTest {

    /** Fecha de referencia fija: las pruebas no dependen del reloj del sistema. */
    private static final LocalDate HOY = LocalDate.of(2026, 4, 1);

    // Datos base reutilizables para todos los escenarios de HU-02.
    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    private TipoPrestamo tipoPersonal() {
        return tipoConMontos("500.00", "30000.00");
    }

    private TipoPrestamo tipoConMontos(String minimo, String maximo) {
        return new TipoPrestamo("TP01", "Prestamo Personal", 3, 36,
            bd("0.1500"), bd("0.4500"),
            minimo == null ? null : bd(minimo),
            maximo == null ? null : bd(maximo));
    }

    private Prestamo prestamo(String monto, int plazo, String tea) {
        Prestamo p = new Prestamo();
        p.setClienteCodigo("CL05");
        p.setTipoPrestamoCodigo("TP01");
        p.setMontoSolicitado(monto == null ? null : bd(monto));
        p.setPlazo(BigDecimal.valueOf(plazo));
        p.setTea(tea == null ? null : bd(tea));
        p.setModalidadPagoCodigo("MP01");
        // RN-08: la fecha de desembolso coincide con la fecha de referencia HOY.
        p.setFechaDesembolso(HOY);
        p.setMonedaCodigo("MO01");
        return p;
    }

    private Cliente cliente(String estado) {
        Cliente c = new Cliente();
        c.setCodigo("CL05");
        c.setEstado(estado);
        return c;
    }

    private Prestamo existente(String estado) {
        Prestamo p = new Prestamo();
        p.setEstadoNombre(estado);
        return p;
    }

    private String texto(int n) {
        char[] caracteres = new char[n];
        Arrays.fill(caracteres, 'x');
        return new String(caracteres);
    }

    private <T extends Throwable> T espera(Class<T> clase, String parteMensaje, Runnable accion) {
        try {
            accion.run();
            fail("Se esperaba excepcion " + clase.getSimpleName());
        } catch (Throwable error) {
            if (!clase.isInstance(error)) {
                throw new AssertionError("Se esperaba " + clase.getSimpleName()
                    + " pero se recibio " + error.getClass().getSimpleName(), error);
            }
            if (parteMensaje != null) {
                assertNotNull("Se esperaba mensaje en la excepcion", error.getMessage());
                assertTrue("Mensaje inesperado: " + error.getMessage(),
                    error.getMessage().contains(parteMensaje));
            }
            return clase.cast(error);
        }
        throw new AssertionError("Ruta imposible");
    }

    private void validarFaltante(String campo, java.util.function.Consumer<Prestamo> alteracion) {
        Prestamo p = prestamo("10000", 12, "0.2");
        alteracion.accept(p);
        espera(IllegalArgumentException.class, campo, () -> ValidadorPrestamo.validar(p, HOY));
    }

    // BLOQUE 1: HU-02 RN-06 / CA-03: Comprueba que Moroso e Incumplimiento bloqueen nuevos préstamos y otros estados no se consideren mora.

    @Test
    public void testEstaEnMora_Moroso() {
        Prestamo p = existente("Moroso");
        assertTrue("El estado debe considerarse mora", p.estaEnMora());
    }

    @Test
    public void testEstaEnMora_Incumplimiento() {
        Prestamo p = existente("Incumplimiento");
        assertTrue("El estado debe considerarse mora", p.estaEnMora());
    }

    @Test
    public void testEstaEnMora_Vigente() {
        Prestamo p = existente("Vigente");
        assertFalse("El estado no debe considerarse mora", p.estaEnMora());
    }

    @Test
    public void testEstaEnMora_Enevaluación() {
        Prestamo p = existente("En evaluación");
        assertFalse("El estado no debe considerarse mora", p.estaEnMora());
    }

    @Test
    public void testEstaEnMora_moroso() {
        Prestamo p = existente("moroso");
        assertFalse("El estado no debe considerarse mora", p.estaEnMora());
    }

    @Test
    public void testEstaEnMora_nulo() {
        assertFalse("Un estado nulo no es mora", existente(null).estaEnMora());
    }

    // BLOQUE 2: HU-02 RN-02, RN-03 / CA-05: Verifica campos obligatorios, campos opcionales, valores positivos, límites de texto y normalización decimal.

    @Test
    public void testValidar_datosCorrectosYRedondeo() {
        Prestamo p = prestamo("10000.005",12,"0.20005");
        ValidadorPrestamo.validar(p, HOY);
        assertEquals("El monto se redondea a 2 decimales", bd("10000.01"), p.getMontoSolicitado());
        assertEquals("La TEA se redondea a 4 decimales", bd("0.2001"), p.getTea());
    }

    @Test
    public void testValidar_todosObligatoriosAusentes() {
        espera(IllegalArgumentException.class, "Complete los campos obligatorios", () -> ValidadorPrestamo.validar(new Prestamo(), HOY));
    }

    @Test
    public void testValidar_faltante_clienteNulo() {
        validarFaltante("cliente", p -> p.setClienteCodigo(null));
    }

    @Test
    public void testValidar_faltante_clienteBlanco() {
        validarFaltante("cliente", p -> p.setClienteCodigo("  "));
    }

    @Test
    public void testValidar_faltante_tipoNulo() {
        validarFaltante("tipo de préstamo", p -> p.setTipoPrestamoCodigo(null));
    }

    @Test
    public void testValidar_faltante_tipoVacio() {
        validarFaltante("tipo de préstamo", p -> p.setTipoPrestamoCodigo(""));
    }

    @Test
    public void testValidar_faltante_montoNulo() {
        validarFaltante("monto solicitado", p -> p.setMontoSolicitado(null));
    }

    @Test
    public void testValidar_faltante_plazoCero() {
        validarFaltante("plazo", p -> p.setPlazo(BigDecimal.ZERO));
    }

    @Test
    public void testValidar_faltante_plazoNegativo() {
        validarFaltante("plazo", p -> p.setPlazo(BigDecimal.valueOf(-1)));
    }

    @Test
    public void testValidar_faltante_teaNula() {
        validarFaltante("TEA", p -> p.setTea(null));
    }

    @Test
    public void testValidar_faltante_modalidadNula() {
        validarFaltante("modalidad de pago", p -> p.setModalidadPagoCodigo(null));
    }

    @Test
    public void testValidar_faltante_modalidadBlanco() {
        validarFaltante("modalidad de pago", p -> p.setModalidadPagoCodigo(" "));
    }

    @Test
    public void testValidar_faltante_fechaNula() {
        validarFaltante("fecha de desembolso", p -> p.setFechaDesembolso(null));
    }

    @Test
    public void testValidar_faltante_monedaNula() {
        validarFaltante("moneda", p -> p.setMonedaCodigo(null));
    }

    @Test
    public void testValidar_faltante_monedaVacia() {
        validarFaltante("moneda", p -> p.setMonedaCodigo(""));
    }

    @Test
    public void testValidar_monto_cero() {
        Prestamo p = prestamo("0",12,"0.2");
        espera(IllegalArgumentException.class,"monto solicitado debe",() -> ValidadorPrestamo.validar(p, HOY));
    }

    @Test
    public void testValidar_monto_negativo() {
        Prestamo p = prestamo("-5",12,"0.2");
        espera(IllegalArgumentException.class,"monto solicitado debe",() -> ValidadorPrestamo.validar(p, HOY));
    }

    @Test
    public void testValidar_tea_cero() {
        Prestamo p = prestamo("10000",12,"0");
        espera(IllegalArgumentException.class,"TEA debe",() -> ValidadorPrestamo.validar(p, HOY));
    }

    @Test
    public void testValidar_tea_negativa() {
        Prestamo p = prestamo("10000",12,"-0.01");
        espera(IllegalArgumentException.class,"TEA debe",() -> ValidadorPrestamo.validar(p, HOY));
    }

    @Test
    public void testValidar_observaciones_255() {
        Prestamo p=prestamo("10000",12,"0.2");
        p.setObservaciones(texto(255));
        ValidadorPrestamo.validar(p, HOY);
    }

    @Test
    public void testValidar_observaciones_256() {
        Prestamo p=prestamo("10000",12,"0.2");
        p.setObservaciones(texto(256));
        espera(IllegalArgumentException.class,"255",() -> ValidadorPrestamo.validar(p, HOY));
    }

    @Test
    public void testValidar_observaciones_nulo() {
        Prestamo p=prestamo("10000",12,"0.2");
        p.setObservaciones(null);
        ValidadorPrestamo.validar(p, HOY);
    }

    @Test
    public void testValidar_destino_255() {
        Prestamo p=prestamo("10000",12,"0.2");
        p.setDescripcionDestino(texto(255));
        ValidadorPrestamo.validar(p, HOY);
    }

    @Test
    public void testValidar_destino_256() {
        Prestamo p=prestamo("10000",12,"0.2");
        p.setDescripcionDestino(texto(256));
        espera(IllegalArgumentException.class,"255",() -> ValidadorPrestamo.validar(p, HOY));
    }

    @Test
    public void testValidar_destino_nulo() {
        Prestamo p=prestamo("10000",12,"0.2");
        p.setDescripcionDestino(null);
        ValidadorPrestamo.validar(p, HOY);
    }

    @Test
    public void testValidar_camposObligatoriosConEspacios() {
        Prestamo p=prestamo("10000",12,"0.2");
        p.setClienteCodigo(" CL05 ");
        ValidadorPrestamo.validar(p, HOY);
        assertEquals("validar() no altera el código del cliente", " CL05 ",p.getClienteCodigo());
    }

    // BLOQUE 3: HU-02 RN-01, RN-06 / CA-03: Examina cliente registrado/activo y recorriendo préstamos anteriores; incluye listas y elementos nulos.

    @Test
    public void testValidarCliente_activoSinPrestamos() {
        ElegibilidadCliente.validarCliente(cliente("A"),Collections.emptyList());
    }

    @Test
    public void testValidarCliente_activoVigenteEvaluacion() {
        espera(IllegalArgumentException.class, "préstamo vigente", () ->
        ElegibilidadCliente.validarCliente(cliente("A"),
        Arrays.asList(existente("Vigente"),existente("En evaluación"))));
    }

    @Test
    public void testValidarCliente_noRegistrado() {
        espera(IllegalArgumentException.class,"no existe", () ->
        ElegibilidadCliente.validarCliente(null,Collections.emptyList()));
    }

    @Test
    public void testValidarCliente_inactivo() {
        espera(IllegalArgumentException.class,"inactivo", () ->
        ElegibilidadCliente.validarCliente(cliente("I"),Collections.emptyList()));
    }

    @Test
    public void testValidarCliente_morosoPrimero() {
        espera(IllegalArgumentException.class,"morosidad", () ->
        ElegibilidadCliente.validarCliente(cliente("A"),Arrays.asList(existente("Moroso"))));
    }

    @Test
    public void testValidarCliente_incumplimientoDespues() {
        espera(IllegalArgumentException.class,"incumplimiento", () ->
        ElegibilidadCliente.validarCliente(cliente("A"),Arrays.asList(existente("Vigente"),existente("Incumplimiento"))));
    }

    @Test
    public void testValidarCliente_listaNula() {
        espera(NullPointerException.class,null, () ->
        ElegibilidadCliente.validarCliente(cliente("A"),null));
    }

    @Test
    public void testValidarCliente_elementoNulo() {
        espera(NullPointerException.class,null, () ->
        ElegibilidadCliente.validarCliente(cliente("A"),Arrays.asList((Prestamo)null)));
    }

    @Test
    public void testValidarCliente_prestamoConEstadoNulo() {
        espera(IllegalArgumentException.class, "préstamo vigente", () ->
        ElegibilidadCliente.validarCliente(cliente("A"),
        Arrays.asList(existente(null),existente("Vigente"))));
    }

    @Test
    public void testValidarCliente_prestamoFinalizadoNoBloquea() {
        ElegibilidadCliente.validarCliente(cliente("A"),
                Arrays.asList(existente("Cancelado")));
    }

    // BLOQUE 4: HU-02 RN-04, RN-05 / CA-04, CA-06: Verifica la secuencia real: primero plazo y TEA, después monto y política crediticia.

    @Test
    public void testValidarCondiciones_correctas() {
        ValidadorPrestamo.validarCondiciones(prestamo("10000",12,"0.2"), tipoPersonal());
    }

    @Test
    public void testValidarCondiciones_tipoNulo() {
        espera(IllegalArgumentException.class,"tipo de préstamo seleccionado", () ->
        ValidadorPrestamo.validarCondiciones(prestamo("10000",12,"0.2"), null));
    }

    @Test
    public void testValidarCondiciones_plazoInvalido() {
        espera(IllegalArgumentException.class,"El plazo no cumple", () ->
        ValidadorPrestamo.validarCondiciones(prestamo("10000",2,"0.2"), tipoPersonal()));
    }

    @Test
    public void testValidarCondiciones_teaInvalida() {
        espera(IllegalArgumentException.class,"La TEA no cumple", () ->
        ValidadorPrestamo.validarCondiciones(prestamo("10000",12,"0.1000"), tipoPersonal()));
    }

    @Test
    public void testValidarCondiciones_montoInvalido() {
        espera(MontoInvalidoException.class,"monto no es válido", () ->
        ValidadorPrestamo.validarCondiciones(prestamo("30001",12,"0.2"), tipoPersonal()));
    }

    @Test
    public void testValidarCondiciones_plazoYMontoInvalidosPriorizaPlazo() {
        espera(IllegalArgumentException.class,"El plazo no cumple", () ->
        ValidadorPrestamo.validarCondiciones(prestamo("30001",2,"0.2"), tipoPersonal()));
    }

    @Test
    public void testValidarCondiciones_sinPolitica() {
        espera(IllegalArgumentException.class,"política crediticia", () ->
        ValidadorPrestamo.validarCondiciones(prestamo("10000",12,"0.2"), tipoConMontos(null,"30000")));
    }

    // BLOQUE 5: HU-02 RN-04 / CA-04: Revisa política crediticia, extremos incluidos, montos fuera de rango y validaciones ante valores ausentes.

    @Test
    public void testValidarMonto_tipoNulo() {
        espera(IllegalArgumentException.class,"tipo de préstamo seleccionado", () ->
        ValidadorPrestamo.validarMonto(prestamo("10000",12,"0.2"), null));
    }

    @Test
    public void testValidarMonto_minimoNulo() {
        espera(IllegalArgumentException.class,"política crediticia", () ->
        ValidadorPrestamo.validarMonto(prestamo("10000",12,"0.2"), tipoConMontos(null,"30000")));
    }

    @Test
    public void testValidarMonto_maximoNulo() {
        espera(IllegalArgumentException.class,"política crediticia", () ->
        ValidadorPrestamo.validarMonto(prestamo("10000",12,"0.2"), tipoConMontos("500",null)));
    }

    @Test
    public void testValidarMonto_ambosNulos() {
        espera(IllegalArgumentException.class,"política crediticia", () ->
        ValidadorPrestamo.validarMonto(prestamo("10000",12,"0.2"), tipoConMontos(null,null)));
    }

    @Test
    public void testValidarMonto_acepta_minimo() {
        ValidadorPrestamo.validarMonto(prestamo("500",12,"0.2"), tipoPersonal());
    }

    @Test
    public void testValidarMonto_acepta_maximo() {
        ValidadorPrestamo.validarMonto(prestamo("30000",12,"0.2"), tipoPersonal());
    }

    @Test
    public void testValidarMonto_acepta_interno() {
        ValidadorPrestamo.validarMonto(prestamo("10000",12,"0.2"), tipoPersonal());
    }

    @Test
    public void testValidarMonto_rechaza_inferior() {
        espera(MontoInvalidoException.class,"monto no es válido", () ->
        ValidadorPrestamo.validarMonto(prestamo("499.99",12,"0.2"), tipoPersonal()));
    }

    @Test
    public void testValidarMonto_rechaza_superior() {
        espera(MontoInvalidoException.class,"monto no es válido", () ->
        ValidadorPrestamo.validarMonto(prestamo("30000.01",12,"0.2"), tipoPersonal()));
    }

    @Test
    public void testValidarMonto_valorNulo() {
        espera(NullPointerException.class,null, () ->
        ValidadorPrestamo.validarMonto(prestamo(null,12,"0.2"), tipoPersonal()));
    }

    @Test
    public void testValidarMonto_ceroFueraDePolitica() {
        espera(MontoInvalidoException.class,"monto no es válido", () ->
        ValidadorPrestamo.validarMonto(prestamo("0",12,"0.2"), tipoPersonal()));
    }

    // BLOQUE 6: HU-02 RN-05 / CA-06: Comprueba límites mínimo/máximo de cuotas y de TEA, incluido el rechazo fuera de rango.

    @Test
    public void testValidarPlazoYTasa_tipoNulo() {
        espera(IllegalArgumentException.class,"tipo de préstamo seleccionado", () ->
        ValidadorPrestamo.validarPlazoYTasa(prestamo("10000",12,"0.2"), null));
    }

    @Test
    public void testValidarPlazoYTasa_plazo_minimo() {
        ValidadorPrestamo.validarPlazoYTasa(prestamo("10000",3,"0.2"), tipoPersonal());
    }

    @Test
    public void testValidarPlazoYTasa_plazo_maximo() {
        ValidadorPrestamo.validarPlazoYTasa(prestamo("10000",36,"0.2"), tipoPersonal());
    }

    @Test
    public void testValidarPlazoYTasa_plazo_debajoMinimo() {
        espera(IllegalArgumentException.class,"El plazo no cumple", () ->
        ValidadorPrestamo.validarPlazoYTasa(prestamo("10000",2,"0.2"), tipoPersonal()));
    }

    @Test
    public void testValidarPlazoYTasa_plazo_encimaMaximo() {
        espera(IllegalArgumentException.class,"El plazo no cumple", () ->
        ValidadorPrestamo.validarPlazoYTasa(prestamo("10000",37,"0.2"), tipoPersonal()));
    }

    @Test
    public void testValidarPlazoYTasa_tea_minima() {
        ValidadorPrestamo.validarPlazoYTasa(prestamo("10000",12,"0.1500"), tipoPersonal());
    }

    @Test
    public void testValidarPlazoYTasa_tea_maxima() {
        ValidadorPrestamo.validarPlazoYTasa(prestamo("10000",12,"0.4500"), tipoPersonal());
    }

    @Test
    public void testValidarPlazoYTasa_tea_debajoMinima() {
        espera(IllegalArgumentException.class,"La TEA no cumple", () ->
        ValidadorPrestamo.validarPlazoYTasa(prestamo("10000",12,"0.1499"), tipoPersonal()));
    }

    @Test
    public void testValidarPlazoYTasa_tea_encimaMaxima() {
        espera(IllegalArgumentException.class,"La TEA no cumple", () ->
        ValidadorPrestamo.validarPlazoYTasa(prestamo("10000",12,"0.4501"), tipoPersonal()));
    }

    @Test
    public void testValidarPlazoYTasa_teaNula() {
        espera(NullPointerException.class,null, () ->
        ValidadorPrestamo.validarPlazoYTasa(prestamo("10000",12,null), tipoPersonal()));
    }

    // BLOQUE 7: HU-02 RN-04: Recorre las ramas del predicado de monto (mínimo, máximo, interior, fuera del rango, política incompleta).

    @Test
    public void testMontoCumple_debajo() {
        assertFalse("El monto no debe cumplir la condición", ValidadorPrestamo.montoCumple(prestamo("499.99",12,"0.2"), tipoPersonal()));
    }

    @Test
    public void testMontoCumple_igualMinimo() {
        assertTrue("El monto debe cumplir la condición", ValidadorPrestamo.montoCumple(prestamo("500",12,"0.2"), tipoPersonal()));
    }

    @Test
    public void testMontoCumple_interno() {
        assertTrue("El monto debe cumplir la condición", ValidadorPrestamo.montoCumple(prestamo("10000",12,"0.2"), tipoPersonal()));
    }

    @Test
    public void testMontoCumple_igualMaximo() {
        assertTrue("El monto debe cumplir la condición", ValidadorPrestamo.montoCumple(prestamo("30000",12,"0.2"), tipoPersonal()));
    }

    @Test
    public void testMontoCumple_encima() {
        assertFalse("El monto no debe cumplir la condición", ValidadorPrestamo.montoCumple(prestamo("30000.01",12,"0.2"), tipoPersonal()));
    }

    @Test
    public void testMontoCumple_minimoNulo() {
        assertFalse("El monto no debe cumplir la condición", ValidadorPrestamo.montoCumple(prestamo("10000",12,"0.2"), tipoConMontos(null,"30000")));
    }

    @Test
    public void testMontoCumple_maximoNulo() {
        assertFalse("El monto no debe cumplir la condición", ValidadorPrestamo.montoCumple(prestamo("10000",12,"0.2"), tipoConMontos("500",null)));
    }

    @Test
    public void testMontoCumple_tipoNulo() {
        espera(NullPointerException.class,null, () ->
        ValidadorPrestamo.montoCumple(prestamo("10000",12,"0.2"), null));
    }

    @Test
    public void testMontoCumple_montoNulo() {
        espera(NullPointerException.class,null, () ->
        ValidadorPrestamo.montoCumple(prestamo(null,12,"0.2"), tipoPersonal()));
    }

    // BLOQUE 8: HU-02 RN-05: Recorre las condiciones del plazo frente a los límites definidos en el tipo de préstamo.

    @Test
    public void testPlazoCumple_debajo() {
        assertFalse("El plazo no debe cumplir la condición", ValidadorPrestamo.plazoCumple(prestamo("10000",2,"0.2"), tipoPersonal()));
    }

    @Test
    public void testPlazoCumple_minimo() {
        assertTrue("El plazo debe cumplir la condición", ValidadorPrestamo.plazoCumple(prestamo("10000",3,"0.2"), tipoPersonal()));
    }

    @Test
    public void testPlazoCumple_interno() {
        assertTrue("El plazo debe cumplir la condición", ValidadorPrestamo.plazoCumple(prestamo("10000",12,"0.2"), tipoPersonal()));
    }

    @Test
    public void testPlazoCumple_maximo() {
        assertTrue("El plazo debe cumplir la condición", ValidadorPrestamo.plazoCumple(prestamo("10000",36,"0.2"), tipoPersonal()));
    }

    @Test
    public void testPlazoCumple_encima() {
        assertFalse("El plazo no debe cumplir la condición", ValidadorPrestamo.plazoCumple(prestamo("10000",37,"0.2"), tipoPersonal()));
    }

    @Test
    public void testPlazoCumple_tipoNulo() {
        espera(NullPointerException.class,null, () ->
        ValidadorPrestamo.plazoCumple(prestamo("10000",12,"0.2"), null));
    }

    // BLOQUE 9: HU-02 RN-05: Recorre las condiciones de la tasa efectiva anual frente a los límites del tipo de préstamo.

    @Test
    public void testTeaCumple_debajo() {
        assertFalse("El TEA no debe cumplir la condición", ValidadorPrestamo.teaCumple(prestamo("10000",12,"0.1499"), tipoPersonal()));
    }

    @Test
    public void testTeaCumple_minima() {
        assertTrue("El TEA debe cumplir la condición", ValidadorPrestamo.teaCumple(prestamo("10000",12,"0.1500"), tipoPersonal()));
    }

    @Test
    public void testTeaCumple_interna() {
        assertTrue("El TEA debe cumplir la condición", ValidadorPrestamo.teaCumple(prestamo("10000",12,"0.2000"), tipoPersonal()));
    }

    @Test
    public void testTeaCumple_maxima() {
        assertTrue("El TEA debe cumplir la condición", ValidadorPrestamo.teaCumple(prestamo("10000",12,"0.4500"), tipoPersonal()));
    }

    @Test
    public void testTeaCumple_encima() {
        assertFalse("El TEA no debe cumplir la condición", ValidadorPrestamo.teaCumple(prestamo("10000",12,"0.4501"), tipoPersonal()));
    }

    @Test
    public void testTeaCumple_tipoNulo() {
        espera(NullPointerException.class,null, () ->
        ValidadorPrestamo.teaCumple(prestamo("10000",12,"0.2"), null));
    }

    @Test
    public void testTeaCumple_teaNula() {
        espera(NullPointerException.class,null, () ->
        ValidadorPrestamo.teaCumple(prestamo("10000",12,null), tipoPersonal()));
    }

    // BLOQUE 10: HU-02 RN-02: un importe que al normalizarse queda en cero ya no es válido.

    @Test
    public void testMontoPequenoQueRedondeaACeroSeRechaza() {
        Prestamo p = prestamo("0.001", 12, "0.2");
        IllegalArgumentException error = assertThrows("Un importe que redondea a cero debe rechazarse",
                IllegalArgumentException.class, () -> ValidadorPrestamo.validar(p, HOY));
        assertTrue("El mensaje debe referirse al monto", error.getMessage().contains("monto"));
    }

    @Test
    public void testTeaPequenaQueRedondeaACeroSeRechaza() {
        Prestamo p = prestamo("10000", 12, "0.00001");
        IllegalArgumentException error = assertThrows("Un importe que redondea a cero debe rechazarse",
                IllegalArgumentException.class, () -> ValidadorPrestamo.validar(p, HOY));
        assertTrue("El mensaje debe referirse a la TEA", error.getMessage().contains("TEA"));
    }

    // BLOQUE 11: HU-02 RN-08: fecha de desembolso respecto de la fecha de referencia HOY.

    @Test
    public void testFechaDesembolso_hoyEsValida() {
        Prestamo p = prestamo("10000", 12, "0.2");
        ValidadorPrestamo.validarFechaDesembolso(p, HOY);
        assertEquals("La fecha no se modifica", HOY, p.getFechaDesembolso());
    }

    @Test
    public void testFechaDesembolso_limiteSuperiorEsValido() {
        Prestamo p = prestamo("10000", 12, "0.2");
        p.setFechaDesembolso(HOY.plusDays(ValidadorPrestamo.MAX_DIAS_PROGRAMACION_DESEMBOLSO));
        ValidadorPrestamo.validarFechaDesembolso(p, HOY);
        assertTrue("El último día permitido es válido", p.getFechaDesembolso().isAfter(HOY));
    }

    @Test
    public void testFechaDesembolso_anteriorAHoy() {
        Prestamo p = prestamo("10000", 12, "0.2");
        p.setFechaDesembolso(HOY.minusDays(1));
        espera(IllegalArgumentException.class, "no puede ser anterior",
            () -> ValidadorPrestamo.validarFechaDesembolso(p, HOY));
    }

    @Test
    public void testFechaDesembolso_superaElLimite() {
        Prestamo p = prestamo("10000", 12, "0.2");
        p.setFechaDesembolso(HOY.plusDays(ValidadorPrestamo.MAX_DIAS_PROGRAMACION_DESEMBOLSO + 1L));
        espera(IllegalArgumentException.class, "no puede superar los 30 días",
            () -> ValidadorPrestamo.validarFechaDesembolso(p, HOY));
    }

    @Test
    public void testFechaDesembolso_nula() {
        Prestamo p = prestamo("10000", 12, "0.2");
        p.setFechaDesembolso(null);
        espera(IllegalArgumentException.class, "fecha de desembolso",
            () -> ValidadorPrestamo.validarFechaDesembolso(p, HOY));
    }

    @Test
    public void testValidar_plazoDecimal() {
        Prestamo p = prestamo("10000", 12, "0.2");
        p.setPlazo(bd("12.5"));
        espera(IllegalArgumentException.class, ValidadorPrestamo.MENSAJE_PLAZO_ENTERO,
            () -> ValidadorPrestamo.validar(p, HOY));
    }

    @Test
    public void testPlazoCumple_plazoDecimal() {
        Prestamo p = prestamo("10000", 12, "0.2");
        p.setPlazo(bd("12.5"));
        assertFalse("Un plazo decimal no cumple", ValidadorPrestamo.plazoCumple(p, tipoPersonal()));
    }

    // BLOQUE 12: entidad Prestamo y NombresPrestamo (clases resultantes de la división).

    @Test
    public void testPlazoCuotas_entero() {
        Prestamo p = prestamo("10000", 12, "0.2");
        assertEquals("El plazo entero se expresa en cuotas", 12, p.getPlazoCuotas());
        assertTrue("12 es un plazo entero", p.tienePlazoEntero());
    }

    @Test
    public void testPlazoCuotas_enteroConCerosDecimales() {
        Prestamo p = new Prestamo();
        p.setPlazo(bd("6.00"));
        assertEquals("6.00 equivale a 6 cuotas", 6, p.getPlazoCuotas());
    }

    @Test
    public void testPlazoCuotas_decimalDevuelveCero() {
        Prestamo p = new Prestamo();
        p.setPlazo(bd("5.7"));
        assertFalse("5.7 no es un plazo entero", p.tienePlazoEntero());
        assertEquals("Un plazo decimal equivale a 0 cuotas", 0, p.getPlazoCuotas());
    }

    @Test
    public void testPlazoCuotas_nulo() {
        Prestamo p = new Prestamo();
        assertFalse("Sin plazo no hay plazo entero", p.tienePlazoEntero());
        assertEquals("Sin plazo hay 0 cuotas", 0, p.getPlazoCuotas());
    }

    @Test
    public void testTienePlazoEntero_superaMaximoEntero() {
        Prestamo p = new Prestamo();
        p.setPlazo(BigDecimal.valueOf(Integer.MAX_VALUE).add(BigDecimal.ONE));
        assertFalse("Un plazo mayor que Integer.MAX_VALUE no cabe en un entero", p.tienePlazoEntero());
    }

    @Test
    public void testTienePlazoEntero_menorQueMinimoEntero() {
        Prestamo p = new Prestamo();
        p.setPlazo(BigDecimal.valueOf(Integer.MIN_VALUE).subtract(BigDecimal.ONE));
        assertFalse("Un plazo menor que Integer.MIN_VALUE no cabe en un entero", p.tienePlazoEntero());
    }

    @Test
    public void testDatosDeIdentificacionYEstado() {
        Prestamo p = new Prestamo();
        p.setCodigo("PR0001");
        p.setGarantiaCodigo("GA01");
        p.setEstadoCodigo("EP01");
        p.setEstadoNombre(Prestamo.ESTADO_VIGENTE);

        assertEquals("Código del préstamo", "PR0001", p.getCodigo());
        assertEquals("Código de garantía", "GA01", p.getGarantiaCodigo());
        assertEquals("Código de estado", "EP01", p.getEstadoCodigo());
        assertTrue("Un préstamo Vigente está vigente", p.estaVigente());
    }

    @Test
    public void testNombresDescriptivos() {
        Prestamo p = new Prestamo();
        NombresPrestamo nombres = p.getNombres();
        nombres.setClienteNombre("Ana Torres");
        nombres.setTipoPrestamoNombre("Prestamo Personal");
        nombres.setModalidadPagoNombre("Mensual");
        nombres.setMonedaSimbolo("S/");

        assertSame("Prestamo conserva el mismo objeto de nombres", nombres, p.getNombres());
        assertEquals("Nombre del cliente", "Ana Torres", p.getNombres().getClienteNombre());
        assertEquals("Nombre del tipo", "Prestamo Personal", p.getNombres().getTipoPrestamoNombre());
        assertEquals("Nombre de la modalidad", "Mensual", p.getNombres().getModalidadPagoNombre());
        assertEquals("Símbolo de la moneda", "S/", p.getNombres().getMonedaSimbolo());
    }

    @Test
    public void testToString() {
        Prestamo p = new Prestamo();
        p.setCodigo("PR0001");
        p.setEstadoNombre(Prestamo.ESTADO_VIGENTE);
        p.getNombres().setClienteNombre("Ana Torres");

        assertEquals("Texto del combo de préstamos", "PR0001 - Ana Torres (Vigente)", p.toString());
    }

}
