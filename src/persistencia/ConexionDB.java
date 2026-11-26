package persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class ConexionDB {

    private static final String URL = "jdbc:sqlite:parklibre.db";

    private ConexionDB() {
    }

    public static Connection obtenerConexion() throws SQLException {
        Connection conn = DriverManager.getConnection(URL);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    public static void inicializar() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS vehiculo ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "tipo TEXT NOT NULL CHECK (tipo IN ('CARRO','MOTO','BICICLETA')), "
                + "identificador TEXT NOT NULL, "
                + "propietario TEXT NOT NULL, "
                + "fecha_ingreso TEXT NOT NULL, "
                + "fecha_salida TEXT, "
                + "lavado INTEGER NOT NULL DEFAULT 0"
                + ")";
        try (Connection conn = obtenerConexion();
             Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }
}