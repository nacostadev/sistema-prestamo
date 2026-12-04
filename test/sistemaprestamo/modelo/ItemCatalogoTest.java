package sistemaprestamo.modelo;

import org.junit.Test;
import static org.junit.Assert.*;

/** Pruebas de ItemCatalogo: elemento inmutable de los combos (código y nombre). */
public class ItemCatalogoTest {

    @Test
    public void testGetters() {
        ItemCatalogo item = new ItemCatalogo("TD01", "DNI");
        assertEquals("El código debe ser el recibido", "TD01", item.getCodigo());
        assertEquals("El nombre debe ser el recibido", "DNI", item.getNombre());
    }

    @Test
    public void testToStringDevuelveNombre() {
        assertEquals("El combo debe mostrar el nombre", "Pasaporte",
                new ItemCatalogo("TD02", "Pasaporte").toString());
    }

    @Test
    public void testEqualsMismaInstancia() {
        ItemCatalogo item = new ItemCatalogo("MO01", "Soles");
        assertTrue("Un ítem debe ser igual a sí mismo", item.equals(item));
    }

    @Test
    public void testEqualsMismoCodigoDistintoNombre() {
        assertEquals("La igualdad se basa solo en el código",
                new ItemCatalogo("MO01", "Soles"), new ItemCatalogo("MO01", "Nuevo sol"));
    }

    @Test
    public void testEqualsDistintoCodigo() {
        assertNotEquals("Códigos distintos no son iguales",
                new ItemCatalogo("MO01", "Soles"), new ItemCatalogo("MO02", "Soles"));
    }

    @Test
    public void testEqualsConNulo() {
        assertFalse("Un ítem no es igual a null", new ItemCatalogo("MO01", "Soles").equals(null));
    }

    @Test
    public void testEqualsConOtroTipo() {
        Object otro = "MO01";
        assertFalse("Un ítem no es igual a un objeto de otro tipo",
                new ItemCatalogo("MO01", "Soles").equals(otro));
    }

    @Test
    public void testEqualsCodigosNulos() {
        assertEquals("Dos ítems sin código son iguales",
                new ItemCatalogo(null, "A"), new ItemCatalogo(null, "B"));
    }

    @Test
    public void testHashCodeCoherenteConEquals() {
        assertEquals("Ítems iguales deben tener el mismo hashCode",
                new ItemCatalogo("MP01", "Mensual").hashCode(),
                new ItemCatalogo("MP01", "Otro").hashCode());
    }

    @Test
    public void testHashCodeCodigoNulo() {
        assertEquals("El hashCode de un código nulo es 0", 0, new ItemCatalogo(null, "X").hashCode());
    }
}
