package modelo;

import excepciones.IdentificadorInvalidoException;
import excepciones.SalidaInvalidaException;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

public class Moto extends Vehiculo implements Lavable {

    private static final Pattern PATRON = Pattern.compile("^[A-Z]{3}[0-9]{2}[A-Z]$");
    private static final String EJEMPLO = "XYZ12D";
    private static final long TARIFA_HORA = 1500;
    private static final long MAXIMO_24H = 12000;
    private static final int COSTO_LAVADO = 8000;

    private boolean lavado;

    public Moto(String identificador, String propietario, LocalDateTime fechaIngreso,
                LocalDateTime fechaSalida, boolean lavado)
            throws IdentificadorInvalidoException, SalidaInvalidaException {
        super(identificador, propietario, fechaIngreso, fechaSalida, PATRON, EJEMPLO);
        this.lavado = lavado;
    }

    @Override
    public long calcularCobro() {
        if (fechaSalida == null) {
            return 0;
        }
        return cobroConTope(TARIFA_HORA, MAXIMO_24H) + (lavado ? COSTO_LAVADO : 0);
    }

    @Override
    public TipoVehiculo getTipo() {
        return TipoVehiculo.MOTO;
    }

    @Override
    public int costoLavado() {
        return COSTO_LAVADO;
    }

    @Override
    public boolean isLavado() {
        return lavado;
    }

    @Override
    public void setLavado(boolean lavado) {
        this.lavado = lavado;
    }
}