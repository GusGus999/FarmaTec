package com.example.farmatec.controller;

import com.example.farmatec.App;
import com.example.farmatec.model.Lote;
import com.example.farmatec.model.Medicamento;
import com.example.farmatec.model.Sesion;
import com.example.farmatec.model.SesionManager;
import com.example.farmatec.repository.UsuarioRepository;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.util.List;

public class VistaGestionInventario {

    @FXML private Label lblNombreUsuario;

    // Pestaña 1: Monitor de Caducidades (FEFO)
    @FXML private Label lblConteoRojo;
    @FXML private Label lblConteoAmarillo;
    @FXML private Label lblConteoVerde;
    @FXML private TableView<Lote> tblLotesCaducidad;
    @FXML private TableColumn<Lote, String> colLoteCad;
    @FXML private TableColumn<Lote, String> colMedCad;
    @FXML private TableColumn<Lote, String> colUbicacionCad;
    @FXML private TableColumn<Lote, String> colFechaCad;
    @FXML private TableColumn<Lote, String> colDiasCad;
    @FXML private TableColumn<Lote, String> colEstadoCad;
    @FXML private TableColumn<Lote, String> colStockCad;

    // Pestaña 2: Catálogo General
    @FXML private TextField txtBuscador;
    @FXML private Label lblContador;
    @FXML private TableView<Medicamento> tablaMedicamentos;
    @FXML private TableColumn<Medicamento, String> colCodigo;
    @FXML private TableColumn<Medicamento, String> colNombre;
    @FXML private TableColumn<Medicamento, String> colMarca;
    @FXML private TableColumn<Medicamento, String> colPresentacion;
    @FXML private TableColumn<Medicamento, String> colUbicacion;
    @FXML private TableColumn<Medicamento, Double> colPrecioVenta;
    @FXML private TableColumn<Medicamento, String> colStock;

    private final ControladorInventario controlador = new ControladorInventario();
    private final ObservableList<Medicamento> datosTabla = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        Sesion sesionActiva = SesionManager.getSesionActual();
        if (sesionActiva != null && sesionActiva.getUsuario() != null) {
            lblNombreUsuario.setText(sesionActiva.getUsuario().getNombre());
        }

        // Configurar tabla de catálogo
        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigoBarras"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colMarca.setCellValueFactory(new PropertyValueFactory<>("marca"));
        colPresentacion.setCellValueFactory(new PropertyValueFactory<>("presentacion"));
        colUbicacion.setCellValueFactory(new PropertyValueFactory<>("ubicacion"));
        colPrecioVenta.setCellValueFactory(new PropertyValueFactory<>("precioVenta"));
        colStock.setCellValueFactory(cellData -> new SimpleStringProperty("Vigente"));
        tablaMedicamentos.setItems(datosTabla);

        // Configurar tabla de caducidades FEFO
        configurarTablaCaducidades();

        // Cargar datos iniciales
        cargarLotesCaducidad();
        cargarCatalogoGeneral();
    }

    private void configurarTablaCaducidades() {
        colLoteCad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumeroLote()));
        colMedCad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreMedicamento()));
        colUbicacionCad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUbicacionMedicamento()));
        colFechaCad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaCaducidad().toString()));
        colDiasCad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDiasRestantes() + " días"));
        colStockCad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCantidad() + " pz"));

        colEstadoCad.setCellValueFactory(c -> {
            long dias = c.getValue().getDiasRestantes();
            if (dias <= 0) return new SimpleStringProperty("CADUCADO");
            if (dias <= 30) return new SimpleStringProperty("CRÍTICO");
            if (dias <= 60) return new SimpleStringProperty("PRÓXIMO");
            return new SimpleStringProperty("VIGENTE");
        });

        colEstadoCad.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    switch (item) {
                        case "CADUCADO", "CRÍTICO" -> setStyle("-fx-background-color: #A14016; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-alignment: CENTER;");
                        case "PRÓXIMO" -> setStyle("-fx-background-color: #CC883A; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-alignment: CENTER;");
                        default -> setStyle("-fx-background-color: #89A194; -fx-text-fill: #322938; -fx-font-weight: bold; -fx-alignment: CENTER;");
                    }
                }
            }
        });
    }

    @FXML
    public void cargarLotesCaducidad() {
        List<Lote> lotes = controlador.obtenerLotesSemaforizados();
        tblLotesCaducidad.setItems(FXCollections.observableArrayList(lotes));

        long rojos = lotes.stream().filter(l -> l.getDiasRestantes() <= 30).count();
        long amarillos = lotes.stream().filter(l -> l.getDiasRestantes() > 30 && l.getDiasRestantes() <= 60).count();
        long verdes = lotes.stream().filter(l -> l.getDiasRestantes() > 60).count();

        lblConteoRojo.setText(rojos + " Lotes");
        lblConteoAmarillo.setText(amarillos + " Lotes");
        lblConteoVerde.setText(verdes + " Lotes");
    }

    @FXML
    private void cargarCatalogoGeneral() {
        txtBuscador.clear();
        List<Medicamento> todos = controlador.consultarProductos("");
        datosTabla.clear();

        if (todos != null && !todos.isEmpty()) {
            datosTabla.addAll(todos);
            lblContador.setText(todos.size() + " Productos en Catálogo");
        } else {
            lblContador.setText("0 Productos");
        }
    }

    @FXML
    private void onBuscarClick() {
        buscarPorNombreOMarca(txtBuscador.getText());
    }

    public void buscarPorNombreOMarca(String criterio) {
        if (criterio == null || criterio.trim().isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Búsqueda vacía", "Por favor, escribe un nombre o marca para iniciar la búsqueda.");
            return;
        }

        List<Medicamento> resultados = controlador.consultarProductos(criterio.trim());
        datosTabla.clear();

        if (resultados == null || resultados.isEmpty()) {
            lblContador.setText("0 Productos");
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sin resultados", "No se encontraron coincidencias para: " + criterio);
        } else {
            datosTabla.addAll(resultados);
            lblContador.setText(resultados.size() + " Productos en Catálogo");
        }
    }

    @FXML
    public void irAVentas() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("VistaPuntoVenta.fxml"));
            Stage stage = (Stage) tablaMedicamentos.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 1120, 700));
            stage.setTitle("FarmaTec - Punto de Venta");
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void cerrarSesion() {
        Sesion sesion = SesionManager.getSesionActual();
        if (sesion != null) {
            new UsuarioRepository().cerrarSesionBD(sesion);
            SesionManager.limpiar();
        }
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("VistaLogin.fxml"));
            Stage stage = (Stage) tablaMedicamentos.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 900, 540));
            stage.setTitle("FarmaTec - Iniciar Sesión");
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String contenido) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(contenido);
        alerta.showAndWait();
    }
}