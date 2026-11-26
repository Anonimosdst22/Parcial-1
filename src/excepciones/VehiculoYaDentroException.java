package excepciones;

public class VehiculoYaDentroException extends Exception {
    private static final long serialVersionUID = 1L;

    public VehiculoYaDentroException(String mensaje) {
        super(mensaje);
    }
}