package com.example.farmatec.vista;

import com.example.farmatec.app.App;
import com.example.farmatec.controlador.ControladorInventario;
import com.example.farmatec.modelo.Medicamento;
import com.example.farmatec.modelo.Usuario;
import com.example.farmatec.servicio.ServicioAutenticacion;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import javafx.animation.PauseTransition;
import javafx.geometry.Bounds;
import javafx.scene.input.KeyEvent;
import javafx.stage.Popup;
import javafx.util.Duration;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import java.util.List;

public class VistaGestionInventario {
    @FXML private Label lblNombreUsuario;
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

    @FXML private TextField txtCodigoBarras;
    @FXML private TextField txtNombre;
    @FXML private TextField txtMarca;
    @FXML private TextField txtConcentracion;
    @FXML private TextField txtUbicacion;
    @FXML private TextField txtPresentacion;
    @FXML private TextField txtPrecioCompra;
    @FXML private TextField txtPrecioVenta;

    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;
    @FXML private Button btnRecepcionCompras;
    @FXML private Button btnAlertasPromociones;
    @FXML private Label lblMensaje;

    private static final int MAX_SUGERENCIAS_VISIBLES = 8;
    private static final double ALTO_FILA_SUGERENCIA = 28;

    private final Popup popupSugerencias = new Popup();
    private final ListView<Medicamento> listaSugerencias = new ListView<>();
    private final PauseTransition retardoBusqueda = new PauseTransition(Duration.millis(120));
    private boolean limpiandoBusqueda = false;



    private final ControladorInventario controlador = new ControladorInventario();
    private final ObservableList<Medicamento> datosTabla = FXCollections.observableArrayList();
    private Medicamento medicamentoSeleccionado;
    private boolean puedeEditar = false;

