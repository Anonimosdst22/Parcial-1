package vista;

import excepciones.IdentificadorInvalidoException;
import excepciones.SalidaInvalidaException;
import excepciones.VehiculoYaDentroException;
import modelo.TipoVehiculo;
import modelo.Vehiculo;
import patron.VehiculoFactory;
import persistencia.VehiculoDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class VentanaPrincipal extends JFrame {

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DecimalFormat MONEDA =
            new DecimalFormat("$#,##0", DecimalFormatSymbols.getInstance(new Locale("es", "CO")));
    private static final String[] COLUMNAS =
            {"ID", "Tipo", "Identificador", "Propietario", "Ingreso", "Salida", "Lavado", "Valor"};

    private final VehiculoDAO dao = new VehiculoDAO();
    private final List<Vehiculo> vehiculos = new java.util.ArrayList<>();
    private int idEditando = 0;

    private final JComboBox<TipoVehiculo> cmbTipo = new JComboBox<>(TipoVehiculo.values());
    private final JTextField txtIdentificador = new JTextField(14);
    private final JTextField txtPropietario = new JTextField(14);
    private final JSpinner spIngreso = crearSpinnerFecha();
    private final JSpinner spSalida = crearSpinnerFecha();
    private final JCheckBox chkSalio = new JCheckBox("Registrar salida");
    private final JCheckBox chkLavado = new JCheckBox("Incluir lavado");
    private final JButton btnGuardar = new JButton("Guardar");
    private final DefaultTableModel modeloTabla = new DefaultTableModel(COLUMNAS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modeloTabla);

    public VentanaPrincipal() {
        super("Parqueadero ParkLibre");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        add(crearFormulario(), BorderLayout.NORTH);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(false);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(crearBotones(), BorderLayout.SOUTH);

        cmbTipo.addActionListener(e -> actualizarLavado());
        chkSalio.addActionListener(e -> spSalida.setEnabled(chkSalio.isSelected()));
        actualizarLavado();
        spSalida.setEnabled(false);

        setSize(920, 560);
        setLocationRelativeTo(null);
        cargarTabla();
    }

    // ---------- Construcción de la UI ----------

    private JPanel crearFormulario() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Registro de vehículo"));
        agregar(p, "Tipo:", cmbTipo, 0, 0);
        agregar(p, "Identificador:", txtIdentificador, 0, 2);
        agregar(p, "Propietario:", txtPropietario, 1, 0);
        agregar(p, "Ingreso:", spIngreso, 1, 2);
        agregar(p, "", chkLavado, 2, 0);
        agregar(p, "", chkSalio, 2, 2);
        agregar(p, "Salida:", spSalida, 3, 2);
        return p;
    }

    private void agregar(JPanel p, String etiqueta, JComponent c, int fila, int col) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.gridy = fila;
        g.gridx = col;
        p.add(new JLabel(etiqueta), g);
        g.gridx = col + 1;
        p.add(c, g);
    }

    private JPanel crearBotones() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        JButton btnEditar = new JButton("Editar");
        JButton btnEliminar = new JButton("Eliminar");
        JButton btnLimpiar = new JButton("Limpiar");
        JButton btnDentro = new JButton("Vehículos dentro");
        JButton btnRecaudo = new JButton("Recaudo por tipo (día)");

        btnGuardar.addActionListener(e -> guardar());
        btnEditar.addActionListener(e -> cargarSeleccionado());
        btnEliminar.addActionListener(e -> eliminar());
        btnLimpiar.addActionListener(e -> limpiarFormulario());
        btnDentro.addActionListener(e -> consultarDentro());
        btnRecaudo.addActionListener(e -> consultarRecaudo());

        for (JButton b : new JButton[]{btnGuardar, btnEditar, btnEliminar, btnLimpiar, btnDentro, btnRecaudo}) {
            p.add(b);
        }
        return p;
    }

    private static JSpinner crearSpinnerFecha() {
        JSpinner sp = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.MINUTE));
        sp.setEditor(new JSpinner.DateEditor(sp, "yyyy-MM-dd HH:mm"));
        return sp;
    }

    // ---------- Acciones ----------

    private void guardar() {
        try {
            TipoVehiculo tipo = (TipoVehiculo) cmbTipo.getSelectedItem();
            LocalDateTime salida = chkSalio.isSelected() ? leerFecha(spSalida) : null;
            boolean lavado = chkLavado.isEnabled() && chkLavado.isSelected();

            if (idEditando == 0) {
                Vehiculo v = VehiculoFactory.crear(tipo, txtIdentificador.getText(),
                        txtPropietario.getText(), leerFecha(spIngreso), salida, lavado);
                dao.guardar(v);
            } else {
                Vehiculo v = VehiculoFactory.crear(idEditando, tipo, txtIdentificador.getText(),
                        txtPropietario.getText(), leerFecha(spIngreso), salida, lavado);
                dao.editar(v);
            }
            limpiarFormulario();
            cargarTabla();
        } catch (IdentificadorInvalidoException | SalidaInvalidaException
                 | VehiculoYaDentroException | IllegalArgumentException ex) {
            mostrarError(ex.getMessage());
        } catch (SQLException ex) {
            mostrarError("Error de base de datos: " + ex.getMessage());
        }
    }

    private void cargarSeleccionado() {
        Vehiculo v = seleccionado();
        if (v == null) {
            return;
        }
        idEditando = v.getId();
        cmbTipo.setSelectedItem(v.getTipo());
        txtIdentificador.setText(v.getIdentificador());
        txtPropietario.setText(v.getPropietario());
        escribirFecha(spIngreso, v.getFechaIngreso());
        chkSalio.setSelected(v.getFechaSalida() != null);
        spSalida.setEnabled(v.getFechaSalida() != null);
        if (v.getFechaSalida() != null) {
            escribirFecha(spSalida, v.getFechaSalida());
        }
        actualizarLavado();
        chkLavado.setSelected(chkLavado.isEnabled() && v.isLavado());
        btnGuardar.setText("Actualizar");
    }

    private void eliminar() {
        Vehiculo v = seleccionado();
        if (v == null) {
            return;
        }
        int r = JOptionPane.showConfirmDialog(this,
                "¿Eliminar el registro de " + v.getIdentificador() + "?",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            dao.eliminar(v.getId());
            if (idEditando == v.getId()) {
                limpiarFormulario();
            }
            cargarTabla();
        } catch (SQLException ex) {
            mostrarError("Error de base de datos: " + ex.getMessage());
        }
    }

    private void consultarDentro() {
        try {
            List<Vehiculo> dentro = dao.vehiculosDentro();
            StringBuilder sb = new StringBuilder();
            for (Vehiculo v : dentro) {
                sb.append(String.format("%-10s %-10s ingreso: %s%n",
                        v.getTipo(), v.getIdentificador(), v.getFechaIngreso().format(FMT_FECHA)));
            }
            mostrarTexto("Vehículos dentro actualmente",
                    dentro.isEmpty() ? "No hay vehículos dentro." : sb.toString());
        } catch (SQLException ex) {
            mostrarError("Error de base de datos: " + ex.getMessage());
        }
    }

    private void consultarRecaudo() {
        String entrada = JOptionPane.showInputDialog(this,
                "Día a consultar (yyyy-MM-dd):", LocalDate.now().toString());
        if (entrada == null) {
            return;
        }
        try {
            LocalDate dia = LocalDate.parse(entrada.trim());
            Map<TipoVehiculo, Long> totales = dao.totalRecaudadoPorTipo(dia);
            StringBuilder sb = new StringBuilder("Recaudo del " + dia + "\n\n");
            long total = 0;
            for (Map.Entry<TipoVehiculo, Long> e : totales.entrySet()) {
                sb.append(String.format("%-10s %s%n", e.getKey(), MONEDA.format(e.getValue())));
                total += e.getValue();
            }
            sb.append(String.format("%n%-10s %s", "TOTAL", MONEDA.format(total)));
            mostrarTexto("Total recaudado por tipo", sb.toString());
        } catch (DateTimeParseException ex) {
            mostrarError("Fecha inválida. Use el formato yyyy-MM-dd.");
        } catch (SQLException ex) {
            mostrarError("Error de base de datos: " + ex.getMessage());
        }
    }

    // ---------- Utilidades de vista ----------

    private void cargarTabla() {
        try {
            vehiculos.clear();
            vehiculos.addAll(dao.consultarTodos());
            modeloTabla.setRowCount(0);
            for (Vehiculo v : vehiculos) {
                modeloTabla.addRow(new Object[]{
                        v.getId(),
                        v.getTipo(),
                        v.getIdentificador(),
                        v.getPropietario(),
                        v.getFechaIngreso().format(FMT_FECHA),
                        v.getFechaSalida() == null ? "Dentro" : v.getFechaSalida().format(FMT_FECHA),
                        v.isLavado() ? "Sí" : "No",
                        v.estaDentro() ? "-" : MONEDA.format(v.calcularCobro())
                });
            }
        } catch (SQLException ex) {
            mostrarError("Error de base de datos: " + ex.getMessage());
        }
    }

    private Vehiculo seleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            mostrarError("Seleccione un registro de la tabla.");
            return null;
        }
        return vehiculos.get(fila);
    }

    private void actualizarLavado() {
        boolean permite = cmbTipo.getSelectedItem() != TipoVehiculo.BICICLETA;
        chkLavado.setEnabled(permite);
        if (!permite) {
            chkLavado.setSelected(false);
        }
    }

    private void limpiarFormulario() {
        idEditando = 0;
        txtIdentificador.setText("");
        txtPropietario.setText("");
        cmbTipo.setSelectedIndex(0);
        escribirFecha(spIngreso, LocalDateTime.now());
        escribirFecha(spSalida, LocalDateTime.now());
        chkSalio.setSelected(false);
        spSalida.setEnabled(false);
        actualizarLavado();
        chkLavado.setSelected(false);
        btnGuardar.setText("Guardar");
        tabla.clearSelection();
    }

    private static LocalDateTime leerFecha(JSpinner sp) {
        Date d = (Date) sp.getValue();
        return LocalDateTime.ofInstant(d.toInstant(), ZoneId.systemDefault())
                .withSecond(0).withNano(0);
    }

    private static void escribirFecha(JSpinner sp, LocalDateTime t) {
        sp.setValue(Date.from(t.atZone(ZoneId.systemDefault()).toInstant()));
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void mostrarTexto(String titulo, String texto) {
        JTextArea area = new JTextArea(texto, 12, 40);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), titulo,
                JOptionPane.INFORMATION_MESSAGE);
    }
}