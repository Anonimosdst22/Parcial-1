package persistencia;

import excepciones.IdentificadorInvalidoException;
import excepciones.SalidaInvalidaException;
import excepciones.VehiculoYaDentroException;
import modelo.TipoVehiculo;
import modelo.Vehiculo;
import patron.VehiculoFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class VehiculoDAO {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private static final String SELECT_BASE =
            "SELECT id, tipo, identificador, propietario, fecha_ingreso, fecha_salida, lavado FROM vehiculo";

    // ---------- CRUD ----------

    public void guardar(Vehiculo v) throws SQLException, VehiculoYaDentroException {
        String sql = "INSERT INTO vehiculo (tipo, identificador, propietario, fecha_ingreso, fecha_salida, lavado) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = ConexionDB.obtenerConexion()) {
            validarNoEstaDentro(conn, v.getIdentificador(), 0);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                asignarParametros(ps, v);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        v.setId(keys.getInt(1));
                    }
                }
            }
        }
    }

    public List<Vehiculo> consultarTodos() throws SQLException {
        return consultar(SELECT_BASE + " ORDER BY fecha_ingreso DESC, id DESC", null);
    }

    public void editar(Vehiculo v) throws SQLException, VehiculoYaDentroException {
        String sql = "UPDATE vehiculo SET tipo = ?, identificador = ?, propietario = ?, "
                + "fecha_ingreso = ?, fecha_salida = ?, lavado = ? WHERE id = ?";
        try (Connection conn = ConexionDB.obtenerConexion()) {
            if (v.estaDentro()) {
                validarNoEstaDentro(conn, v.getIdentificador(), v.getId());
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                asignarParametros(ps, v);
                ps.setInt(7, v.getId());
                ps.executeUpdate();
            }
        }
    }

    public void eliminar(int id) throws SQLException {
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM vehiculo WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // ---------- Consultas de negocio ----------

    /** (a) Vehículos que siguen dentro (sin fecha de salida), con tipo y hora de ingreso. */
    public List<Vehiculo> vehiculosDentro() throws SQLException {
        return consultar(SELECT_BASE + " WHERE fecha_salida IS NULL ORDER BY fecha_ingreso", null);
    }

    /** (b) Total recaudado por tipo de vehículo entre los que salieron en el día indicado. */
    public Map<TipoVehiculo, Long> totalRecaudadoPorTipo(LocalDate dia) throws SQLException {
        Map<TipoVehiculo, Long> totales = new EnumMap<>(TipoVehiculo.class);
        for (TipoVehiculo t : TipoVehiculo.values()) {
            totales.put(t, 0L);
        }
        String sql = SELECT_BASE + " WHERE fecha_salida >= ? AND fecha_salida < ?";
        List<Vehiculo> salidos = consultar(sql, ps -> {
            ps.setString(1, dia.atStartOfDay().format(FMT));
            ps.setString(2, dia.plusDays(1).atStartOfDay().format(FMT));
        });
        for (Vehiculo v : salidos) {
            totales.merge(v.getTipo(), v.calcularCobro(), Long::sum);
        }
        return totales;
    }

    // ---------- Internos ----------

    @FunctionalInterface
    private interface Parametros {
        void aplicar(PreparedStatement ps) throws SQLException;
    }

    private List<Vehiculo> consultar(String sql, Parametros parametros) throws SQLException {
        List<Vehiculo> lista = new ArrayList<>();
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (parametros != null) {
                parametros.aplicar(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    private Vehiculo mapear(ResultSet rs) throws SQLException {
        String salida = rs.getString("fecha_salida");
        try {
            return VehiculoFactory.crear(
                    rs.getInt("id"),
                    TipoVehiculo.valueOf(rs.getString("tipo")),
                    rs.getString("identificador"),
                    rs.getString("propietario"),
                    LocalDateTime.parse(rs.getString("fecha_ingreso"), FMT),
                    salida == null ? null : LocalDateTime.parse(salida, FMT),
                    rs.getInt("lavado") == 1);
        } catch (IdentificadorInvalidoException | SalidaInvalidaException e) {
            throw new SQLException("Registro inconsistente en la base de datos: " + e.getMessage(), e);
        }
    }

    private void asignarParametros(PreparedStatement ps, Vehiculo v) throws SQLException {
        ps.setString(1, v.getTipo().name());
        ps.setString(2, v.getIdentificador());
        ps.setString(3, v.getPropietario());
        ps.setString(4, v.getFechaIngreso().format(FMT));
        if (v.getFechaSalida() == null) {
            ps.setNull(5, java.sql.Types.VARCHAR);
        } else {
            ps.setString(5, v.getFechaSalida().format(FMT));
        }
        ps.setInt(6, v.isLavado() ? 1 : 0);
    }

    private void validarNoEstaDentro(Connection conn, String identificador, int excluirId)
            throws SQLException, VehiculoYaDentroException {
        String sql = "SELECT 1 FROM vehiculo WHERE identificador = ? AND fecha_salida IS NULL AND id <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, identificador);
            ps.setInt(2, excluirId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new VehiculoYaDentroException(
                            "El vehículo " + identificador + " ya se encuentra dentro del parqueadero.");
                }
            }
        }
    }
}