import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import persistencia.ConexionDB;
import vista.VentanaPrincipal;

public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignorada) {
            // Se usa el aspecto por defecto de Swing.
        }
        try {
            ConexionDB.inicializar();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(null,
                    "No se pudo inicializar la base de datos: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> new VentanaPrincipal().setVisible(true));
    }
}