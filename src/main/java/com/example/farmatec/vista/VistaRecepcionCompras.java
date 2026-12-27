package com.example.farmatec.vista;

import com.example.farmatec.app.App;
import com.example.farmatec.controlador.ControladorInventario;
import com.example.farmatec.modelo.Lote;
import com.example.farmatec.modelo.Medicamento;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.util.IdentityHashMap;
import java.util.Map;

public class VistaRecepcionCompras {
    @FXML private TextField txtCodigoBarras;
    @FXML private Label lblEstadoProducto;

    @FXML private TextField txtMarca;
    @FXML private TextField txtNombre;
    @FXML private TextField txtConcentracion;
    @FXML private TextField txtPresentacion;
    @FXML private TextField txtPrecioCompra;
    @FXML private TextField txtPrecioVenta;
    @FXML private TextField txtUbicacion;

    @FXML private TextField txtNumeroLote;
    @FXML private DatePicker dpFechaCaducidad;
    @FXML private TextField txtCantidad;
    @FXML private Label lblSugerenciaDemanda;
    @FXML private Label lblNombreUsuario;


    @FXML private TableView<Lote> tblIngresos;
    @FXML private TableColumn<Lote, String> colCodigo;
    @FXML private TableColumn<Lote, String> colMedicamento;
    @FXML private TableColumn<Lote, String> colLote;
    @FXML private TableColumn<Lote, String> colCaducidad;
    @FXML private TableColumn<Lote, String> colCantidad;
    @FXML private TableColumn<Lote, String> colUbicacion;

    private final ControladorInventario controladorInventario = new ControladorInventario();
    private final ObservableList<Lote> historialSesion = FXCollections.observableArrayList();

    private Medicamento medicamentoActual;
    private final Map<Lote, String> codigosPorLote = new IdentityHashMap<>();

