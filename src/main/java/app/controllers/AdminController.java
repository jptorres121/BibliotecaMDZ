package app.controllers;

import app.database.BaseDatosReal;
import app.database.ConexionDB;
import app.models.Compra;
import app.models.Obra;
import app.models.Usuario;

import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.event.ActionEvent;
import javafx.stage.Stage;

public class AdminController {

    // ── NAV ──────────────────────────────────────────────
    @FXML private Button btnNavUsuarios;
    @FXML private Button btnNavObras;
    @FXML private Button btnNavCompras;
    @FXML private Button btnNavBD;

    // ── PANELES ──────────────────────────────────────────
    @FXML private HBox panelUsuarios;
    @FXML private HBox panelObras;
    @FXML private HBox panelCompras;
    @FXML private VBox panelBD;

    // ── USUARIOS ─────────────────────────────────────────
    @FXML private ListView<Usuario> listaUsuariosView;
    @FXML private Label lblUsuNombre;
    @FXML private Label lblUsuEmail;
    @FXML private Label lblUsuEstado;
    @FXML private Label lblUsuLibros;

    // ── OBRAS ─────────────────────────────────────────────
    @FXML private VBox      listaObrasCards;
    @FXML private TextField txtTitulo;
    @FXML private TextField txtAutor;
    @FXML private TextField txtPrecio;
    @FXML private TextField txtStock;

    // ── COMPRAS ───────────────────────────────────────────
    @FXML private TableView<Compra>           tablaCompras;
    @FXML private TableColumn<Compra,Integer> colCompId;
    @FXML private TableColumn<Compra,String>  colCompUsuario;
    @FXML private TableColumn<Compra,String>  colCompObra;
    @FXML private TableColumn<Compra,Double>  colCompTotal;
    @FXML private TableColumn<Compra,String>  colCompFecha;
    @FXML private ListView<String>            listaTopObras;
    @FXML private Label lblMayorVendido;
    @FXML private Label lblMayorStock;

    // ── BASE DE DATOS ─────────────────────────────────────
    @FXML private Button btnMySQL;
    @FXML private Button btnSQLite;
    @FXML private Label  lblBDNombre;
    @FXML private Label  lblBDNombreDer;
    @FXML private Label  lblBDPortadaIzq;
    @FXML private Label  lblBDTituloIzq;
    @FXML private Label  lblBDPortadaDer;
    @FXML private Label  lblBDTituloDer;
    @FXML private Label  lblMySQLMentor;
    @FXML private Label  lblMySQLStock;
    @FXML private Label  lblMySQLValor;
    @FXML private Label  lblSQLiteNombre;
    @FXML private Label  lblSQLiteAutor;
    @FXML private ListView<String> listaBDObras;

    // ── ESTADO GLOBAL ─────────────────────────────────────
    private ConexionDB.TipoBD bdActual = ConexionDB.TipoBD.MYSQL;
    private ObservableList<Usuario> listaUsuarios;
    private ObservableList<Compra>  listaCompras;
    private List<Obra> obrasBD = new java.util.ArrayList<>();
    private Obra obraSeleccionadaParaEditar = null; // obra seleccionada para actualizar

