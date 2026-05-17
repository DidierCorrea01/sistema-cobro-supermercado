package supermercado;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;

/**
 * Sistema de Cobro para Supermercado con Hilos y Concurrencia
 *
 * Funcionamiento:
 * - Se agregan clientes con sus productos a una cola
 * - Multiples cajeras toman clientes de esa cola y los cobran al mismo tiempo
 * - Cada cajera cobra cliente a cliente: primero el cliente 1, luego el cliente 2, etc.
 * - Se muestra el tiempo de cada producto, de cada compra y el tiempo total
 *
 * @author Didier Alejandro Correa Muñoz
 * Grupo B020006 - IUDigital de Antioquia
 * Materia: Desarrollo de Software Seguro
 */
public class MainGUI extends JFrame {

    // Colores de la interfaz
    Color AZUL   = new Color(25, 118, 210);
    Color VERDE  = new Color(46, 125, 50);
    Color ROJO   = new Color(198, 40, 40);
    Color GRIS   = new Color(245, 247, 250);
    Color BORDE  = new Color(220, 220, 220);
    Color NARANJA = new Color(230, 120, 0);

    // Colores para identificar cada cajera en el log
    Color[] COLORES = {
        new Color(25,  118, 210),
        new Color(46,  125,  50),
        new Color(173,  20,  87),
        new Color(123,  31, 162),
        new Color(230,  81,   0),
        new Color(0,   131, 143)
    };

    // Datos del sistema
    List<Producto>        catalogo     = new ArrayList<>();
    List<Producto>        carrito      = new ArrayList<>();
    List<ClienteProducto> colaClientes = new ArrayList<>();

    // Modelos de las listas visuales
    DefaultListModel<String> modeloCatalogo = new DefaultListModel<>();
    DefaultListModel<String> modeloCarrito  = new DefaultListModel<>();
    DefaultListModel<String> modeloCola     = new DefaultListModel<>();

    // Componentes de la pantalla
    JTextField    txtNombreCliente;
    JList<String> listaCatalogo;
    JLabel        lblTotal;
    JLabel        lblEstado;
    JSpinner      spinnerCajeras;
    JButton       btnIniciar;
    JTextPane     logArea;
    JLabel        lblResumen;
    JPanel        panelTarjetas;

    // Para actualizar las tarjetas de las cajeras en tiempo real
    Map<String, JLabel> estadoCajera  = new HashMap<>();
    Map<String, JLabel> clienteCajera = new HashMap<>();

    // ─── Main ───────────────────────────────────────────────────────────
    public static void main(String[] args) {
        try {
            FlatLightLaf.setup();
        } catch (Exception e) {
            System.out.println("Sin tema visual");
        }
        SwingUtilities.invokeLater(() -> new MainGUI());
    }