    @FXML
    public void initialize() {
        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(codigosPorLote.getOrDefault(c.getValue(), "")));
        colMedicamento.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreMedicamento()));
        colLote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumeroLote()));
        colCaducidad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaCaducidad().toString()));
        colCantidad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCantidad() + " pz"));
        colUbicacion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUbicacionMedicamento()));
        String usuario = controladorInventario.obtenerNombreUsuarioActual();
        if (usuario != null) {
            lblNombreUsuario.setText(usuario);
        }
        tblIngresos.setItems(historialSesion);
    }

    @FXML
    public void capturarCodigoIngreso() {
        String codigo = txtCodigoBarras.getText() == null ? "" : txtCodigoBarras.getText().trim();
        if (codigo.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Código requerido", "Escanee o escriba un código de barras válido.");
            return;
        }

        medicamentoActual = controladorInventario.buscarMedicamentoPorCodigo(codigo);
        if (medicamentoActual != null) {
            lblEstadoProducto.setText("✓ Producto en Catálogo (Puede ajustar precios y sumar lote)");
            lblEstadoProducto.setStyle("-fx-background-color: #89A194; -fx-text-fill: #322938; -fx-font-weight: bold; -fx-padding: 6 14; -fx-background-radius: 8;");

            txtMarca.setText(medicamentoActual.getMarca());
            txtNombre.setText(medicamentoActual.getNombre());
            txtConcentracion.setText(medicamentoActual.getConcentracion());
            txtPresentacion.setText(medicamentoActual.getPresentacion());
            txtPrecioCompra.setText(String.valueOf(medicamentoActual.getPrecioCompra()));
            txtPrecioVenta.setText(String.valueOf(medicamentoActual.getPrecioVenta()));
            txtUbicacion.setText(medicamentoActual.getUbicacion());

            setCamposMedicamentoEditables(false);
            txtPrecioCompra.setEditable(true);
            txtPrecioVenta.setEditable(true);
            lblSugerenciaDemanda.setText("Demanda: " + controladorInventario.verificarDemandaCompra(medicamentoActual.getIdMedicamento()));
            txtNumeroLote.requestFocus();
        } else {
            mostrarFormularioProductoNuevo();
        }
    }

    public void mostrarFormularioProductoNuevo() {
        medicamentoActual = null;
        lblEstadoProducto.setText("⚠ Producto Nuevo: Complete datos del medicamento");
        lblEstadoProducto.setStyle("-fx-background-color: #CC883A; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-padding: 6 14; -fx-background-radius: 8;");

        txtMarca.clear();
        txtNombre.clear();
        txtConcentracion.clear();
        txtPresentacion.clear();
        txtPrecioCompra.clear();
        txtPrecioVenta.clear();
        txtUbicacion.clear();

        setCamposMedicamentoEditables(true);
        lblSugerenciaDemanda.setText("Producto sin registro previo. Complete los datos del medicamento y del lote.");
        txtMarca.requestFocus();
    }

    @FXML
    public void capturarDatosLote() {
        String codigo = txtCodigoBarras.getText() == null ? "" : txtCodigoBarras.getText().trim();
        if (codigo.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Falta código", "Ingrese el código de barras del producto.");
            return;
        }

        try {
            double precioCompra = Double.parseDouble(txtPrecioCompra.getText().trim());
            double precioVenta = Double.parseDouble(txtPrecioVenta.getText().trim());

            if (precioCompra <= 0 || precioVenta <= 0) {
                mostrarAlerta(Alert.AlertType.WARNING, "Precios inválidos",
                        "Los precios de compra y venta deben ser mayores a 0.");
                return;
            }

            Medicamento med;
            if (medicamentoActual != null) {
                medicamentoActual.setPrecioCompra(precioCompra);
                medicamentoActual.setPrecioVenta(precioVenta);
                med = medicamentoActual;
            } else {
                med = new Medicamento(
                        0,
                        codigo,
                        txtMarca.getText().trim(),
                        txtNombre.getText().trim(),
                        txtConcentracion.getText().trim(),
                        txtPresentacion.getText().trim(),
                        precioCompra,
                        precioVenta,
                        txtUbicacion.getText().trim()
                );
            }

            Lote lote = new Lote();
            lote.setNumeroLote(txtNumeroLote.getText() == null ? "" : txtNumeroLote.getText().trim());
            lote.setFechaCaducidad(dpFechaCaducidad.getValue());
            lote.setCantidad(Integer.parseInt(txtCantidad.getText().trim()));

            boolean guardado = controladorInventario.registrarIngresoCompra(med, lote);
            if (guardado) {
                codigosPorLote.put(lote, codigo);
                lote.setNombreMedicamento(med.getNombre() + " " + med.getConcentracion());
                lote.setUbicacionMedicamento(med.getUbicacion());
                historialSesion.add(0, lote);

                mostrarAlerta(Alert.AlertType.INFORMATION, "Ingreso Registrado",
                        "Lote " + lote.getNumeroLote() + " registrado correctamente en el inventario.");
                cancelarCaptura();
            } else {
                mostrarAlerta(Alert.AlertType.ERROR, "Datos Incompletos",
                        "No se pudo guardar: verifique que todos los campos obligatorios estén llenos y que la fecha de caducidad sea futura.");
            }
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Formato Inválido",
                    "Precio de compra, precio de venta y cantidad deben ser valores numéricos válidos.");
        }
    }

    @FXML
    public void cancelarCaptura() {
        medicamentoActual = null;
        txtCodigoBarras.clear();
        txtMarca.clear();
        txtNombre.clear();
        txtConcentracion.clear();
        txtPresentacion.clear();
        txtPrecioCompra.clear();
        txtPrecioVenta.clear();
        txtUbicacion.clear();
        txtNumeroLote.clear();
        dpFechaCaducidad.setValue(null);
        txtCantidad.clear();
        setCamposMedicamentoEditables(true);
        lblEstadoProducto.setText("Esperando lectura de código...");
        lblEstadoProducto.setStyle("-fx-background-color: #CC883A; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-padding: 6 14; -fx-background-radius: 8;");
        lblSugerenciaDemanda.setText("Evaluación de demanda: Verifique el código para revisar stock actual.");
        txtCodigoBarras.requestFocus();
    }

    private void setCamposMedicamentoEditables(boolean editable) {
        txtMarca.setEditable(editable);
        txtNombre.setEditable(editable);
        txtConcentracion.setEditable(editable);
        txtPresentacion.setEditable(editable);
        txtPrecioCompra.setEditable(editable);
        txtPrecioVenta.setEditable(editable);
        txtUbicacion.setEditable(editable);
    }

    @FXML public void irAVentas() { cambiarVista("/com/example/farmatec/VistaPuntoVenta.fxml", "FarmaTec - Punto de Venta", 1140, 710); }
    @FXML public void irAInventario() { cambiarVista("/com/example/farmatec/VistaGestionInventario.fxml", "FarmaTec - Inventario", 1220, 710); }
    @FXML public void irAAlertas() { cambiarVista("/com/example/farmatec/VistaAlertasPromociones.fxml", "FarmaTec - Alertas y Remates", 1140, 710); }
    @FXML public void cerrarSesion() {
        new com.example.farmatec.controlador.ControladorVentas().cerrarSesion();
        cambiarVista("/com/example/farmatec/VistaLogin.fxml", "FarmaTec - Iniciar Sesión", 860, 500);
    }


    private void cambiarVista(String fxml, String titulo, int ancho, int alto) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) txtCodigoBarras.getScene().getWindow();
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