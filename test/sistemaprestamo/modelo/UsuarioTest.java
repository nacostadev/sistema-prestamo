package sistemaprestamo.modelo;

import org.junit.Test;
import static org.junit.Assert.*;

/** Pruebas del login (HU-01 RN-07). El verificador de clave se simula comparando textos. */
public class UsuarioTest {

    private Usuario crearUsuario(String estado) {
        return new Usuario("U001", "nacosta", "hash-de-prueba", estado, "AN01");
    }

    /** Simula BCrypt: la clave correcta es "Prueba2026!". */
    private boolean verificar(String clave, String hash) {
        return "Prueba2026!".equals(clave) && "hash-de-prueba".equals(hash);
    }

    @Test
    public void testIniciarSesionCorrecto() {
        System.out.println("iniciarSesion - correcto");
        Usuario usuario = crearUsuario("A");
        assertTrue(usuario == Usuario.iniciarSesion("nacosta", "Prueba2026!", usuario, this::verificar));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testIniciarSesionSinDatos() {
        System.out.println("iniciarSesion - sin datos");
        Usuario.iniciarSesion("", "", crearUsuario("A"), this::verificar);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testIniciarSesionUsuarioInexistente() {
        System.out.println("iniciarSesion - usuario inexistente");
        Usuario.iniciarSesion("otro", "Prueba2026!", null, this::verificar);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testIniciarSesionClaveIncorrecta() {
        System.out.println("iniciarSesion - clave incorrecta");
        Usuario.iniciarSesion("nacosta", "mala", crearUsuario("A"), this::verificar);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testIniciarSesionUsuarioInactivo() {
        System.out.println("iniciarSesion - usuario inactivo");
        Usuario.iniciarSesion("nacosta", "Prueba2026!", crearUsuario("I"), this::verificar);
    }

    @Test
    public void testValidarSesionIniciada() {
        System.out.println("validarSesionIniciada - con sesion");
        Usuario.validarSesionIniciada(crearUsuario("A"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testValidarSesionIniciadaSinSesion() {
        System.out.println("validarSesionIniciada - sin sesion");
        Usuario.validarSesionIniciada(null);
    }

    // ---- Cobertura: datos del usuario ----

    @Test
    public void testGettersYSetters() {
        Usuario usuario = new Usuario();
        usuario.setCodigo("U002");
        usuario.setNombre("lperez");
        usuario.setContraseniaHash("hash");
        usuario.setEstado(Usuario.ESTADO_ACTIVO);
        usuario.setAnalistaCodigo("AN02");
        usuario.setAnalistaNombre("Lucia Perez");

        assertEquals("Código", "U002", usuario.getCodigo());
        assertEquals("Nombre de usuario", "lperez", usuario.getNombre());
        assertEquals("Hash de la contraseña", "hash", usuario.getContraseniaHash());
        assertEquals("Estado", "A", usuario.getEstado());
        assertEquals("Código del analista", "AN02", usuario.getAnalistaCodigo());
        assertEquals("Nombre del analista", "Lucia Perez", usuario.getAnalistaNombre());
        assertTrue("Un usuario con estado A está activo", usuario.estaActivo());
    }

    @Test
    public void testUsuarioNuevoNoEstaActivo() {
        assertFalse("Sin estado el usuario no está activo", new Usuario().estaActivo());
    }

    // ---- Cobertura: ramas de iniciarSesion ----

    private void esperaMensaje(String esperado, Runnable accion) {
        IllegalArgumentException error = assertThrows("Debe rechazar el inicio de sesión",
                IllegalArgumentException.class, accion::run);
        assertEquals("Mensaje del inicio de sesión", esperado, error.getMessage());
    }

    @Test
    public void testIniciarSesionNombreNulo() {
        esperaMensaje("Ingrese su usuario y contraseña.",
                () -> Usuario.iniciarSesion(null, "Prueba2026!", crearUsuario("A"), this::verificar));
    }

    @Test
    public void testIniciarSesionNombreEnBlanco() {
        esperaMensaje("Ingrese su usuario y contraseña.",
                () -> Usuario.iniciarSesion("   ", "Prueba2026!", crearUsuario("A"), this::verificar));
    }

    @Test
    public void testIniciarSesionClaveNula() {
        esperaMensaje("Ingrese su usuario y contraseña.",
                () -> Usuario.iniciarSesion("nacosta", null, crearUsuario("A"), this::verificar));
    }

    @Test
    public void testIniciarSesionClaveVacia() {
        esperaMensaje("Ingrese su usuario y contraseña.",
                () -> Usuario.iniciarSesion("nacosta", "", crearUsuario("A"), this::verificar));
    }

    @Test
    public void testIniciarSesionNombreDistintoAlRegistrado() {
        esperaMensaje("Usuario o contraseña incorrectos.",
                () -> Usuario.iniciarSesion("otro", "Prueba2026!", crearUsuario("A"), this::verificar));
    }

    @Test
    public void testIniciarSesionRecortaEspaciosDelNombre() {
        Usuario usuario = crearUsuario("A");
        assertSame("El nombre con espacios alrededor es válido", usuario,
                Usuario.iniciarSesion("  nacosta ", "Prueba2026!", usuario, this::verificar));
    }

    // ---- Cobertura: RN-07 validarSesionAutorizada ----

    @Test
    public void testValidarSesionAutorizadaCorrecta() {
        Usuario usuario = crearUsuario("A");
        Usuario.validarSesionAutorizada(usuario);
        assertEquals("El analista sigue asignado", "AN01", usuario.getAnalistaCodigo());
    }

    @Test
    public void testValidarSesionAutorizadaSinSesion() {
        esperaMensaje("Debe iniciar sesión como Analista de Crédito para realizar esta acción.",
                () -> Usuario.validarSesionAutorizada(null));
    }

    @Test
    public void testValidarSesionAutorizadaUsuarioInactivo() {
        esperaMensaje("La sesión no corresponde a un Analista de Crédito activo y autorizado.",
                () -> Usuario.validarSesionAutorizada(crearUsuario("I")));
    }

    @Test
    public void testValidarSesionAutorizadaSinAnalista() {
        Usuario usuario = crearUsuario("A");
        usuario.setAnalistaCodigo(null);
        esperaMensaje("La sesión no corresponde a un Analista de Crédito activo y autorizado.",
                () -> Usuario.validarSesionAutorizada(usuario));
    }

    @Test
    public void testValidarSesionAutorizadaAnalistaEnBlanco() {
        Usuario usuario = crearUsuario("A");
        usuario.setAnalistaCodigo("  ");
        esperaMensaje("La sesión no corresponde a un Analista de Crédito activo y autorizado.",
                () -> Usuario.validarSesionAutorizada(usuario));
    }
}
