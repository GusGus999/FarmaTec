package com.example.farmatec.controller;

import com.example.farmatec.App;
import com.example.farmatec.model.*;
import com.example.farmatec.repository.MedicamentoRepository;
import com.example.farmatec.repository.UsuarioRepository;
import com.example.farmatec.service.ServicioVentas;
import com.example.farmatec.service.ValidadorCaducidad;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ControladorVentas {

    @FXML private Label lblCajero;
    @FXML private Label lblPromocionesActivas;
    @FXML private HBox boxAlertaCaducado;
    @FXML private Label lblMensajeCaducado;

    @FXML private TextField txtCodigoONombre;
    @FXML private Label lblFefoProducto;
    @FXML private Label lblFefoLoteUbicacion;
    @FXML private Label lblFefoCaducidadStock;

    @FXML private TableView<DetalleVenta> tblCarrito;
    @FXML private TableColumn<DetalleVenta, String> colMedicamento;
    @FXML private TableColumn<DetalleVenta, String> colLote;
    @FXML private TableColumn<DetalleVenta, String> colCantidad;
    @FXML private TableColumn<DetalleVenta, String> colPrecioUnit;
    @FXML private TableColumn<DetalleVenta, String> colSubtotal;

    @FXML private Label lblTotal;
    @FXML private TextField txtEfectivo;
    @FXML private Label lblCambio;

    private final ObservableList<DetalleVenta> carrito = FXCollections.observableArrayList();
    private List<Descuento> promocionesActivas = new ArrayList<>();
    private final ValidadorCaducidad validador = new ValidadorCaducidad();
    private final ServicioVentas servicioVentas = new ServicioVentas();
    private final MedicamentoRepository medRepo = new MedicamentoRepository();


    public Lote consultarUbicacionYSugerirFEFO(String nombre) {
        List<Medicamento> encontrados = medRepo.buscarPorNombreOMarca(nombre);
        if (encontrados.isEmpty()) return null;
        return servicioVentas.obtenerLoteMasProximo(encontrados.get(0).getIdMedicamento());
    }

    public Lote procesarLecturaVenta(String codigoBarras) {
        if (codigoBarras == null || codigoBarras.isBlank()) {
            return null;
        }
        return servicioVentas.procesarLecturaPorCodigo(codigoBarras.trim());
    }

    public boolean confirmarCobro(Venta venta, List<DetalleVenta> detalles) {
        return servicioVentas.registrarSalidaInventario(venta, detalles);
    }


    @FXML
    public void initialize() {
        Sesion sesion = SesionManager.getSesionActual();
        if (sesion != null && sesion.getUsuario() != null) {
            lblCajero.setText(sesion.getUsuario().getNombre());
        }

        colMedicamento.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreMedicamento()));
        colLote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumeroLote()));
        colCantidad.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCantidad())));
        colPrecioUnit.setCellValueFactory(c -> new SimpleStringProperty(String.format("$%.2f", c.getValue().getPrecioUnitario())));
        colSubtotal.setCellValueFactory(c -> new SimpleStringProperty(String.format("$%.2f", c.getValue().getSubtotal())));

        tblCarrito.setItems(carrito);
        txtEfectivo.textProperty().addListener((obs, ant, act) -> calcularCambio());

        cargarPromocionesVigentes();
    }

    private void cargarPromocionesVigentes() {
        promocionesActivas = obtenerRecordatorioPromociones();
        if (promocionesActivas == null || promocionesActivas.isEmpty()) {
            lblPromocionesActivas.setText("Sin descuentos activos hoy.");
        } else {
            String resumen = String.join("   |   ",
                    promocionesActivas.stream().map(Descuento::getDescripcionLote).toList());
            lblPromocionesActivas.setText(resumen);
        }
    }

    @FXML
    public void capturarCodigoBarras() {
        String entrada = txtCodigoONombre.getText() == null ? "" : txtCodigoONombre.getText().trim();
        if (entrada.isEmpty()) return;

        Lote lote = procesarLecturaVenta(entrada);
        if (lote == null) {
            lote = consultarUbicacionYSugerirFEFO(entrada);
        }

        if (lote == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin existencias",
                    "No se encontró el medicamento o no tiene stock disponible.");
            return;
        }

        if (!esLoteAptoParaVenta(lote)) {
            mostrarAlertaRestrictiva(lote);
            txtCodigoONombre.clear();
            return;
        }

        cerrarAlertaCaducado();
        mostrarLoteSugerido(lote);
        agregarLoteAlCarrito(lote);
        txtCodigoONombre.clear();
    }

    @FXML
    public void buscarUbicacionPorNombre() {
        String entrada = txtCodigoONombre.getText() == null ? "" : txtCodigoONombre.getText().trim();
        if (entrada.isEmpty()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Búsqueda", "Escriba el nombre o código del medicamento.");
            return;
        }

        Lote lote = procesarLecturaVenta(entrada);
        if (lote == null) {
            lote = consultarUbicacionYSugerirFEFO(entrada);
        }

        if (lote == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "No encontrado", "No hay lotes vigentes para: " + entrada);
        } else if (!esLoteAptoParaVenta(lote)) {
            mostrarAlertaRestrictiva(lote);
        } else {
            cerrarAlertaCaducado();
            mostrarLoteSugerido(lote);
        }
    }

    private void mostrarLoteSugerido(Lote lote) {
        lblFefoProducto.setText("Producto: " + lote.getNombreMedicamento());
        lblFefoLoteUbicacion.setText("Tomar Lote: " + lote.getNumeroLote() + "   |   Ubicación: " + lote.getUbicacionMedicamento());
        lblFefoCaducidadStock.setText("Caducidad: " + lote.getFechaCaducidad() + " (" + lote.getDiasRestantes() + " días)   |   Stock lote: " + lote.getCantidad() + " pz");
    }

    private void agregarLoteAlCarrito(Lote lote) {
        for (DetalleVenta item : carrito) {
            if (item.getIdLote() == lote.getIdLote()) {
                if (item.getCantidad() + 1 > lote.getCantidad()) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Stock máximo",
                            "El lote " + lote.getNumeroLote() + " solo tiene " + lote.getCantidad() + " unidades disponibles.");
                    return;
                }
                item.setCantidad(item.getCantidad() + 1);
                tblCarrito.refresh();
                actualizarTotales();
                return;
            }
        }

        double precioFinal = lote.getPrecioVentaBase();
        String etiquetaNombre = lote.getNombreMedicamento();

        Optional<Descuento> promo = promocionesActivas.stream()
                .filter(d -> d.getIdLote() == lote.getIdLote())
                .findFirst();

        if (promo.isPresent()) {
            precioFinal = promo.get().aplicarDescuento(precioFinal);
            etiquetaNombre += " (-" + (int) promo.get().getPorcentaje() + "%)";
        }

        DetalleVenta nuevo = new DetalleVenta(0, 0, lote.getIdLote(), 1, precioFinal);
        nuevo.setNombreMedicamento(etiquetaNombre);
        nuevo.setNumeroLote(lote.getNumeroLote());
        carrito.add(nuevo);
        actualizarTotales();
    }

    @FXML
    public void quitarItemSeleccionado() {
        DetalleVenta sel = tblCarrito.getSelectionModel().getSelectedItem();
        if (sel != null) {
            carrito.remove(sel);
            actualizarTotales();
        }
    }

    @FXML
    public void confirmarCobroVenta() {
        if (carrito.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Carrito vacío", "Agregue al menos un medicamento antes de cobrar.");
            return;
        }

        double total = calcularTotalCarrito();
        if (!txtEfectivo.getText().isBlank()) {
            try {
                double recibido = Double.parseDouble(txtEfectivo.getText().trim());
                if (recibido < total) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Efectivo insuficiente", "El monto recibido es menor al total a pagar.");
                    return;
                }
            } catch (NumberFormatException e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Monto inválido", "Ingrese un valor numérico válido en efectivo recibido.");
                return;
            }
        }

        int idSesion = SesionManager.getSesionActual() != null ? SesionManager.getSesionActual().getIdSesion() : 1;
        Venta venta = new Venta();
        venta.setIdSesion(idSesion);

        boolean ok = confirmarCobro(venta, new ArrayList<>(carrito));
        if (ok) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Venta Registrada",
                    String.format("Cobro completado por $%.2f.\nInventario actualizado correctamente.", total));
            cancelarVenta();
            cargarPromocionesVigentes();
        } else {
            mostrarAlerta(Alert.AlertType.ERROR, "Error en Venta", "No se pudo completar la operación.");
        }
    }

    @FXML
    public void cancelarVenta() {
        carrito.clear();
        txtEfectivo.clear();
        lblFefoProducto.setText("Producto: Esperando lectura...");
        lblFefoLoteUbicacion.setText("Tomar Lote: —  |  Ubicación: —");
        lblFefoCaducidadStock.setText("Caducidad: —  |  Disponibles en lote: —");
        cerrarAlertaCaducado();
        actualizarTotales();
        txtCodigoONombre.requestFocus();
    }

    private void mostrarAlertaRestrictiva(Lote lote) {
        lblMensajeCaducado.setText("⛔ VENTA BLOQUEADA: El lote " + lote.getNumeroLote()
                + " (" + lote.getNombreMedicamento() + ") venció el " + lote.getFechaCaducidad()
                + ". Retírelo del anaquel para baja por merma.");
        boxAlertaCaducado.setVisible(true);
        boxAlertaCaducado.setManaged(true);
    }

    @FXML
    public void cerrarAlertaCaducado() {
        boxAlertaCaducado.setVisible(false);
        boxAlertaCaducado.setManaged(false);
    }

    private double calcularTotalCarrito() {
        return carrito.stream().mapToDouble(DetalleVenta::getSubtotal).sum();
    }

    private void actualizarTotales() {
        lblTotal.setText(String.format("$%.2f", calcularTotalCarrito()));
        calcularCambio();
    }

    private void calcularCambio() {
        double total = calcularTotalCarrito();
        try {
            double efectivo = Double.parseDouble(txtEfectivo.getText().trim());
            lblCambio.setText(String.format("$%.2f", Math.max(0.0, efectivo - total)));
        } catch (Exception e) {
            lblCambio.setText("$0.00");
        }
    }

    @FXML public void irAInventario() { cambiarVista("VistaGestionInventario.fxml", "FarmaTec - Inventario", 1220, 710); }
    @FXML public void irACompras() { cambiarVista("VistaRecepcionCompras.fxml", "FarmaTec - Recepción de Compras", 1140, 710); }
    @FXML public void irAAlertas() { cambiarVista("VistaAlertasPromociones.fxml", "FarmaTec - Alertas y Remates", 1140, 710); }
    @FXML public void volverAlMenu() { cambiarVista("VistaMenuPrincipal.fxml", "FarmaTec - Panel Principal", 1040, 680); }

    @FXML
    public void cerrarSesion() {
        Sesion sesion = SesionManager.getSesionActual();
        if (sesion != null) {
            new UsuarioRepository().cerrarSesionBD(sesion);
            SesionManager.limpiar();
        }
        cambiarVista("VistaLogin.fxml", "FarmaTec - Iniciar Sesión", 860, 500);
    }

    public boolean esLoteAptoParaVenta(Lote lote) {
        return validador.validarVigenciaLote(lote);
    }

    public List<Descuento> obtenerRecordatorioPromociones() {
        return servicioVentas.obtenerPromocionesActivas();
    }

    private void cambiarVista(String fxml, String titulo, int ancho, int alto) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) tblCarrito.getScene().getWindow();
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