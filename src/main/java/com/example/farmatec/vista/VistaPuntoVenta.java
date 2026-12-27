package com.example.farmatec.vista;

import com.example.farmatec.app.App;
import com.example.farmatec.controlador.ControladorVentas;
import com.example.farmatec.modelo.Descuento;
import com.example.farmatec.modelo.DetalleVenta;
import com.example.farmatec.modelo.Lote;
import com.example.farmatec.modelo.Medicamento;
import com.example.farmatec.modelo.Usuario;
import com.example.farmatec.modelo.Venta;
import com.example.farmatec.servicio.ServicioAutenticacion;

import javafx.animation.PauseTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;


import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class VistaPuntoVenta {
    private static final int MAX_SUGERENCIAS_VISIBLES = 8;
    private static final double ALTO_FILA_SUGERENCIA = 28;

    public String inputCodigo;

    @FXML private Label lblCajero;
    @FXML private Label lblPromocionesActivas;
    @FXML private HBox boxAlertaCaducado;
    @FXML private Label lblMensajeCaducado;
    @FXML private VBox vboxTicketItems;


    @FXML private Button btnRecepcionCompras;
    @FXML private Button btnAlertasPromociones;
    @FXML private Button btnGestionUsuarios;
    @FXML private HBox contenedorPromociones;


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
    @FXML private TableColumn<DetalleVenta, Void> colAcciones;
    @FXML private TableColumn<DetalleVenta, Void> colEliminar;

    @FXML private Label lblTotal;
    @FXML private Text txtTotalOriginal;
    @FXML private Label lblAhorroDescuento;

    @FXML private TextField txtEfectivo;
    @FXML private Label lblCambio;

    private final ControladorVentas controladorVentas = new ControladorVentas();
    private final ObservableList<DetalleVenta> carrito = FXCollections.observableArrayList();
    private List<Descuento> promocionesActivas = new ArrayList<>();
    private Lote loteRechazadoActual;

    private final Popup popupSugerencias = new Popup();
    private final ListView<Medicamento> listaSugerencias = new ListView<>();
    private final PauseTransition retardoBusqueda = new PauseTransition(Duration.millis(120));
    private boolean limpiandoBusqueda = false;

    @FXML
    public void initialize() {
        String nombreCajero = controladorVentas.obtenerNombreCajeroActual();
        if (nombreCajero != null) {
            lblCajero.setText(nombreCajero);
        }

        aplicarPermisosPorRol();

        tblCarrito.setFixedCellSize(42);

        colMedicamento.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreMedicamento()));
        colLote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumeroLote()));
        colCantidad.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCantidad())));

        colPrecioUnit.setCellValueFactory(c -> new SimpleStringProperty(String.format("$%.2f", c.getValue().getPrecioUnitario())));
        colPrecioUnit.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                DetalleVenta d = getTableView().getItems().get(getIndex());
                if (d.getPorcentajeDescuento() > 0) {
                    Label lblFinal = new Label(String.format("$%.2f", d.getPrecioUnitario()));
                    lblFinal.setStyle("-fx-font-weight: bold; -fx-text-fill: #A14016;");

                    Text txtOrig = new Text(String.format("$%.2f", d.getPrecioOriginal()));
                    txtOrig.setStrikethrough(true);
                    txtOrig.setStyle("-fx-fill: #7F8C8D; -fx-font-size: 11px;");

                    HBox box = new HBox(5, lblFinal, txtOrig);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setText(null);
                    setGraphic(box);
                } else {
                    setGraphic(null);
                    setText(String.format("$%.2f", d.getPrecioUnitario()));
                }
            }
        });

        colSubtotal.setCellValueFactory(c -> new SimpleStringProperty(String.format("$%.2f", c.getValue().getSubtotal())));

        tblCarrito.setItems(carrito);
        configurarColAcciones();
        configurarColEliminar();
        txtEfectivo.textProperty().addListener((obs, ant, act) -> calcularCambio());

        promocionesActivas = controladorVentas.obtenerPromocionesActivas();
        mostrarRecordatorioPromociones(promocionesActivas);

        configurarAutocompletado();
    }

    private void aplicarPermisosPorRol() {
        Usuario actual = ServicioAutenticacion.getUsuarioActual();
        boolean esAdminOSuper = actual != null && (actual.esSuperusuario() || actual.esAdministrador());

        if (btnRecepcionCompras != null) {
            btnRecepcionCompras.setVisible(esAdminOSuper);
            btnRecepcionCompras.setManaged(esAdminOSuper);
        }
        if (btnAlertasPromociones != null) {
            btnAlertasPromociones.setVisible(esAdminOSuper);
            btnAlertasPromociones.setManaged(esAdminOSuper);
        }
        if (btnGestionUsuarios != null) {
            btnGestionUsuarios.setVisible(esAdminOSuper);
            btnGestionUsuarios.setManaged(esAdminOSuper);
        }
    }

    /**
     * Configura la columna de acciones con los botones [-] y [+].
     */
    private void configurarColAcciones() {
        colAcciones.setCellFactory(col -> new TableCell<DetalleVenta, Void>() {

            private final Button btnMenos = new Button("−");
            private final Button btnMas   = new Button("+");
            private final HBox contenedor = new HBox(6, btnMenos, btnMas);

            {
                contenedor.setAlignment(Pos.CENTER);
                btnMenos.getStyleClass().add("btn-cantidad-menos");
                btnMas.getStyleClass().add("btn-cantidad-mas");
                btnMenos.setFocusTraversable(false);
                btnMas.setFocusTraversable(false);

                btnMenos.setOnAction(e -> {
                    DetalleVenta d = detalleDeFilaActual();
                    if (d != null) decrementarCantidad(d);
                });
                btnMas.setOnAction(e -> {
                    DetalleVenta d = detalleDeFilaActual();
                    if (d != null) incrementarCantidad(d);
                });
            }

            private DetalleVenta detalleDeFilaActual() {
                int idx = getIndex();
                if (idx < 0 || idx >= getTableView().getItems().size()) return null;
                return getTableView().getItems().get(idx);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                DetalleVenta d = detalleDeFilaActual();
                if (d != null) {
                    btnMas.setDisable(d.getCantidad() >= d.getStockMaximoLote());
                }
                setGraphic(contenedor);
            }
        });
    }

    /**
     * Configura la columna final con un icono de bote de basura rojo por cada fila.
     */
    private void configurarColEliminar() {
        colEliminar.setCellFactory(col -> new TableCell<DetalleVenta, Void>() {
            private final Button btnEliminar = new Button();
            private final HBox contenedor = new HBox(btnEliminar);

            {
                contenedor.setAlignment(Pos.CENTER);

                SVGPath iconoBasura = new SVGPath();
                iconoBasura.setContent("M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z");
                iconoBasura.setFill(Color.web("#E53935"));
                iconoBasura.setScaleX(0.85);
                iconoBasura.setScaleY(0.85);

                btnEliminar.setGraphic(iconoBasura);
                btnEliminar.getStyleClass().add("btn-trash-icon");
                btnEliminar.setTooltip(new Tooltip("Eliminar producto del carrito"));
                btnEliminar.setFocusTraversable(false);

                btnEliminar.setOnAction(e -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < getTableView().getItems().size()) {
                        DetalleVenta d = getTableView().getItems().get(idx);
                        carrito.remove(d);
                        tblCarrito.refresh();
                        actualizarTotales();
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    setGraphic(contenedor);
                }
            }
        });
    }

    private void incrementarCantidad(DetalleVenta detalle) {
        if (detalle.getCantidad() + 1 > detalle.getStockMaximoLote()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Stock máximo alcanzado",
                    "El lote " + detalle.getNumeroLote()
                            + " solo tiene " + detalle.getStockMaximoLote() + " unidades disponibles.");
            return;
        }
        detalle.setCantidad(detalle.getCantidad() + 1);
        tblCarrito.refresh();
        actualizarTotales();
    }

    private void decrementarCantidad(DetalleVenta detalle) {
        if (detalle.getCantidad() <= 1) {
            carrito.remove(detalle);
        } else {
            detalle.setCantidad(detalle.getCantidad() - 1);
        }
        tblCarrito.refresh();
        actualizarTotales();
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
            txtCodigoONombre.clear();
            limpiandoBusqueda = false;
            txtCodigoONombre.requestFocus();

            agregarSugerenciaSeleccionada(elegido);
        };
        listaSugerencias.setOnMouseClicked(e -> seleccionar.run());

        txtCodigoONombre.textProperty().addListener((obs, anterior, texto) -> {
            if (limpiandoBusqueda) return;

            retardoBusqueda.setOnFinished(e -> {
                if (texto == null || texto.isBlank() || txtCodigoONombre.getScene() == null) {
                    popupSugerencias.hide();
                    return;
                }
                List<Medicamento> resultados = controladorVentas.buscarSugerencias(texto);
                if (resultados.isEmpty()) {
                    popupSugerencias.hide();
                    return;
                }

                listaSugerencias.getItems().setAll(resultados);
                listaSugerencias.getSelectionModel().clearSelection();
                listaSugerencias.setPrefWidth(Math.max(txtCodigoONombre.getWidth(), 320));
                listaSugerencias.setPrefHeight(Math.min(resultados.size(), MAX_SUGERENCIAS_VISIBLES) * ALTO_FILA_SUGERENCIA + 2);

                if (!popupSugerencias.isShowing()) {
                    Bounds b = txtCodigoONombre.localToScreen(txtCodigoONombre.getBoundsInLocal());
                    popupSugerencias.show(txtCodigoONombre, b.getMinX(), b.getMaxY());
                }
            });
            retardoBusqueda.playFromStart();
        });

        txtCodigoONombre.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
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

        txtCodigoONombre.focusedProperty().addListener((obs, antes, ahora) -> {
            if (!ahora) popupSugerencias.hide();
        });
    }

    private void agregarSugerenciaSeleccionada(Medicamento med) {
        Lote lote = controladorVentas.procesarSeleccionMedicamento(med);
        if (lote == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin existencias",
                    "El medicamento " + med.getNombre() + " no tiene stock disponible.");
            return;
        }
        procesarLoteParaCarrito(lote);
    }

    private void procesarLoteParaCarrito(Lote lote) {
        if (!controladorVentas.esLoteAptoParaVenta(lote)) {
            this.loteRechazadoActual = lote;
            mostrarAlertaRestrictiva();
            return;
        }
        cerrarAlertaCaducado();
        mostrarLoteSugerido(lote);
        agregarLoteAlCarrito(lote);
    }

    public void buscarUbicacionPorNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Búsqueda", "Escriba el nombre o código del medicamento.");
            return;
        }

        Lote lote = controladorVentas.procesarLecturaVenta(nombre);
        if (lote == null) {
            lote = controladorVentas.consultarUbicacionYSugerirFEFO(nombre);
        }

        if (lote == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "No encontrado", "No hay lotes vigentes para: " + nombre);
        } else if (!controladorVentas.esLoteAptoParaVenta(lote)) {
            this.loteRechazadoActual = lote;
            mostrarAlertaRestrictiva();
        } else {
            cerrarAlertaCaducado();
            mostrarLoteSugerido(lote);
        }
    }

    @FXML
    public void capturarCodigoBarras() {
        this.inputCodigo = txtCodigoONombre.getText() == null ? "" : txtCodigoONombre.getText().trim();
        if (inputCodigo.isEmpty()) return;

        Lote lote = controladorVentas.procesarLecturaVenta(inputCodigo);
        if (lote == null) {
            lote = controladorVentas.consultarUbicacionYSugerirFEFO(inputCodigo);
        }

        if (lote == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin existencias",
                    "No se encontró el medicamento o no tiene stock disponible.");
            return;
        }

        procesarLoteParaCarrito(lote);
        txtCodigoONombre.clear();
    }

    public void mostrarLoteSugerido(Lote lote) {
        if (lote == null) return;
        lblFefoProducto.setText("Producto: " + lote.getNombreMedicamento());
        lblFefoLoteUbicacion.setText("Tomar Lote: " + lote.getNumeroLote() + "   |   Ubicación: " + lote.getUbicacionMedicamento());
        lblFefoCaducidadStock.setText("Caducidad: " + lote.getFechaCaducidad() + " (" + lote.getDiasRestantes() + " días)   |   Stock lote: " + lote.getCantidad() + " pz");
    }

    public void mostrarAlertaRestrictiva() {
        if (loteRechazadoActual != null) {
            lblMensajeCaducado.setText("VENTA BLOQUEADA: El lote " + loteRechazadoActual.getNumeroLote()
                    + " (" + loteRechazadoActual.getNombreMedicamento() + ") venció el " + loteRechazadoActual.getFechaCaducidad()
                    + ". Retírelo del anaquel para baja por merma.");
        } else {
            lblMensajeCaducado.setText("VENTA BLOQUEADA: El lote seleccionado está caducado. Retírelo del anaquel para baja por merma.");
        }
        boxAlertaCaducado.setVisible(true);
        boxAlertaCaducado.setManaged(true);
    }

    public void mostrarRecordatorioPromociones(List<Descuento> activos) {
        contenedorPromociones.getChildren().clear();

        if (activos == null || activos.isEmpty()) {
            Label sinPromos = new Label("Sin descuentos activos hoy.");
            sinPromos.getStyleClass().add("promo-text");
            contenedorPromociones.getChildren().add(sinPromos);
            return;
        }

        for (Descuento d : activos) {
            String texto = (d.getDescripcionLote() != null && !d.getDescripcionLote().isBlank())
                    ? d.getDescripcionLote()
                    : String.format("Oferta -%.0f%%", d.getPorcentaje());

            Button btnPromo = new Button(texto + "  + Agregar");
            btnPromo.setStyle(
                    "-fx-background-color: rgba(255,255,255,0.22);" +
                            "-fx-text-fill: white;" +
                            "-fx-font-weight: bold;" +
                            "-fx-background-radius: 16;" +
                            "-fx-padding: 4 12 4 12;" +
                            "-fx-cursor: hand;"
            );
            btnPromo.setOnAction(e -> agregarPromocionAlCarrito(d));
            contenedorPromociones.getChildren().add(btnPromo);
        }
    }

    private void agregarPromocionAlCarrito(Descuento d) {
        Lote lote = controladorVentas.obtenerLotePorId(d.getIdLote());
        if (lote == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Lote no disponible",
                    "El lote de esta promoción ya no tiene stock disponible.");
            return;
        }
        procesarLoteParaCarrito(lote);
    }




    private void agregarLoteAlCarrito(Lote lote) {
        for (DetalleVenta item : carrito) {
            if (item.getIdLote() == lote.getIdLote()) {
                if (item.getCantidad() + 1 > lote.getCantidad()) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Stock máximo",
                            "El lote " + lote.getNumeroLote() + " solo tiene "
                                    + lote.getCantidad() + " unidades disponibles.");
                    return;
                }
                item.setCantidad(item.getCantidad() + 1);
                item.setStockMaximoLote(lote.getCantidad());
                tblCarrito.refresh();
                actualizarTotales();
                return;
            }
        }

        double precioBase = lote.getPrecioVentaBase();
        double precioFinal = precioBase;
        double pctDescuento = 0.0;
        String etiquetaNombre = lote.getNombreMedicamento();

        Optional<Descuento> promo = controladorVentas.obtenerDescuentoLote(
                lote.getIdLote(), promocionesActivas);
        if (promo.isPresent()) {
            pctDescuento = promo.get().getPorcentaje();
            precioFinal = promo.get().aplicarDescuento(precioBase);
            etiquetaNombre += " (-" + (int) pctDescuento + "%)";
        }

        DetalleVenta nuevo = new DetalleVenta(0, 0, lote.getIdLote(), 1, precioFinal);
        nuevo.setNombreMedicamento(etiquetaNombre);
        nuevo.setNumeroLote(lote.getNumeroLote());
        nuevo.setStockMaximoLote(lote.getCantidad());
        nuevo.setPrecioOriginal(precioBase);
        nuevo.setPorcentajeDescuento(pctDescuento);

        carrito.add(nuevo);
        actualizarTotales();
    }

    @FXML
    public void buscarUbicacionPorNombre() {
        this.inputCodigo = txtCodigoONombre.getText() == null ? "" : txtCodigoONombre.getText().trim();
        buscarUbicacionPorNombre(this.inputCodigo);
    }

    @FXML
    public void quitarItemSeleccionado() {
        DetalleVenta sel = tblCarrito.getSelectionModel().getSelectedItem();
        if (sel != null) {
            carrito.remove(sel);
            tblCarrito.refresh();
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
        String textoEfectivo = txtEfectivo.getText() == null ? "" : txtEfectivo.getText().trim();

        if (textoEfectivo.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Efectivo requerido",
                    "Ingrese el monto recibido antes de confirmar el cobro.");
            txtEfectivo.requestFocus();
            return;
        }

        double recibido;
        try {
            recibido = Double.parseDouble(textoEfectivo);
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Monto inválido",
                    "Ingrese un valor numérico válido en efectivo recibido.");
            txtEfectivo.requestFocus();
            return;
        }

        if (recibido < total) {
            mostrarAlerta(Alert.AlertType.WARNING, "Efectivo insuficiente",
                    String.format("El monto recibido ($%.2f) es menor al total a pagar ($%.2f).", recibido, total));
            txtEfectivo.requestFocus();
            return;
        }

        double cambio = recibido - total;

        Venta venta = new Venta();
        venta.setIdSesion(controladorVentas.obtenerIdSesionActual());

        boolean ok = controladorVentas.confirmarCobro(venta, new ArrayList<>(carrito));
        if (ok) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Venta Registrada",
                    String.format("Cobro completado por $%.2f.\nRecibido: $%.2f  |  Cambio: $%.2f\nInventario actualizado correctamente.",
                            total, recibido, cambio));
            cancelarVenta();
            promocionesActivas = controladorVentas.obtenerPromocionesActivas();
            mostrarRecordatorioPromociones(promocionesActivas);
        } else {
            mostrarAlerta(Alert.AlertType.ERROR, "Error en Venta", "No se pudo completar la operación.");
        }
    }

    @FXML
    public void cancelarVenta() {
        carrito.clear();
        txtEfectivo.clear();
        loteRechazadoActual = null;
        lblFefoProducto.setText("Producto: Esperando lectura...");
        lblFefoLoteUbicacion.setText("Tomar Lote: —  |  Ubicación: —");
        lblFefoCaducidadStock.setText("Caducidad: —  |  Disponibles en lote: —");
        cerrarAlertaCaducado();
        actualizarTotales();
        txtCodigoONombre.requestFocus();
    }

    @FXML
    public void cerrarAlertaCaducado() {
        loteRechazadoActual = null;
        boxAlertaCaducado.setVisible(false);
        boxAlertaCaducado.setManaged(false);
    }

    private double calcularTotalCarrito() {
        return carrito.stream().mapToDouble(DetalleVenta::getSubtotal).sum();
    }

    private void actualizarTotales() {
        double totalFinal = calcularTotalCarrito();
        double totalOriginal = carrito.stream().mapToDouble(DetalleVenta::getSubtotalOriginal).sum();
        double ahorro = totalOriginal - totalFinal;

        lblTotal.setText(String.format("$%.2f", totalFinal));

        if (ahorro > 0.009) {
            txtTotalOriginal.setText(String.format("$%.2f", totalOriginal));
            txtTotalOriginal.setVisible(true);
            txtTotalOriginal.setManaged(true);

            int pctAhorro = (int) Math.round((ahorro / totalOriginal) * 100);
            lblAhorroDescuento.setText(String.format("-%d%%  |  Ahorras $%.2f", pctAhorro, ahorro));
            lblAhorroDescuento.setVisible(true);
            lblAhorroDescuento.setManaged(true);
        } else {
            txtTotalOriginal.setVisible(false);
            txtTotalOriginal.setManaged(false);
            lblAhorroDescuento.setVisible(false);
            lblAhorroDescuento.setManaged(false);
        }

        actualizarTicket();
        calcularCambio();
    }

    private void actualizarTicket() {
        if (vboxTicketItems == null) return;
        vboxTicketItems.getChildren().clear();

        if (carrito.isEmpty()) {
            Label vacio = new Label("Sin productos en el carrito...");
            vacio.setStyle("-fx-text-fill: #8E95A0; -fx-font-style: italic; -fx-font-size: 12px;");
            vboxTicketItems.getChildren().add(vacio);
            return;
        }

        for (DetalleVenta d : carrito) {
            // Quitamos el " (-20%)" del nombre para mostrar el descuento aparte, más limpio
            String nombreLimpio = d.getNombreMedicamento() != null
                    ? d.getNombreMedicamento().replaceAll("\\s*\\(-\\d+(?:\\.\\d+)?%\\)", "")
                    : "Producto";

            Label lblItem = new Label(d.getCantidad() + "x " + nombreLimpio);
            lblItem.setStyle("-fx-text-fill: #F2F2F2; -fx-font-size: 12px; -fx-font-weight: bold;");
            lblItem.setWrapText(true);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label lblSub = new Label(String.format("$%.2f", d.getSubtotal()));
            lblSub.setStyle("-fx-text-fill: #F2F2F2; -fx-font-size: 12px; -fx-font-weight: bold;");
            lblSub.setMinWidth(Region.USE_PREF_SIZE);

            HBox lineaPrincipal = new HBox(6, lblItem, spacer, lblSub);
            lineaPrincipal.setAlignment(Pos.CENTER_LEFT);

            VBox bloqueProducto = new VBox(1, lineaPrincipal);

            if (d.getPorcentajeDescuento() > 0) {
                double ahorroItem = d.getSubtotalOriginal() - d.getSubtotal();
                String textoDesc = String.format(
                        "   Desc. -%.0f%%  (antes $%.2f · -$%.2f)",
                        d.getPorcentajeDescuento(),
                        d.getSubtotalOriginal(),
                        ahorroItem
                );
                Label lblDesc = new Label(textoDesc);
                lblDesc.setStyle("-fx-text-fill: #E5A967; -fx-font-size: 11px;");
                bloqueProducto.getChildren().add(lblDesc);
            }

            vboxTicketItems.getChildren().add(bloqueProducto);
        }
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

    @FXML public void irAInventario() { cambiarVista("/com/example/farmatec/VistaGestionInventario.fxml", "FarmaTec - Inventario", 1220, 710); }
    @FXML public void irACompras() { cambiarVista("/com/example/farmatec/VistaRecepcionCompras.fxml", "FarmaTec - Recepción de Compras", 1140, 710); }
    @FXML public void irAAlertas() { cambiarVista("/com/example/farmatec/VistaAlertasPromociones.fxml", "FarmaTec - Alertas y Remates", 1140, 710); }
    @FXML public void irARegistroUsuario() { cambiarVista("/com/example/farmatec/VistaRegistroUsuario.fxml", "FarmaTec - Gestión de Usuarios", 900, 540); }

    @FXML
    public void cerrarSesion() {
        controladorVentas.cerrarSesion();
        cambiarVista("/com/example/farmatec/VistaLogin.fxml", "FarmaTec - Iniciar Sesión", 860, 500);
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
