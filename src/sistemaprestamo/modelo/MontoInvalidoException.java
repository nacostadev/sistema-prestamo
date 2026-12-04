package sistemaprestamo.modelo;

/** El monto no está dentro de los límites de la política crediticia. */
public class MontoInvalidoException extends IllegalArgumentException {

    public MontoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
