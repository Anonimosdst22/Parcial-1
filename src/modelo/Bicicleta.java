package modelo;

import excepciones.IdentificadorInvalidoException;
import excepciones.SalidaInvalidaException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

public class Bicicleta extends Vehiculo {

    private static final Pattern PATRON = Pattern.compile("^BIC-[0-9]{4}$");
    private static final String EJEMPLO = "BIC-0042";
    private static final long TARIFA_HORA = 500;
    private static final long GRATIS_SEGUNDOS = 30 * 60;

    public Bicicleta(String identificador, String propietario, LocalDateTime fechaIngreso,
                     LocalDateTime fechaSalida)
            throws IdentificadorInvalidoException, SalidaInvalidaException {
        super(identificador, propietario, fechaIngreso, fechaSalida, PATRON, EJEMPLO);
    }

    @Override
    public long calcularCobro() {
        if (fechaSalida == null) {
            return 0;
        }
        long segundos = Duration.between(fechaIngreso, fechaSalida).getSeconds();
        if (segundos <= GRATIS_SEGUNDOS) {
            return 0;
        }
        return horasCobrables() * TARIFA_HORA;
    }

    @Override
    public TipoVehiculo getTipo() {
        return TipoVehiculo.BICICLETA;
    }
}