package com.example.farmatec.controller;

import com.example.farmatec.app.App;
import com.example.farmatec.model.Lote;
import com.example.farmatec.model.SesionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.time.LocalDate;
import java.util.List;

public class AlertasPromocionesController {

    @FXML private Label lblConteoRojo;
    @FXML private Label lblConteoAmarillo;
    @FXML private Label lblConteoVerde;

    @FXML private TableView<Lote> tblLotes;
    @FXML private TableColumn<Lote, String> colLote;
    @FXML private TableColumn<Lote, String> colMedicamento;
    @FXML private TableColumn<Lote, String> colCaducidad;
    @FXML private TableColumn<Lote, String> colDias;
    @FXML private TableColumn<Lote, String> colSemaforo;
    @FXML private TableColumn<Lote, String> colStock;
    @FXML private TableColumn<Lote, String> colPrecio;

    @FXML private Label lblLoteSeleccionado;
    @FXML private Label lblDetallePrecio;
    @FXML private ComboBox<Double> cmbPorcentaje;
    @FXML private DatePicker dpFechaInicio;
    @FXML private DatePicker dpFechaFin;
    @FXML private Label lblPrecioFinal;
    @FXML private Button btnAplicarPromo;
    @FXML private Button btnBajaMerma;

    private final ControladorInventario controladorInventario = new ControladorInventario();
    private Lote loteSeleccionado;