    // ─── Constructor ────────────────────────────────────────────────────
    public MainGUI() {
        setTitle("Sistema de Cobro - Supermercado IUDigital");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        cargarCatalogo();

        add(crearEncabezado(), BorderLayout.NORTH);
        add(crearTabs(),       BorderLayout.CENTER);
        add(crearEstado(),     BorderLayout.SOUTH);

        setMinimumSize(new Dimension(1200, 720));
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // Carga el catalogo inicial de productos
    void cargarCatalogo() {
        catalogo.add(new Producto("Leche Entera 1L",       3500, 150));
        catalogo.add(new Producto("Pan Integral",           2800, 100));
        catalogo.add(new Producto("Arroz Diana 500g",       4200, 200));
        catalogo.add(new Producto("Huevos x12",             9800, 300));
        catalogo.add(new Producto("Aceite Vegetal 900ml",   8500, 250));
        catalogo.add(new Producto("Jugo Hit 1L",            3200, 120));
        catalogo.add(new Producto("Atun Van Camps",         4500, 180));
        catalogo.add(new Producto("Detergente Ariel 500g",  7800, 220));
        catalogo.add(new Producto("Papas Margarita",        3100,  90));
        catalogo.add(new Producto("Shampoo H&S",           15900, 280));
        catalogo.add(new Producto("Agua Cristal 600ml",     1800,  80));
        catalogo.add(new Producto("Chocolate Corona 250g",  6500, 160));
        catalogo.add(new Producto("Cafe Sello Rojo 500g",  12000, 200));
        catalogo.add(new Producto("Yogurt Alpina 200g",     2500, 110));
        catalogo.add(new Producto("Galletas Oreo",          3800, 130));

        for (Producto p : catalogo) {
            modeloCatalogo.addElement(
                p.getNombre() +
                "   |   $" + String.format("%,.0f", p.getPrecio()) +
                "   |   " + p.getTiempoProcesamiento() + " ms");
        }
    }

    // ─── Encabezado ─────────────────────────────────────────────────────
    JPanel crearEncabezado() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(21, 101, 192));
        p.setBorder(BorderFactory.createEmptyBorder(12, 22, 12, 22));

        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 3));
        textos.setOpaque(false);
        JLabel t1 = new JLabel("🛒  Supermercado IUDigital - Sistema de Cobro");
        t1.setFont(new Font("Segoe UI", Font.BOLD, 17));
        t1.setForeground(Color.WHITE);
        JLabel t2 = new JLabel(
            "EA2 · Hilos y Concurrencia en Java · Didier Alejandro Correa Muñoz · Grupo B020006");
        t2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        t2.setForeground(new Color(180, 210, 255));
        textos.add(t1); textos.add(t2);

        p.add(textos, BorderLayout.CENTER);
        return p;
    }

    // ─── Pestanas ────────────────────────────────────────────────────────
    JTabbedPane crearTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabs.addTab("👥  Agregar Clientes",     crearTabClientes());
        tabs.addTab("🏧  Proceso de Cobro",     crearTabCobro());
        return tabs;
    }

    // ════════════════════════════════════════════════════════════════════
    //  TAB 1 — AGREGAR CLIENTES Y SUS PRODUCTOS
    // ════════════════════════════════════════════════════════════════════
    JPanel crearTabClientes() {
        JPanel panel = new JPanel(new GridLayout(1, 3, 10, 0));
        panel.setBackground(GRIS);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(crearPanelCatalogo());
        panel.add(crearPanelCarrito());
        panel.add(crearPanelCola());
        return panel;
    }

    // Panel 1: Catalogo de productos
    JPanel crearPanelCatalogo() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createLineBorder(BORDE));

        // Encabezado
        panel.add(encabezadoPanel("🏪  Catalogo de Productos", AZUL), BorderLayout.NORTH);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        cuerpo.setBackground(Color.WHITE);
        cuerpo.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Buscador
        JTextField txtBuscar = new JTextField();
        txtBuscar.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtBuscar.setBorder(new CompoundBorder(
            BorderFactory.createLineBorder(BORDE),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        txtBuscar.putClientProperty("JTextField.placeholderText", "🔍 Buscar producto...");
        txtBuscar.getDocument().addDocumentListener(
            new javax.swing.event.DocumentListener() {
                public void insertUpdate(javax.swing.event.DocumentEvent e)  { buscar(txtBuscar.getText()); }
                public void removeUpdate(javax.swing.event.DocumentEvent e)  { buscar(txtBuscar.getText()); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { buscar(txtBuscar.getText()); }
            });

        // Lista de productos
        listaCatalogo = new JList<>(modeloCatalogo);
        listaCatalogo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        listaCatalogo.setFixedCellHeight(40);
        listaCatalogo.setSelectionBackground(AZUL);
        listaCatalogo.setSelectionForeground(Color.WHITE);
        listaCatalogo.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) agregarAlCarrito();
            }
        });

        JScrollPane scroll = new JScrollPane(listaCatalogo);
        scroll.setBorder(BorderFactory.createLineBorder(BORDE));

        cuerpo.add(txtBuscar, BorderLayout.NORTH);
        cuerpo.add(scroll,    BorderLayout.CENTER);

        JButton btnAgregar = botonPrimario("+ Agregar al Carrito", AZUL);
        btnAgregar.addActionListener(e -> agregarAlCarrito());

        JLabel pista = new JLabel("Doble clic en un producto tambien lo agrega");
        pista.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        pista.setForeground(new Color(120, 120, 120));

        JPanel abajo = new JPanel(new BorderLayout(0, 4));
        abajo.setBackground(Color.WHITE);
        abajo.add(btnAgregar, BorderLayout.NORTH);
        abajo.add(pista,      BorderLayout.CENTER);

        cuerpo.add(abajo, BorderLayout.SOUTH);
        panel.add(cuerpo, BorderLayout.CENTER);
        return panel;
    }

    // Panel 2: Carrito del cliente
    JPanel crearPanelCarrito() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createLineBorder(BORDE));

        panel.add(encabezadoPanel("🛒  Carrito del Cliente", AZUL), BorderLayout.NORTH);

        JPanel cuerpo = new JPanel();
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        cuerpo.setBackground(Color.WHITE);
        cuerpo.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Nombre del cliente
        cuerpo.add(etiqueta("Nombre del cliente:"));
        cuerpo.add(Box.createVerticalStrut(4));
        txtNombreCliente = new JTextField();
        txtNombreCliente.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtNombreCliente.setBorder(new CompoundBorder(
            BorderFactory.createLineBorder(AZUL, 2),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        txtNombreCliente.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        txtNombreCliente.setAlignmentX(LEFT_ALIGNMENT);
        cuerpo.add(txtNombreCliente);
        cuerpo.add(Box.createVerticalStrut(12));

        // Lista del carrito
        cuerpo.add(etiqueta("Productos en el carrito:"));
        cuerpo.add(Box.createVerticalStrut(4));
        JList<String> listaCarrito = new JList<>(modeloCarrito);
        listaCarrito.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        listaCarrito.setFixedCellHeight(34);
        listaCarrito.setSelectionBackground(new Color(255, 235, 238));
        JScrollPane scrollCarrito = new JScrollPane(listaCarrito);
        scrollCarrito.setBorder(BorderFactory.createLineBorder(BORDE));
        scrollCarrito.setAlignmentX(LEFT_ALIGNMENT);
        cuerpo.add(scrollCarrito);
        cuerpo.add(Box.createVerticalStrut(6));

        // Boton quitar producto
        JButton btnQuitar = botonOutline("✕  Quitar producto seleccionado", ROJO);
        btnQuitar.addActionListener(e -> {
            int idx = listaCarrito.getSelectedIndex();
            if (idx >= 0) {
                carrito.remove(idx);
                modeloCarrito.remove(idx);
                actualizarTotal();
            }
        });
        cuerpo.add(btnQuitar);
        cuerpo.add(Box.createVerticalStrut(10));

        // Total
        JPanel cajaTotal = new JPanel(new BorderLayout());
        cajaTotal.setBackground(new Color(232, 245, 233));
        cajaTotal.setBorder(new CompoundBorder(
            BorderFactory.createLineBorder(new Color(165, 214, 167), 2),
            BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        cajaTotal.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        cajaTotal.setAlignmentX(LEFT_ALIGNMENT);
        lblTotal = new JLabel("TOTAL:  $0");
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTotal.setForeground(VERDE);
        cajaTotal.add(lblTotal, BorderLayout.CENTER);
        cuerpo.add(cajaTotal);
        cuerpo.add(Box.createVerticalStrut(12));

        // Botones limpiar y agregar a cola
        JPanel fila = new JPanel(new GridLayout(1, 2, 8, 0));
        fila.setOpaque(false);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        fila.setAlignmentX(LEFT_ALIGNMENT);
        JButton btnLimpiar  = botonPrimario("✕  Limpiar",           ROJO);
        JButton btnAgregar  = botonPrimario("✓  Agregar a la Cola", VERDE);
        btnLimpiar.addActionListener(e -> limpiarCarrito());
        btnAgregar.addActionListener(e -> agregarClienteACola());
        fila.add(btnLimpiar);
        fila.add(btnAgregar);
        cuerpo.add(fila);

        panel.add(cuerpo, BorderLayout.CENTER);
        return panel;
    }

    // Panel 3: Cola de clientes esperando cobro
    JPanel crearPanelCola() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createLineBorder(BORDE));

        panel.add(encabezadoPanel("🧾  Cola de Clientes", AZUL), BorderLayout.NORTH);

        JPanel cuerpo = new JPanel();
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        cuerpo.setBackground(Color.WHITE);
        cuerpo.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        cuerpo.add(etiqueta("Clientes listos para cobrar:"));
        cuerpo.add(Box.createVerticalStrut(6));

        JList<String> listaCola = new JList<>(modeloCola);
        listaCola.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        listaCola.setFixedCellHeight(52);
        listaCola.setSelectionBackground(new Color(255, 235, 238));
        JScrollPane scrollCola = new JScrollPane(listaCola);
        scrollCola.setBorder(BorderFactory.createLineBorder(BORDE));
        scrollCola.setAlignmentX(LEFT_ALIGNMENT);
        cuerpo.add(scrollCola);
        cuerpo.add(Box.createVerticalStrut(8));

        JButton btnEliminar = botonOutline("✕  Eliminar cliente seleccionado", ROJO);
        btnEliminar.addActionListener(e -> {
            int idx = listaCola.getSelectedIndex();
            if (idx < 0) { alerta("Selecciona un cliente para eliminar."); return; }
            colaClientes.remove(idx);
            modeloCola.remove(idx);
        });
        cuerpo.add(btnEliminar);
        cuerpo.add(Box.createVerticalStrut(16));

        // Aviso informativo
        JPanel info = new JPanel(new BorderLayout());
        info.setBackground(new Color(227, 242, 253));
        info.setBorder(new CompoundBorder(
            BorderFactory.createLineBorder(new Color(144, 202, 249)),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        info.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        info.setAlignmentX(LEFT_ALIGNMENT);
        JLabel msg = new JLabel(
            "<html>Agrega todos los clientes y luego<br>" +
            "ve a la pestana <b>Proceso de Cobro</b></html>");
        msg.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        msg.setForeground(AZUL);
        info.add(msg, BorderLayout.CENTER);
        cuerpo.add(info);

        panel.add(cuerpo, BorderLayout.CENTER);
        return panel;
    }

    // ════════════════════════════════════════════════════════════════════
    //  TAB 2 — PROCESO DE COBRO Y RESULTADOS
    // ════════════════════════════════════════════════════════════════════
    JPanel crearTabCobro() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(GRIS);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Barra superior: numero de cajeras y boton iniciar
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 10));
        barra.setBackground(Color.WHITE);
        barra.setBorder(new CompoundBorder(
            BorderFactory.createLineBorder(BORDE),
            BorderFactory.createEmptyBorder(4, 12, 4, 12)));

        JLabel lblCaj = new JLabel("Numero de cajeras:");
        lblCaj.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        spinnerCajeras = new JSpinner(new SpinnerNumberModel(3, 1, 6, 1));
        spinnerCajeras.setFont(new Font("Segoe UI", Font.BOLD, 14));
        spinnerCajeras.setPreferredSize(new Dimension(70, 36));

        btnIniciar = new JButton("▶  INICIAR COBRO");
        btnIniciar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnIniciar.setBackground(VERDE);
        btnIniciar.setForeground(Color.WHITE);
        btnIniciar.setFocusPainted(false);
        btnIniciar.setBorder(BorderFactory.createEmptyBorder(10, 28, 10, 28));
        btnIniciar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnIniciar.addActionListener(e -> iniciarCobro());

        JButton btnLimpiarLog = botonOutline("🗑  Limpiar log", new Color(120, 120, 120));
        btnLimpiarLog.addActionListener(e -> logArea.setText(""));

        barra.add(lblCaj);
        barra.add(spinnerCajeras);
        barra.add(Box.createHorizontalStrut(10));
        barra.add(btnIniciar);
        barra.add(Box.createHorizontalStrut(6));
        barra.add(btnLimpiarLog);

        // Tarjetas de cajeras (se crean al iniciar el cobro)
        panelTarjetas = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        panelTarjetas.setBackground(GRIS);
        panelTarjetas.setPreferredSize(new Dimension(0, 108));

        JPanel superior = new JPanel(new BorderLayout(0, 8));
        superior.setBackground(GRIS);
        superior.add(barra,         BorderLayout.NORTH);
        superior.add(panelTarjetas, BorderLayout.CENTER);
        panel.add(superior, BorderLayout.NORTH);

        // Log en tiempo real
        JPanel panelLog = new JPanel(new BorderLayout(0, 6));
        panelLog.setBackground(GRIS);
        JLabel tituloLog = new JLabel("📡  Proceso de Cobro en Tiempo Real");
        tituloLog.setFont(new Font("Segoe UI", Font.BOLD, 13));
        panelLog.add(tituloLog, BorderLayout.NORTH);

        logArea = new JTextPane();
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        logArea.setBackground(new Color(252, 252, 255));
        logArea.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JScrollPane scrollLog = new JScrollPane(logArea);
        scrollLog.setBorder(BorderFactory.createLineBorder(BORDE));
        scrollLog.setPreferredSize(new Dimension(0, 220));
        panelLog.add(scrollLog, BorderLayout.CENTER);

        // Tabla de resultados por cajera
        JPanel panelResultados = new JPanel(new BorderLayout(0, 6));
        panelResultados.setBackground(GRIS);
        JLabel tituloRes = new JLabel("📊  Resumen de Resultados por Cajera");
        tituloRes.setFont(new Font("Segoe UI", Font.BOLD, 13));
        panelResultados.add(tituloRes, BorderLayout.NORTH);

        DefaultTableModel modeloTabla = new DefaultTableModel(
            new String[]{"Cajera", "Clientes Atendidos", "Tiempo Trabajado", "Estado"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable tabla = new JTable(modeloTabla);
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabla.setRowHeight(34);
        tabla.setGridColor(BORDE);
        tabla.setShowVerticalLines(false);
        tabla.setSelectionBackground(new Color(227, 242, 253));
        tabla.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabla.getTableHeader().setBackground(AZUL);
        tabla.getTableHeader().setForeground(Color.WHITE);
        tabla.getTableHeader().setPreferredSize(new Dimension(0, 38));

        JScrollPane scrollTabla = new JScrollPane(tabla);
        scrollTabla.setBorder(BorderFactory.createLineBorder(BORDE));
        scrollTabla.setPreferredSize(new Dimension(0, 130));
        panelResultados.add(scrollTabla, BorderLayout.CENTER);

        lblResumen = new JLabel(
            "Agrega clientes en la pestana 'Agregar Clientes' y presiona INICIAR COBRO.");
        lblResumen.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblResumen.setForeground(new Color(90, 90, 90));
        lblResumen.setBorder(BorderFactory.createEmptyBorder(8, 2, 0, 0));
        panelResultados.add(lblResumen, BorderLayout.SOUTH);

        // Guardamos referencia a modeloTabla para usarla despues
        this.modeloTablaResultados = modeloTabla;

        JPanel centro = new JPanel(new GridLayout(2, 1, 0, 10));
        centro.setBackground(GRIS);
        centro.add(panelLog);
        centro.add(panelResultados);
        panel.add(centro, BorderLayout.CENTER);

        return panel;
    }

    // Referencia al modelo de la tabla de resultados
    DefaultTableModel modeloTablaResultados;

    // ════════════════════════════════════════════════════════════════════
    //  LOGICA DEL SISTEMA
    // ════════════════════════════════════════════════════════════════════

    // Filtra el catalogo mientras el usuario escribe
    void buscar(String texto) {
        modeloCatalogo.clear();
        for (Producto p : catalogo) {
            if (texto.isEmpty() ||
                p.getNombre().toLowerCase().contains(texto.toLowerCase())) {
                modeloCatalogo.addElement(
                    p.getNombre() +
                    "   |   $" + String.format("%,.0f", p.getPrecio()) +
                    "   |   " + p.getTiempoProcesamiento() + " ms");
            }
        }
    }

    // Agrega el producto seleccionado al carrito
    void agregarAlCarrito() {
        int idx = listaCatalogo.getSelectedIndex();
        if (idx < 0) { alerta("Selecciona un producto del catalogo."); return; }

        // Encontramos el producto real que corresponde al item seleccionado
        String texto  = modeloCatalogo.get(idx);
        String nombre = texto.split("   \\|")[0].trim();
        Producto prod = null;
        for (Producto p : catalogo) {
            if (p.getNombre().equals(nombre)) { prod = p; break; }
        }
        if (prod == null) return;

        carrito.add(prod);
        modeloCarrito.addElement(
            "  ✔  " + prod.getNombre() +
            "   $" + String.format("%,.0f", prod.getPrecio()) +
            "   (" + prod.getTiempoProcesamiento() + " ms)");
        actualizarTotal();
    }

    // Recalcula y muestra el total del carrito
    void actualizarTotal() {
        double total = carrito.stream().mapToDouble(Producto::getPrecio).sum();
        lblTotal.setText(String.format("TOTAL:  $%,.0f", total));
    }

    // Vacia el carrito
    void limpiarCarrito() {
        carrito.clear();
        modeloCarrito.clear();
        actualizarTotal();
    }

    // Agrega el cliente con su carrito a la cola de espera
    void agregarClienteACola() {
        String nombre = txtNombreCliente.getText().trim();
        if (nombre.isEmpty()) { alerta("Ingresa el nombre del cliente."); return; }
        if (carrito.isEmpty()) { alerta("El carrito esta vacio. Agrega productos primero."); return; }

        ClienteProducto cliente = new ClienteProducto(nombre, new ArrayList<>(carrito));
        colaClientes.add(cliente);
        modeloCola.addElement(
            "  👤  " + nombre +
            "   ·   " + carrito.size() + " productos" +
            "   ·   Total: $" + String.format("%,.0f", cliente.getCostoTotal()));

        // Limpiamos para el siguiente cliente
        limpiarCarrito();
        txtNombreCliente.setText("");
        setStatus("Cliente '" + nombre + "' agregado a la cola.");
    }

    // Inicia el proceso de cobro con multiples cajeras en hilos concurrentes
    void iniciarCobro() {
        if (colaClientes.isEmpty()) {
            alerta("La cola esta vacia.\nVe a 'Agregar Clientes' y agrega clientes primero.");
            return;
        }

        int numCajeras = (int) spinnerCajeras.getValue();

        // Preparamos la pantalla
        btnIniciar.setEnabled(false);
        btnIniciar.setText("⏳  Procesando...");
        modeloTablaResultados.setRowCount(0);
        logArea.setText("");
        lblResumen.setText("Cobro en progreso...");
        lblResumen.setForeground(NARANJA);

        // Creamos las tarjetas visuales para ver el estado de cada cajera
        panelTarjetas.removeAll();
        estadoCajera.clear();
        clienteCajera.clear();

        for (int i = 1; i <= numCajeras; i++) {
            Color color = COLORES[(i - 1) % COLORES.length];
            String nombre = "Cajera " + i;

            JPanel tarjeta = new JPanel(new BorderLayout(0, 4));
            tarjeta.setBackground(Color.WHITE);
            tarjeta.setBorder(new CompoundBorder(
                BorderFactory.createLineBorder(color, 2),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)));
            tarjeta.setPreferredSize(new Dimension(170, 90));

            JLabel lblNombre  = new JLabel(nombre);
            lblNombre.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lblNombre.setForeground(color);

            JLabel lblCliente = new JLabel("En espera...");
            lblCliente.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblCliente.setForeground(new Color(90, 90, 90));

            JLabel lblStat    = new JLabel("⏸  LIBRE");
            lblStat.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lblStat.setForeground(new Color(90, 90, 90));

            tarjeta.add(lblNombre,  BorderLayout.NORTH);
            tarjeta.add(lblCliente, BorderLayout.CENTER);
            tarjeta.add(lblStat,    BorderLayout.SOUTH);

            estadoCajera.put(nombre,  lblStat);
            clienteCajera.put(nombre, lblCliente);
            panelTarjetas.add(tarjeta);
        }
        panelTarjetas.revalidate();
        panelTarjetas.repaint();

        // Cargamos todos los clientes en una cola compartida (thread-safe)
        // Esto permite que las cajeras tomen clientes de forma segura sin conflictos
        BlockingQueue<ClienteProducto> cola = new LinkedBlockingQueue<>(colaClientes);

        // Creamos las cajeras y les asignamos la cola compartida
        List<Cajera> listaCajeras = new ArrayList<>();
        for (int i = 1; i <= numCajeras; i++) {
            Color color  = COLORES[(i - 1) % COLORES.length];
            String nombre = "Cajera " + i;
            JLabel lblStat = estadoCajera.get(nombre);
            JLabel lblCli  = clienteCajera.get(nombre);

            // Cada cajera recibe la cola y un callback para escribir en el log
            Cajera cajera = new Cajera(nombre, cola, msg -> {
                escribirLog(msg, color);

                // Actualizamos la tarjeta de la cajera segun el mensaje
                SwingUtilities.invokeLater(() -> {
                    if (msg.contains("cobrando a:")) {
                        String cli = msg.substring(msg.indexOf("cobrando a:") + 11).trim();
                        if (lblCli  != null) lblCli.setText(cli);
                        if (lblStat != null) { lblStat.setText("▶  COBRANDO"); lblStat.setForeground(color); }
                    } else if (msg.contains("cerro su caja")) {
                        if (lblCli  != null) lblCli.setText("Finalizado");
                        if (lblStat != null) { lblStat.setText("✔  TERMINO");  lblStat.setForeground(VERDE); }
                    }
                });
            });
            listaCajeras.add(cajera);
        }

        // ExecutorService lanza todas las cajeras al mismo tiempo en hilos separados
        // Aqui es donde ocurre la CONCURRENCIA: varias cajeras cobran al mismo tiempo
        ExecutorService executor = Executors.newFixedThreadPool(numCajeras);
        long tiempoInicio = System.currentTimeMillis();

        for (Cajera c : listaCajeras) {
            executor.submit(c);
        }
        executor.shutdown();

        // Hilo auxiliar que espera a que todas las cajeras terminen
        new Thread(() -> {
            try {
                executor.awaitTermination(120, TimeUnit.SECONDS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }

            // Calculamos los tiempos finales
            long tiempoTotal        = System.currentTimeMillis() - tiempoInicio;
            long tiempoSinHilos     = colaClientes.stream()
                .mapToLong(ClienteProducto::getTiempoTotalProcesamiento).sum();
            double ganancia         = (double) tiempoSinHilos / tiempoTotal;

            // Actualizamos la pantalla con los resultados
            SwingUtilities.invokeLater(() -> {
                for (Cajera c : listaCajeras) {
                    modeloTablaResultados.addRow(new Object[]{
                        c.getNombre(),
                        c.getClientesAtendidos() + " cliente(s)",
                        c.getTiempoTotalTrabajado() + " ms",
                        "✔  Finalizado"
                    });
                }

                lblResumen.setText(String.format(
                    "✔  Tiempo total con concurrencia: %d ms   |   " +
                    "Sin concurrencia seria: %d ms   |   " +
                    "Ganancia: %.1fx mas rapido",
                    tiempoTotal, tiempoSinHilos, ganancia));
                lblResumen.setForeground(VERDE);

                btnIniciar.setEnabled(true);
                btnIniciar.setText("▶  INICIAR COBRO");
                colaClientes.clear();
                modeloCola.clear();

                setStatus("✔  Cobro finalizado en " + tiempoTotal + " ms. Ganancia: " +
                    String.format("%.1f", ganancia) + "x mas rapido con concurrencia.");

                escribirLog("══════════════════════════════════════════════", new Color(180,180,180));
                escribirLog("  ✔  COBRO FINALIZADO", VERDE);
                escribirLog("  Tiempo real con cajeras en paralelo : " + tiempoTotal + " ms", VERDE);
                escribirLog("  Tiempo si fuera una sola cajera     : " + tiempoSinHilos + " ms", AZUL);
                escribirLog(String.format("  La concurrencia fue %.1fx mas rapida", ganancia), AZUL);
                escribirLog("══════════════════════════════════════════════", new Color(180,180,180));
            });
        }).start();

        setStatus("▶  Cobro iniciado con " + numCajeras + " cajera(s) y " +
            colaClientes.size() + " cliente(s) en cola.");
    }

    // Escribe un mensaje en el log con el color de la cajera correspondiente
    void escribirLog(String mensaje, Color color) {
        SwingUtilities.invokeLater(() -> {
            try {
                StyledDocument doc = logArea.getStyledDocument();
                Style estilo = logArea.addStyle("e", null);
                StyleConstants.setForeground(estilo, color);
                StyleConstants.setFontFamily(estilo, "Consolas");
                StyleConstants.setFontSize(estilo, 13);
                doc.insertString(doc.getLength(), mensaje + "\n", estilo);
                logArea.setCaretPosition(doc.getLength());
            } catch (BadLocationException ex) {
                ex.printStackTrace();
            }
        });
    }

    // ════════════════════════════════════════════════════════════════════
    //  COMPONENTES REUTILIZABLES
    // ════════════════════════════════════════════════════════════════════

    // Encabezado azul para los paneles
    JPanel encabezadoPanel(String titulo, Color color) {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(color);
        h.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel lbl = new JLabel(titulo);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(Color.WHITE);
        h.add(lbl, BorderLayout.WEST);
        return h;
    }

    JButton botonPrimario(String texto, Color fondo) {
        JButton b = new JButton(texto);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBackground(fondo);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        b.setAlignmentX(LEFT_ALIGNMENT);
        return b;
    }

    JButton botonOutline(String texto, Color color) {
        JButton b = new JButton(texto);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setForeground(color);
        b.setBackground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(new CompoundBorder(
            BorderFactory.createLineBorder(color),
            BorderFactory.createEmptyBorder(7, 14, 7, 14)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        b.setAlignmentX(LEFT_ALIGNMENT);
        return b;
    }

    JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(new Color(80, 80, 80));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    void alerta(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Aviso", JOptionPane.WARNING_MESSAGE);
    }

    void setStatus(String msg) {
        SwingUtilities.invokeLater(() -> { if (lblEstado != null) lblEstado.setText(msg); });
    }

    JPanel crearEstado() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(230, 235, 242));
        p.setBorder(new CompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, BORDE),
            BorderFactory.createEmptyBorder(6, 16, 6, 16)));
        lblEstado = new JLabel("Sistema listo. Comienza agregando productos al carrito del cliente.");
        lblEstado.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblEstado.setForeground(new Color(90, 90, 90));
        JLabel autor = new JLabel(
            "Didier Alejandro Correa Muñoz  ·  Grupo B020006  ·  IUDigital de Antioquia");
        autor.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        autor.setForeground(new Color(90, 90, 90));
        p.add(lblEstado, BorderLayout.WEST);
        p.add(autor,     BorderLayout.EAST);
        return p;
    }
}