    // ─────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        // Iniciar con MySQL
        cambiarBD(ConexionDB.TipoBD.MYSQL);
        resaltarBtnBD(ConexionDB.TipoBD.MYSQL);
    }

    // ══ BD GLOBAL — cambia todos los paneles ══════════════

    /**
     * Cambia la BD activa y recarga usuarios, obras, compras y panel BD.
     */
    private void cambiarBD(ConexionDB.TipoBD tipo) {
        bdActual = tipo;
        ConexionDB.setTipo(tipo);
        if (tipo == ConexionDB.TipoBD.SQLITE) {
            ConexionDB.inicializarSQLite();
        }
        cargarUsuarios();
        cargarObras();
        cargarCompras();
        cargarPanelBD();
    }

    @FXML
    private void seleccionarMySQL() {
        cambiarBD(ConexionDB.TipoBD.MYSQL);
        resaltarBtnBD(ConexionDB.TipoBD.MYSQL);
    }

    @FXML
    private void seleccionarSQLite() {
        cambiarBD(ConexionDB.TipoBD.SQLITE);
        resaltarBtnBD(ConexionDB.TipoBD.SQLITE);
    }

    private void resaltarBtnBD(ConexionDB.TipoBD tipo) {
        String actMySQL  = "-fx-background-color:#DCD6F7; -fx-text-fill:#18122B; -fx-font-weight:bold; -fx-cursor:hand; -fx-padding:8 20; -fx-border-radius:8; -fx-background-radius:8;";
        String actSQLite = "-fx-background-color:#635985; -fx-text-fill:white;   -fx-font-weight:bold; -fx-cursor:hand; -fx-padding:8 20; -fx-border-radius:8; -fx-background-radius:8;";
        String ina       = "-fx-background-color:#443C68; -fx-text-fill:#DCD6F7; -fx-cursor:hand; -fx-padding:8 20; -fx-border-radius:8; -fx-background-radius:8;";
        btnMySQL.setStyle(tipo == ConexionDB.TipoBD.MYSQL   ? actMySQL  : ina);
        btnSQLite.setStyle(tipo == ConexionDB.TipoBD.SQLITE ? actSQLite : ina);
    }

    // ══ NAVEGACIÓN ════════════════════════════════════════
    private void mostrarPanel(Region panel, Button btnActivo) {
        for (Region p : new Region[]{panelUsuarios, panelObras, panelCompras, panelBD}) {
            p.setVisible(false); p.setManaged(false);
        }
        panel.setVisible(true); panel.setManaged(true);

        String inactivo = "-fx-background-color:#443C68; -fx-text-fill:#DCD6F7; -fx-cursor:hand; -fx-border-radius:6; -fx-background-radius:6; -fx-padding:9;";
        String activo   = "-fx-background-color:#DCD6F7; -fx-text-fill:#18122B; -fx-font-weight:bold; -fx-cursor:hand; -fx-border-radius:6; -fx-background-radius:6; -fx-padding:9;";
        for (Button b : new Button[]{btnNavUsuarios, btnNavObras, btnNavCompras, btnNavBD})
            b.setStyle(inactivo);
        btnActivo.setStyle(activo);
    }

    @FXML private void mostrarUsuarios()  { mostrarPanel(panelUsuarios, btnNavUsuarios); }
    @FXML private void mostrarObras()     { mostrarPanel(panelObras,    btnNavObras);    }
    @FXML private void mostrarCompras()   { mostrarPanel(panelCompras,  btnNavCompras);  }
    @FXML private void mostrarBaseDatos() { mostrarPanel(panelBD,       btnNavBD);       }

    // ══ USUARIOS ══════════════════════════════════════════
    private void cargarUsuarios() {
        try {
            listaUsuarios = FXCollections.observableArrayList(BaseDatosReal.getUsuarios());
        } catch (Exception e) {
            listaUsuarios = FXCollections.observableArrayList();
            alerta("Error cargando usuarios de " + bdActual + ":\n" + e.getMessage());
        }
        listaUsuariosView.setItems(listaUsuarios);

        listaUsuariosView.setCellFactory(lv -> new ListCell<Usuario>() {
            @Override
            protected void updateItem(Usuario u, boolean empty) {
                super.updateItem(u, empty);
                if (empty || u == null) { setText(null); setStyle(""); }
                else {
                    setText((u.isHabilitado() ? "[+]" : "[x]") + "  " + u.getNombre());
                    setStyle("-fx-font-size:13; -fx-text-fill:"
                        + (u.isHabilitado() ? "white" : "#e05555")
                        + "; -fx-background-color:transparent;");
                }
            }
        });

        listaUsuariosView.getSelectionModel().selectedItemProperty().addListener(
            (obs, old, u) -> { if (u != null) mostrarDetalleUsuario(u); });

        if (!listaUsuarios.isEmpty())
            listaUsuariosView.getSelectionModel().selectFirst();
        else {
            lblUsuNombre.setText("-"); lblUsuEmail.setText("-");
            lblUsuEstado.setText("-"); lblUsuLibros.setText("-");
        }
    }

    private void mostrarDetalleUsuario(Usuario u) {
        lblUsuNombre.setText(u.getNombre());
        lblUsuEmail.setText(u.getEmail());
        lblUsuEstado.setText(u.isHabilitado() ? "Habilitado" : "Inhabilitado");
        lblUsuEstado.setStyle(u.isHabilitado()
            ? "-fx-text-fill:#10b981; -fx-font-size:11; -fx-font-weight:bold;"
            : "-fx-text-fill:#d9534f; -fx-font-size:11; -fx-font-weight:bold;");
        try {
            String libros = BaseDatosReal.getCompras().stream()
                .filter(c -> c.getUsuario().equals(u.getNombre()))
                .map(Compra::getObra).distinct()
                .collect(Collectors.joining("\n- ", "- ", ""));
            lblUsuLibros.setText(libros.equals("- ") ? "Sin compras registradas" : libros);
        } catch (Exception e) {
            lblUsuLibros.setText("Sin compras registradas");
        }
    }

    @FXML
    private void borrarUsuario() {
        Usuario u = listaUsuariosView.getSelectionModel().getSelectedItem();
        if (u == null) { alerta("Selecciona un usuario."); return; }
        BaseDatosReal.eliminarUsuario(u.getId());
        listaUsuarios.remove(u);
        lblUsuNombre.setText("-"); lblUsuEmail.setText("-");
        lblUsuEstado.setText("-"); lblUsuLibros.setText("-");
    }

    @FXML
    private void inhabilitarUsuario() {
        Usuario u = listaUsuariosView.getSelectionModel().getSelectedItem();
        if (u == null) { alerta("Selecciona un usuario."); return; }
        u.setHabilitado(!u.isHabilitado());
        BaseDatosReal.actualizarUsuario(u);
        listaUsuariosView.refresh();
        mostrarDetalleUsuario(u);
    }

    // ══ OBRAS ═════════════════════════════════════════════
    private void cargarObras() {
        limpiarCamposObra();
        obraSeleccionadaParaEditar = null;
        reconstruirCardsObras();
    }

    private void reconstruirCardsObras() {
        listaObrasCards.getChildren().clear();
        List<Obra> obras;
        try {
            obras = BaseDatosReal.getObras();
        } catch (Exception e) {
            alerta("Error cargando obras de " + bdActual + ":\n" + e.getMessage());
            return;
        }
        for (Obra o : obras)
            listaObrasCards.getChildren().add(crearCardObra(o));
    }

    private HBox crearCardObra(Obra o) {
        HBox card = new HBox(16);
        card.setStyle(o.isHabilitado()
            ? "-fx-background-color:#393053; -fx-padding:16 20; -fx-border-color:#443C68; -fx-border-radius:10; -fx-background-radius:10; -fx-cursor:hand;"
            : "-fx-background-color:#2a1a2a; -fx-padding:16 20; -fx-border-color:#8b0000; -fx-border-radius:10; -fx-background-radius:10; -fx-opacity:0.75; -fx-cursor:hand;");

        // Clic en la card → rellena los campos para editar
        card.setOnMouseClicked(e -> seleccionarObraParaEditar(o, card));

        Label icono = new Label("L");
        icono.setStyle("-fx-font-size:20; -fx-font-weight:bold; -fx-text-fill:#DCD6F7;" +
                       "-fx-background-color:#443C68; -fx-border-color:#635985;" +
                       "-fx-border-radius:8; -fx-background-radius:8; -fx-padding:8 12;");

        VBox info = new VBox(4);
        Label titulo = new Label(o.getTitulo() + (o.isHabilitado() ? "" : "  [INACTIVO]"));
        titulo.setStyle("-fx-font-size:14; -fx-font-weight:bold; -fx-text-fill:" + (o.isHabilitado() ? "white" : "#e05555") + ";");
        Label autor = new Label(o.getAutor());
        autor.setStyle("-fx-font-size:11; -fx-text-fill:#DCD6F7;");
        info.getChildren().addAll(titulo, autor);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        VBox meta = new VBox(6);
        meta.setStyle("-fx-alignment:CENTER_RIGHT;");
        Label precio = new Label("$ " + String.format("%,.0f", o.getPrecio()));
        precio.setStyle("-fx-font-size:14; -fx-font-weight:bold; -fx-text-fill:#eab308;");
        Label stock = new Label("Stock: " + o.getStock());
        stock.setStyle((o.getStock() <= 6
            ? "-fx-background-color:#2a0a0a; -fx-text-fill:#e05555; -fx-border-color:#8b0000;"
            : "-fx-background-color:#0a1a0a; -fx-text-fill:#10b981; -fx-border-color:#1a5a2a;")
            + " -fx-border-radius:20; -fx-background-radius:20; -fx-padding:2 10; -fx-font-size:11; -fx-font-weight:bold;");

        HBox botones = new HBox(8);
        Button btnB = new Button("Borrar");
        btnB.setStyle("-fx-background-color:#d9534f; -fx-text-fill:white; -fx-cursor:hand; -fx-font-size:11; -fx-padding:5 12; -fx-background-radius:5;");
        btnB.setOnAction(e -> {
            if (BaseDatosReal.eliminarObra(o.getId())) reconstruirCardsObras();
            else alerta("Error al eliminar en " + bdActual);
        });

        Button btnI = new Button(o.isHabilitado() ? "Inactivar" : "Activar");
        btnI.setStyle((o.isHabilitado()
            ? "-fx-background-color:#443C68; -fx-text-fill:#DCD6F7;"
            : "-fx-background-color:#10b981; -fx-text-fill:white;")
            + " -fx-cursor:hand; -fx-font-size:11; -fx-padding:5 12; -fx-background-radius:5;");
        btnI.setOnAction(e -> {
            boolean nuevo = !o.isHabilitado();
            if (BaseDatosReal.inactivarObra(o.getId(), nuevo)) {
                o.setHabilitado(nuevo);
                reconstruirCardsObras();
            } else alerta("Error al cambiar estado en " + bdActual);
        });

        botones.getChildren().addAll(btnB, btnI);
        meta.getChildren().addAll(precio, stock, botones);
        card.getChildren().addAll(icono, info, spacer, meta);
        return card;
    }

    /** Al hacer clic en una card, rellena los campos de edición y la resalta */
    private void seleccionarObraParaEditar(Obra o, HBox card) {
        obraSeleccionadaParaEditar = o;
        txtTitulo.setText(o.getTitulo());
        txtAutor.setText(o.getAutor());
        txtPrecio.setText(String.valueOf((int) o.getPrecio()));
        txtStock.setText(String.valueOf(o.getStock()));
        // Resaltar la card seleccionada
        listaObrasCards.getChildren().forEach(node ->
            node.setStyle(node.getStyle().replace("-fx-border-color:#eab308;", "-fx-border-color:#443C68;")));
        card.setStyle("-fx-background-color:#393053; -fx-padding:16 20; -fx-border-color:#eab308; -fx-border-radius:10; -fx-background-radius:10; -fx-cursor:hand;");
    }

    @FXML
    private void agregarObra() {
        try {
            String titulo = txtTitulo.getText().trim();
            String autor  = txtAutor.getText().trim();
            double precio = Double.parseDouble(txtPrecio.getText().trim());
            int    stock  = Integer.parseInt(txtStock.getText().trim());
            if (titulo.isEmpty() || autor.isEmpty()) { alerta("Titulo y autor son obligatorios."); return; }
            if (BaseDatosReal.agregarObra(new Obra(0, titulo, autor, precio, stock))) {
                reconstruirCardsObras();
                limpiarCamposObra();
            } else alerta("Error al agregar en " + bdActual);
        } catch (NumberFormatException e) { alerta("Precio y stock deben ser numeros."); }
    }

    @FXML
    private void actualizarObra() {
        if (obraSeleccionadaParaEditar == null) {
            alerta("Haz clic en una obra de la lista para seleccionarla primero.");
            return;
        }
        try {
            String titulo = txtTitulo.getText().trim();
            String autor  = txtAutor.getText().trim();
            double precio = Double.parseDouble(txtPrecio.getText().trim());
            int    stock  = Integer.parseInt(txtStock.getText().trim());
            if (titulo.isEmpty() || autor.isEmpty()) { alerta("Titulo y autor son obligatorios."); return; }

            obraSeleccionadaParaEditar.setTitulo(titulo);
            obraSeleccionadaParaEditar.setAutor(autor);
            obraSeleccionadaParaEditar.setPrecio(precio);
            obraSeleccionadaParaEditar.setStock(stock);

            if (BaseDatosReal.actualizarObra(obraSeleccionadaParaEditar)) {
                reconstruirCardsObras();
                limpiarCamposObra();
                obraSeleccionadaParaEditar = null;
            } else alerta("Error al actualizar en " + bdActual);
        } catch (NumberFormatException e) { alerta("Precio y stock deben ser numeros."); }
    }

    private void limpiarCamposObra() {
        txtTitulo.clear(); txtAutor.clear(); txtPrecio.clear(); txtStock.clear();
        obraSeleccionadaParaEditar = null;
    }

    // ══ COMPRAS ═══════════════════════════════════════════
    private void cargarCompras() {
        colCompId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colCompUsuario.setCellValueFactory(new PropertyValueFactory<>("usuario"));
        colCompObra.setCellValueFactory(new PropertyValueFactory<>("obra"));
        colCompTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colCompFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));

        List<Compra> compras;
        try {
            compras = BaseDatosReal.getCompras();
        } catch (Exception e) {
            compras = new java.util.ArrayList<>();
        }
        listaCompras = FXCollections.observableArrayList(compras);
        tablaCompras.setItems(listaCompras);
        calcularEstadisticas(compras);
    }

    private void calcularEstadisticas(List<Compra> compras) {
        Map<String,Long> conteo = compras.stream()
            .collect(Collectors.groupingBy(Compra::getObra, Collectors.counting()));

        conteo.entrySet().stream().max(Map.Entry.comparingByValue())
            .ifPresent(e -> lblMayorVendido.setText("Mayor vendido:\n" + e.getKey() + " (" + e.getValue() + " ventas)"));

        try {
            BaseDatosReal.getObras().stream().max(Comparator.comparingInt(Obra::getStock))
                .ifPresent(o -> lblMayorStock.setText("Mayor stock:\n" + o.getTitulo() + " (" + o.getStock() + " uds)"));
        } catch (Exception ignored) {}

        ObservableList<String> top = FXCollections.observableArrayList();
        conteo.entrySet().stream()
            .sorted(Map.Entry.<String,Long>comparingByValue().reversed())
            .forEach(e -> top.add(e.getKey() + "  -  " + e.getValue() + " ventas"));
        listaTopObras.setItems(top);
    }

    @FXML
    private void filtrarMayorVendido() {
        listaCompras.sort((a, b) -> Long.compare(
            listaCompras.stream().filter(c -> c.getObra().equals(b.getObra())).count(),
            listaCompras.stream().filter(c -> c.getObra().equals(a.getObra())).count()));
    }

    @FXML
    private void filtrarMayorStock() {
        try {
            List<Obra> obras = BaseDatosReal.getObras();
            listaCompras.sort((a, b) -> {
                int sa = obras.stream().filter(o -> o.getTitulo().equals(a.getObra())).mapToInt(Obra::getStock).findFirst().orElse(0);
                int sb = obras.stream().filter(o -> o.getTitulo().equals(b.getObra())).mapToInt(Obra::getStock).findFirst().orElse(0);
                return Integer.compare(sb, sa);
            });
        } catch (Exception ignored) {}
    }

    // ══ PANEL BASE DE DATOS ═══════════════════════════════
    private void cargarPanelBD() {
        obrasBD = new java.util.ArrayList<>();
        try { obrasBD = BaseDatosReal.getObras(); } catch (Exception ignored) {}

        ObservableList<String> items = FXCollections.observableArrayList();
        for (Obra o : obrasBD)
            items.add(o.getTitulo() + "  -  " + o.getAutor() + (o.isHabilitado() ? "" : "  [INACTIVO]"));
        listaBDObras.setItems(items);

        String nombre = bdActual == ConexionDB.TipoBD.MYSQL ? "MySQL" : "SQLite";
        lblBDNombre.setText(nombre);
        lblBDNombreDer.setText(nombre);

        listaBDObras.getSelectionModel().selectedIndexProperty().addListener((obs, oldIdx, newIdx) -> {
            int idx = newIdx.intValue();
            if (idx >= 0 && idx < obrasBD.size()) mostrarDetalleBD(obrasBD.get(idx));
        });

        if (!obrasBD.isEmpty()) {
            listaBDObras.getSelectionModel().clearAndSelect(0);
            mostrarDetalleBD(obrasBD.get(0));
        } else {
            lblBDTituloIzq.setText("Sin datos"); lblBDTituloDer.setText("Sin datos");
            lblMySQLMentor.setText("-"); lblMySQLStock.setText("-"); lblMySQLValor.setText("-");
            lblSQLiteNombre.setText("-"); lblSQLiteAutor.setText("-");
        }
    }

    private void mostrarDetalleBD(Obra o) {
        String estado = o.isHabilitado() ? "" : " [INACTIVO]";
        String letra  = bdActual == ConexionDB.TipoBD.MYSQL ? "M" : "S";
        lblBDPortadaIzq.setText(letra);   lblBDTituloIzq.setText(o.getTitulo() + estado);
        lblBDPortadaDer.setText(letra);   lblBDTituloDer.setText(o.getTitulo() + estado);
        lblMySQLMentor.setText(o.getAutor());
        lblMySQLStock.setText(String.valueOf(o.getStock()));
        lblMySQLValor.setText("$ " + String.format("%,.0f", o.getPrecio()));
        lblSQLiteNombre.setText(o.getTitulo());
        lblSQLiteAutor.setText(o.getAutor());
    }

    // ══ CERRAR SESIÓN ═════════════════════════════════════
    @FXML
    private void cerrarSesion(ActionEvent event) {
        try {
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(new FXMLLoader(getClass().getResource("/app/view/login.fxml")).load()));
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ══ UTILIDADES ════════════════════════════════════════
    private void alerta(String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING);
        a.setTitle("Aviso"); a.setHeaderText(null); a.setContentText(msg); a.showAndWait();
    }
}