    @FXML
    public void initialize() {
        if (SesionManager.getSesionActual() != null) {
            controladorInventario.setIdSesionActiva(SesionManager.getSesionActual().getIdSesion());
        }

        cmbPorcentaje.setItems(FXCollections.observableArrayList(10.0, 15.0, 20.0, 25.0, 40.0, 50.0));
        cmbPorcentaje.setValue(40.0);
        dpFechaInicio.setValue(LocalDate.now());
        dpFechaFin.setValue(LocalDate.now().plusDays(15));

        configurarColumnas();
        cargarLotesSemaforizados();

        tblLotes.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            if (actual != null) {
                seleccionarLote(actual);
            }
        });
    }

    private void configurarColumnas() {
        colLote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumeroLote()));
        colMedicamento.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreMedicamento()));
        colCaducidad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaCaducidad().toString()));
        colDias.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDiasRestantes() + " días"));
        colStock.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCantidad() + " pz"));
        colPrecio.setCellValueFactory(c -> new SimpleStringProperty(String.format("$%.2f", c.getValue().getPrecioVentaBase())));

        colSemaforo.setCellValueFactory(c -> {
            long dias = c.getValue().getDiasRestantes();
            if (dias <= 0) return new SimpleStringProperty("CADUCADO");
            if (dias <= 30) return new SimpleStringProperty("CRÍTICO");
            if (dias <= 60) return new SimpleStringProperty("EN RIESGO");
            if (dias <= 90) return new SimpleStringProperty("PREVENTIVO");
            return new SimpleStringProperty("VIGENTE");
        });

        colSemaforo.setCellFactory(col -> new TableCell<>() {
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
                        case "EN RIESGO" -> setStyle("-fx-background-color: #CC883A; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-alignment: CENTER;");
                        case "PREVENTIVO" -> setStyle("-fx-background-color: #89A194; -fx-text-fill: #322938; -fx-font-weight: bold; -fx-alignment: CENTER;");
                        default -> setStyle("-fx-background-color: #CFC89A; -fx-text-fill: #322938; -fx-font-weight: bold; -fx-alignment: CENTER;");
                    }
                }
            }
        });
    }

    @FXML
    public void cargarLotesSemaforizados() {
        List<Lote> lotes = controladorInventario.obtenerLotesSemaforizados();
        tblLotes.setItems(FXCollections.observableArrayList(lotes));

        long rojos = lotes.stream().filter(l -> l.getDiasRestantes() <= 30).count();
        long amarillos = lotes.stream().filter(l -> l.getDiasRestantes() > 30 && l.getDiasRestantes() <= 60).count();
        long verdes = lotes.stream().filter(l -> l.getDiasRestantes() > 60 && l.getDiasRestantes() <= 90).count();

        lblConteoRojo.setText(rojos + (rojos == 1 ? " Lote Crítico" : " Lotes Críticos"));
        lblConteoAmarillo.setText(amarillos + (amarillos == 1 ? " Lote en Riesgo" : " Lotes en Riesgo"));
        lblConteoVerde.setText(verdes + (verdes == 1 ? " Lote Preventivo" : " Lotes Preventivos"));
    }

    private void seleccionarLote(Lote lote) {
        this.loteSeleccionado = lote;
        lblLoteSeleccionado.setText("Lote: " + lote.getNumeroLote() + " — " + lote.getNombreMedicamento());
        lblDetallePrecio.setText(String.format("Precio normal: $%.2f  |  Stock: %d pz",
                lote.getPrecioVentaBase(), lote.getCantidad()));

        double sugerido = controladorInventario.sugerirPorcentajeDescuento(lote);
        if (lote.estaCaducado()) {
            btnAplicarPromo.setDisable(true);
            lblPrecioFinal.setText("Lote caducado: Solo baja por merma");
        } else {
            btnAplicarPromo.setDisable(false);
            if (sugerido > 0 && sugerido < 100) {
                cmbPorcentaje.setValue(sugerido);
            }
            if (!lote.getFechaCaducidad().isBefore(LocalDate.now())) {
                dpFechaFin.setValue(lote.getFechaCaducidad().minusDays(1));
            }
            actualizarVistaPreviaPrecio();
        }
    }

    @FXML
    public void actualizarVistaPreviaPrecio() {
        if (loteSeleccionado == null || loteSeleccionado.estaCaducado()) return;
        double desc = cmbPorcentaje.getValue() != null ? cmbPorcentaje.getValue() : 0.0;
        double precioFinal = loteSeleccionado.getPrecioVentaBase() * (1.0 - desc / 100.0);
        lblPrecioFinal.setText(String.format("Precio con promoción: $%.2f", precioFinal));
    }

    @FXML
    public void aplicarPromocionLote() {
        if (loteSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin selección", "Seleccione un lote de la tabla primero.");
            return;
        }
        if (loteSeleccionado.estaCaducado()) {
            mostrarAlerta(Alert.AlertType.ERROR, "Lote Caducado", "Un medicamento caducado no puede ponerse en oferta; debe darse de baja por merma.");
            return;
        }
        if (dpFechaInicio.getValue() == null || dpFechaFin.getValue() == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Fechas requeridas", "Seleccione la vigencia inicial y final de la promoción.");
            return;
        }

        boolean ok = controladorInventario.aplicarPromocion(
                loteSeleccionado.getIdLote(),
                cmbPorcentaje.getValue(),
                dpFechaInicio.getValue().atStartOfDay(),
                dpFechaFin.getValue().atTime(23, 59, 59)
        );

        if (ok) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Promoción Aplicada",
                    "Descuento del " + cmbPorcentaje.getValue() + "% activado correctamente.");
        } else {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo aplicar la promoción. Verifique las fechas.");
        }
    }

    @FXML
    public void darDeBajaMerma() {
        if (loteSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin selección", "Seleccione el lote que desea retirar por merma.");
            return;
        }

        int cantidad = loteSeleccionado.getCantidad();
        boolean ok = controladorInventario.registrarBajaMerma(loteSeleccionado.getIdLote(), cantidad);
        if (ok) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Baja por Merma Registrada",
                    "El lote " + loteSeleccionado.getNumeroLote() + " fue retirado del inventario.");
            loteSeleccionado = null;
            lblLoteSeleccionado.setText("Seleccione un lote de la tabla");
            lblDetallePrecio.setText("Precio normal: $0.00");
            lblPrecioFinal.setText("Precio con promoción: $0.00");
            cargarLotesSemaforizados();
        } else {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo registrar la baja por merma.");
        }
    }

    @FXML public void irAVentas() { cambiarVista("/com/example/farmatec/VistaPuntoVenta.fxml", "FarmaTec - Punto de Venta", 1140, 710); }
    @FXML public void irAInventario() { cambiarVista("/com/example/farmatec/VistaGestionInventario.fxml", "FarmaTec - Inventario", 1220, 710); }
    @FXML public void irACompras() { cambiarVista("/com/example/farmatec/VistaRecepcionCompras.fxml", "FarmaTec - Recepción de Compras", 1140, 710); }
    @FXML public void volverAlMenu() { cambiarVista("/com/example/farmatec/VistaMenuPrincipal.fxml", "FarmaTec - Panel Principal", 1040, 680); }

    private void cambiarVista(String fxml, String titulo, int ancho, int alto) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) tblLotes.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), ancho, alto));
            stage.setTitle(titulo);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}