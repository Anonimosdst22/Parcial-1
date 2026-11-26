package excepciones;

public class SalidaInvalidaException extends Exception {
    private static final long serialVersionUID = 1L;

    public SalidaInvalidaException(String mensaje) {
        super(mensaje);
    }
}