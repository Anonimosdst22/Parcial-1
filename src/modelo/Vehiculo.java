package modelo;

import excepciones.IdentificadorInvalidoException;
import excepciones.SalidaInvalidaException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

public abstract class Vehiculo {

    protected int id;
    protected String identificador;
    protected String propietario;
    protected LocalDateTime fechaIngreso;
    protected LocalDateTime fechaSalida;

    protected Vehiculo(String identificador, String propietario, LocalDateTime fechaIngreso,
                       LocalDateTime fechaSalida, Pattern patron, String ejemplo)
            throws IdentificadorInvalidoException, SalidaInvalidaException {
        if (identificador == null || !patron.matcher(identificador.trim().toUpperCase()).matches()) {
            throw new IdentificadorInvalidoException(
                    "Identificador inválido. Formato esperado: " + ejemplo);
        }
        if (propietario == null || propietario.isBlank()) {
            throw new IllegalArgumentException("El propietario es obligatorio.");
        }
        if (fechaIngreso == null) {
            throw new IllegalArgumentException("La fecha/hora de ingreso es obligatoria.");
        }
        this.identificador = identificador.trim().toUpperCase();
        this.propietario = propietario.trim();
        this.fechaIngreso = fechaIngreso;
        setFechaSalida(fechaSalida);
    }

    /** Cobro total (parqueo + lavado si aplica). Devuelve 0 si el vehículo aún no ha salido. */
    public abstract long calcularCobro();

    public abstract TipoVehiculo getTipo();

    /** Por defecto no hay lavado; Carro y Moto lo sobrescriben vía Lavable. */
    public boolean isLavado() {
        return false;
    }

    protected long horasCobrables() {
        long segundos = Duration.between(fechaIngreso, fechaSalida).getSeconds();
        return (segundos + 3599) / 3600;
    }

    protected long cobroConTope(long tarifaHora, long maximo24h) {
        long horas = horasCobrables();
        long bloques = horas / 24;
        long restantes = horas % 24;
        return bloques * maximo24h + Math.min(restantes * tarifaHora, maximo24h);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getIdentificador() {
        return identificador;
    }

    public String getPropietario() {
        return propietario;
    }

    public void setPropietario(String propietario) {
        if (propietario == null || propietario.isBlank()) {
            throw new IllegalArgumentException("El propietario es obligatorio.");
        }
        this.propietario = propietario.trim();
    }

    public LocalDateTime getFechaIngreso() {
        return fechaIngreso;
    }

    public LocalDateTime getFechaSalida() {
        return fechaSalida;
    }

    public void setFechaSalida(LocalDateTime fechaSalida) throws SalidaInvalidaException {
        if (fechaSalida != null && !fechaSalida.isAfter(fechaIngreso)) {
            throw new SalidaInvalidaException(
                    "La fecha/hora de salida debe ser posterior a la de ingreso.");
        }
        this.fechaSalida = fechaSalida;
    }

    public boolean estaDentro() {
        return fechaSalida == null;
    }
}