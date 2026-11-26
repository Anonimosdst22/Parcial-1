package patron;

import excepciones.IdentificadorInvalidoException;
import excepciones.SalidaInvalidaException;
import modelo.Bicicleta;
import modelo.Carro;
import modelo.Moto;
import modelo.TipoVehiculo;
import modelo.Vehiculo;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

public final class VehiculoFactory {

    @FunctionalInterface
    private interface Creador {
        Vehiculo crear(String identificador, String propietario, LocalDateTime ingreso,
                       LocalDateTime salida, boolean lavado)
                throws IdentificadorInvalidoException, SalidaInvalidaException;
    }

    private static final Map<TipoVehiculo, Creador> CREADORES = new EnumMap<>(TipoVehiculo.class);

    static {
        CREADORES.put(TipoVehiculo.CARRO,
                (id, prop, ing, sal, lav) -> new Carro(id, prop, ing, sal, lav));
        CREADORES.put(TipoVehiculo.MOTO,
                (id, prop, ing, sal, lav) -> new Moto(id, prop, ing, sal, lav));
        CREADORES.put(TipoVehiculo.BICICLETA,
                (id, prop, ing, sal, lav) -> new Bicicleta(id, prop, ing, sal));
    }

    private VehiculoFactory() {
    }

    public static Vehiculo crear(TipoVehiculo tipo, String identificador, String propietario,
                                 LocalDateTime ingreso, LocalDateTime salida, boolean lavado)
            throws IdentificadorInvalidoException, SalidaInvalidaException {
        if (tipo == null) {
            throw new IllegalArgumentException("Debe seleccionar un tipo de vehículo.");
        }
        return CREADORES.get(tipo).crear(identificador, propietario, ingreso, salida, lavado);
    }

    public static Vehiculo crear(int id, TipoVehiculo tipo, String identificador, String propietario,
                                 LocalDateTime ingreso, LocalDateTime salida, boolean lavado)
            throws IdentificadorInvalidoException, SalidaInvalidaException {
        Vehiculo v = crear(tipo, identificador, propietario, ingreso, salida, lavado);
        v.setId(id);
        return v;
    }
}