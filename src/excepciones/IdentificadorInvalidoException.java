package excepciones;

public class IdentificadorInvalidoException extends Exception {
    private static final long serialVersionUID = 1L;

    public IdentificadorInvalidoException(String mensaje) {
        super(mensaje);
    }
}