    @FXML
    public void initialize() {
        String nombre = controlador.obtenerNombreUsuarioActual();
        if (nombre != null) {
            lblNombreUsuario.setText(nombre);
        }

        Usuario actual = ServicioAutenticacion.getUsuarioActual();
        this.puedeEditar = actual != null && actual.puedeEditarInventario();

        if (!puedeEditar) {
            btnGuardar.setVisible(false);
            btnGuardar.setManaged(false);
            btnCancelar.setVisible(false);
            btnCancelar.setManaged(false);
            if (btnRecepcionCompras != null) {
                btnRecepcionCompras.setVisible(false);
                btnRecepcionCompras.setManaged(false);
            }
            if (btnAlertasPromociones != null) {
                btnAlertasPromociones.setVisible(false);
                btnAlertasPromociones.setManaged(false);
            }
        }

        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigoBarras"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colMarca.setCellValueFactory(new PropertyValueFactory<>("marca"));
        colPresentacion.setCellValueFactory(new PropertyValueFactory<>("presentacion"));
        colUbicacion.setCellValueFactory(new PropertyValueFactory<>("ubicacion"));
        colPrecioVenta.setCellValueFactory(new PropertyValueFactory<>("precioVenta"));
        colStock.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStockVigente() + " pz"));

        tablaMedicamentos.setItems(datosTabla);
        habilitarFormulario(false);

        tablaMedicamentos.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actualMed) -> {
            if (actualMed != null) {
                mostrarDetallesProducto(actualMed);
            }
        });

        cargarCatalogoGeneral();
        cargarCatalogoGeneral();
        configurarAutocompletado();

    }

    @FXML
    private void cargarCatalogoGeneral() {
        limpiandoBusqueda = true;
        txtBuscador.clear();
        limpiandoBusqueda = false;
        popupSugerencias.hide();
        lblMensaje.setText("");
        limpiarFormulario();
        habilitarFormulario(false);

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
        lblMensaje.setText("");
        if (criterio == null || criterio.trim().isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Búsqueda vacía", "Por favor, escribe un nombre o marca para iniciar la búsqueda.");
            return;
        }

        List<Medicamento> resultados = controlador.consultarProductos(criterio.trim());
        datosTabla.clear();

        if (resultados == null || resultados.isEmpty()) {
            limpiarFormulario();
            habilitarFormulario(false);
            lblContador.setText("0 Productos");
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sin resultados", "No se encontraron coincidencias para: " + criterio);
        } else {
            datosTabla.addAll(resultados);
            lblContador.setText(resultados.size() + " Productos en Catálogo");
        }
    }

    public void mostrarDetallesProducto(Medicamento med) {
        if (med == null) return;
        this.medicamentoSeleccionado = med;

        txtCodigoBarras.setText(med.getCodigoBarras());
        txtNombre.setText(med.getNombre());
        txtMarca.setText(med.getMarca());
        txtConcentracion.setText(med.getConcentracion());
        txtUbicacion.setText(med.getUbicacion());
        txtPresentacion.setText(med.getPresentacion());
        txtPrecioCompra.setText(String.valueOf(med.getPrecioCompra()));
        txtPrecioVenta.setText(String.valueOf(med.getPrecioVenta()));

        habilitarFormulario(this.puedeEditar);
    }

    @FXML
    private void onGuardarClick() {
        if (!puedeEditar) {
            mostrarAlerta(Alert.AlertType.WARNING, "Acceso restringido", "Solo un Administrador o Superusuario puede editar el inventario.");
            return;
        }
        if (medicamentoSeleccionado != null) {
            editarCamposProducto(medicamentoSeleccionado);
        }
    }

    public void editarCamposProducto(Medicamento med) {
        try {
            double precioCompra = Double.parseDouble(txtPrecioCompra.getText().trim());
            double precioVenta = Double.parseDouble(txtPrecioVenta.getText().trim());

            Medicamento medEditado = new Medicamento();
            medEditado.setIdMedicamento(med.getIdMedicamento());
            medEditado.setCodigoBarras(med.getCodigoBarras());
            medEditado.setNombre(txtNombre.getText().trim());
            medEditado.setMarca(txtMarca.getText().trim());
            medEditado.setConcentracion(txtConcentracion.getText().trim());
            medEditado.setPresentacion(txtPresentacion.getText().trim());
            medEditado.setPrecioCompra(precioCompra);
            medEditado.setPrecioVenta(precioVenta);
            medEditado.setUbicacion(txtUbicacion.getText().trim());

            boolean actualizado = controlador.actualizarProducto(medEditado);

            if (actualizado) {
                mostrarAlerta(Alert.AlertType.INFORMATION, "Actualización Exitosa",
                        "Los cambios en " + med.getNombre() + " se han guardado con éxito.");
                if (txtBuscador.getText() == null || txtBuscador.getText().trim().isEmpty()) {
                    cargarCatalogoGeneral();
                } else {
                    buscarPorNombreOMarca(txtBuscador.getText());
                }
            } else {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al actualizar",
                        "No se permiten campos vacíos en Nombre, Marca o Ubicación, ni precios menores o iguales a cero.");
            }
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error de Formato",
                    "Asegúrese de introducir valores numéricos válidos para los precios de compra y venta.");
        }
    }

    @FXML
    private void onCancelarClick() {
        if (medicamentoSeleccionado != null) {
            mostrarDetallesProducto(medicamentoSeleccionado);
            lblMensaje.setText("Modificaciones canceladas.");
        }
    }

    @FXML
    private void volverAlMenu() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("VistaMenuPrincipal.fxml"));
            Stage stage = (Stage) txtBuscador.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 1080, 700));
            stage.setTitle("FarmaTec - Menú Principal");
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void habilitarFormulario(boolean habilitar) {
        txtNombre.setDisable(!habilitar);
        txtMarca.setDisable(!habilitar);
        txtConcentracion.setDisable(!habilitar);
        txtUbicacion.setDisable(!habilitar);
        txtPresentacion.setDisable(!habilitar);
        txtPrecioCompra.setDisable(!habilitar);
        txtPrecioVenta.setDisable(!habilitar);
        btnGuardar.setDisable(!habilitar);
        btnCancelar.setDisable(!habilitar);
    }

    private void limpiarFormulario() {
        medicamentoSeleccionado = null;
        txtCodigoBarras.clear();
        txtNombre.clear();
        txtMarca.clear();
        txtConcentracion.clear();
        txtUbicacion.clear();
        txtPresentacion.clear();
        txtPrecioCompra.clear();
        txtPrecioVenta.clear();
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String contenido) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(contenido);
        alerta.showAndWait();
    }

    @FXML
    public void irAVentas() {
        cambiarVista("/com/example/farmatec/VistaPuntoVenta.fxml", "FarmaTec - Punto de Venta", 1140, 710);
    }

    @FXML
    public void irACompras() {
        cambiarVista("/com/example/farmatec/VistaRecepcionCompras.fxml", "FarmaTec - Recepción de Compras", 1140, 710);
    }

    @FXML
    public void irAAlertas() {
        cambiarVista("/com/example/farmatec/VistaAlertasPromociones.fxml", "FarmaTec - Alertas y Promociones", 1140, 710);
    }

    @FXML
    public void cerrarSesion() {
        new com.example.farmatec.controlador.ControladorVentas().cerrarSesion();
        cambiarVista("/com/example/farmatec/VistaLogin.fxml", "FarmaTec - Iniciar Sesión", 860, 500);
    }

    private void cambiarVista(String fxml, String titulo, int ancho, int alto) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) tablaMedicamentos.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), ancho, alto));
            stage.setTitle(titulo);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void configurarAutocompletado() {
        listaSugerencias.setFixedCellSize(ALTO_FILA_SUGERENCIA);
        listaSugerencias.setFocusTraversable(false);
        listaSugerencias.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Medicamento m, boolean vacio) {
                super.updateItem(m, vacio);
                if (vacio || m == null) {
                    setText(null);
                    return;
                }
                setText(Stream.of(m.getNombre(), m.getConcentracion(), m.getMarca(), m.getPresentacion())
                        .filter(s -> s != null && !s.isBlank())
                        .map(String::trim)
                        .collect(Collectors.joining("  ·  ")));
            }
        });

        popupSugerencias.getContent().add(listaSugerencias);
        popupSugerencias.setAutoHide(true);
        popupSugerencias.setConsumeAutoHidingEvents(false);

        Runnable seleccionar = () -> {
            Medicamento elegido = listaSugerencias.getSelectionModel().getSelectedItem();
            if (elegido == null) return;

            popupSugerencias.hide();
            limpiandoBusqueda = true;
            txtBuscador.setText(elegido.getNombre());
            limpiandoBusqueda = false;

            // Mostrar solo el medicamento elegido en la tabla y abrir su ficha a la derecha
            datosTabla.setAll(elegido);
            lblContador.setText("1 Producto en Catálogo");
            tablaMedicamentos.getSelectionModel().select(elegido);
            mostrarDetallesProducto(elegido);
        };

        listaSugerencias.setOnMouseClicked(e -> seleccionar.run());

        txtBuscador.textProperty().addListener((obs, anterior, texto) -> {
            if (limpiandoBusqueda) return;

            retardoBusqueda.setOnFinished(e -> {
                if (texto == null || texto.isBlank() || txtBuscador.getScene() == null) {
                    popupSugerencias.hide();
                    return;
                }
                List<Medicamento> resultados = controlador.consultarProductos(texto.trim());
                if (resultados == null || resultados.isEmpty()) {
                    popupSugerencias.hide();
                    return;
                }

                listaSugerencias.getItems().setAll(resultados);
                listaSugerencias.getSelectionModel().clearSelection();
                listaSugerencias.setPrefWidth(Math.max(txtBuscador.getWidth(), 340));
                listaSugerencias.setPrefHeight(
                        Math.min(resultados.size(), MAX_SUGERENCIAS_VISIBLES) * ALTO_FILA_SUGERENCIA + 2
                );

                if (!popupSugerencias.isShowing()) {
                    Bounds b = txtBuscador.localToScreen(txtBuscador.getBoundsInLocal());
                    if (b != null) {
                        popupSugerencias.show(txtBuscador, b.getMinX(), b.getMaxY());
                    }
                }
            });
            retardoBusqueda.playFromStart();
        });

        txtBuscador.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (!popupSugerencias.isShowing()) return;

            int indice = listaSugerencias.getSelectionModel().getSelectedIndex();
            int total = listaSugerencias.getItems().size();

            switch (e.getCode()) {
                case DOWN -> {
                    int destino = Math.min(indice + 1, total - 1);
                    listaSugerencias.getSelectionModel().select(destino);
                    listaSugerencias.scrollTo(destino);
                    e.consume();
                }
                case UP -> {
                    int destino = Math.max(indice - 1, 0);
                    listaSugerencias.getSelectionModel().select(destino);
                    listaSugerencias.scrollTo(destino);
                    e.consume();
                }
                case ENTER -> {
                    if (indice >= 0) {
                        seleccionar.run();
                        e.consume();
                    } else {
                        popupSugerencias.hide();
                    }
                }
                case ESCAPE -> {
                    popupSugerencias.hide();
                    e.consume();
                }
                default -> { }
            }
        });

        txtBuscador.focusedProperty().addListener((obs, antes, ahora) -> {
            if (!ahora) popupSugerencias.hide();
        });
    }

}
