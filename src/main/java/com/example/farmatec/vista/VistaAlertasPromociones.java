package com.example.farmatec.vista;

import com.example.farmatec.app.App;
import com.example.farmatec.controlador.ControladorInventario;
import com.example.farmatec.modelo.Descuento;
import com.example.farmatec.modelo.Lote;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class VistaAlertasPromociones {

    @FXML private Label lblNombreUsuario;
    @FXML private Label lblContadorAlertas;

    @FXML private TableView<Lote> tablaLotesSemaforo;
    @FXML private TableColumn<Lote, String> colCodigo;
    @FXML private TableColumn<Lote, String> colMedicamento;
    @FXML private TableColumn<Lote, String> colLote;
    @FXML private TableColumn<Lote, String> colCaducidad;
    @FXML private TableColumn<Lote, String> colDiasRestantes;
    @FXML private TableColumn<Lote, String> colStock;
    @FXML private TableColumn<Lote, String> colEstadoSemaforo;

    @FXML private TableView<Descuento> tablaPromociones;
    @FXML private TableColumn<Descuento, String> colPromoDescripcion;
    @FXML private TableColumn<Descuento, String> colPromoTipo;
    @FXML private TableColumn<Descuento, String> colPromoInicio;
    @FXML private TableColumn<Descuento, String> colPromoFin;

    @FXML private Label lblLoteSeleccionado;
    @FXML private Label lblDescuentoSugerido;
    @FXML private TextField txtPorcentajeDescuento;
    @FXML private DatePicker dpFechaInicio;
    @FXML private DatePicker dpFechaFin;
    @FXML private TextField txtCantidadMerma;

    @FXML private Button btnAplicarPromocion;
    @FXML private Button btnRegistrarMerma;

    private final ControladorInventario controladorInventario = new ControladorInventario();
    private final ObservableList<Lote> lotesSemaforizados = FXCollections.observableArrayList();
    private final ObservableList<Descuento> promocionesActivas = FXCollections.observableArrayList();
    private Lote loteSeleccionado;

    private static final DateTimeFormatter FMT_FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    public void initialize() {
        String usuario = controladorInventario.obtenerNombreUsuarioActual();
        if (usuario != null) {
            lblNombreUsuario.setText(usuario);
        }

        // Configurar tabla de lotes semaforizados
        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getIdLote())));
        colMedicamento.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreMedicamento()));
        colLote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumeroLote()));
        colCaducidad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaCaducidad().toString()));
        colDiasRestantes.setCellValueFactory(c -> {
            long dias = c.getValue().getDiasRestantes();
            return new SimpleStringProperty(dias <= 0 ? "Vencido (" + dias + "d)" : dias + " días");
        });
        colStock.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCantidad() + " pz"));
        colEstadoSemaforo.setCellValueFactory(c -> new SimpleStringProperty(obtenerEtiquetaSemaforo(c.getValue())));

        // Colorear fila según semáforo
        // Colorear fila según semáforo usando clases CSS (evita bugs de reciclado)
        tablaLotesSemaforo.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Lote lote, boolean empty) {
                super.updateItem(lote, empty);
                getStyleClass().removeAll("fila-caducada", "fila-roja", "fila-amarilla", "fila-verde");
                if (!empty && lote != null) {
                    long dias = lote.getDiasRestantes();
                    if (dias <= 0) {
                        getStyleClass().add("fila-caducada");
                    } else if (dias <= 30) {
                        getStyleClass().add("fila-roja");
                    } else if (dias <= 60) {
                        getStyleClass().add("fila-amarilla");
                    } else if (dias <= 90) {
                        getStyleClass().add("fila-verde");
                    }
                }

            }
        });


        tablaLotesSemaforo.setItems(lotesSemaforizados);

        // Configurar tabla de promociones activas
        colPromoDescripcion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescripcionLote()));
        colPromoTipo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipoDescuento()));
        colPromoInicio.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaInicio().format(FMT_FECHA_HORA)));
        colPromoFin.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaFin().format(FMT_FECHA_HORA)));
        tablaPromociones.setItems(promocionesActivas);

        // Listener al seleccionar un lote
        tablaLotesSemaforo.getSelectionModel().selectedItemProperty().addListener((obs, ant, actual) -> {
            if (actual != null) {
                seleccionarLote(actual);
            }
        });

        cargarLotesSemaforizados();
        cargarPromocionesActivas();
        limpiarFormulario();
    }

    private String obtenerEtiquetaSemaforo(Lote lote) {
        long dias = lote.getDiasRestantes();
        if (dias <= 0) return "CADUCADO (Merma)";
        if (dias <= 30) return "ROJO (<= 30 días)";
        if (dias <= 60) return "AMARILLO (<= 60 días)";
        if (dias <= 90) return "VERDE (Preventivo)";
        return "VIGENTE (> 90 días)";
    }

    @FXML
    public void cargarLotesSemaforizados() {
        List<Lote> lotes = controladorInventario.obtenerLotesSemaforizados();
        lotesSemaforizados.setAll(lotes);

        long enAlerta = lotes.stream().filter(l -> l.getDiasRestantes() <= 60).count();
        lblContadorAlertas.setText(enAlerta + " Lotes en Alerta / " + lotes.size() + " Total");
    }

    @FXML
    public void cargarPromocionesActivas() {
        List<Descuento> activas = controladorInventario.obtenerPromocionesActivas();
        promocionesActivas.setAll(activas);
    }

    public void seleccionarLote(Lote lote) {
        this.loteSeleccionado = lote;
        lblLoteSeleccionado.setText(lote.getNombreMedicamento() + " — Lote: " + lote.getNumeroLote()
                + " (Stock: " + lote.getCantidad() + " pz, Caduca: " + lote.getFechaCaducidad() + ")");

        calcularSugerenciaDescuento();

        dpFechaInicio.setValue(LocalDate.now());
        // Sugerir fecha fin hasta la caducidad o 15 días si caduca después
        LocalDate fechaFinSugerida = lote.getFechaCaducidad().isAfter(LocalDate.now())
                ? lote.getFechaCaducidad()
                : LocalDate.now().plusDays(7);
        dpFechaFin.setValue(fechaFinSugerida);

        txtCantidadMerma.setText(String.valueOf(lote.getCantidad()));

        boolean caducado = lote.getDiasRestantes() <= 0;
        btnAplicarPromocion.setDisable(caducado);
        txtPorcentajeDescuento.setDisable(caducado);
    }

    public void calcularSugerenciaDescuento() {
        if (loteSeleccionado == null) return;
        double sugerido = controladorInventario.sugerirPorcentajeDescuento(loteSeleccionado);
        if (sugerido >= 100.0) {
            lblDescuentoSugerido.setText("Sugerencia: Lote vencido — Proceder a Baja por Merma");
            txtPorcentajeDescuento.clear();
        } else if (sugerido > 0) {
            lblDescuentoSugerido.setText("Sugerencia sistema: " + (int) sugerido + "% de descuento");
            txtPorcentajeDescuento.setText(String.valueOf((int) sugerido));
        } else {
            lblDescuentoSugerido.setText("Sugerencia sistema: 0% (Lote con > 90 días)");
            txtPorcentajeDescuento.setText("10");
        }
    }

    @FXML
    public void onAplicarPromocionClick() {
        if (loteSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin selección", "Seleccione un lote de la tabla superior.");
            return;
        }
        if (loteSeleccionado.getDiasRestantes() <= 0) {
            mostrarAlerta(Alert.AlertType.ERROR, "Lote Caducado", "No se puede aplicar promoción a un lote vencido. Regístrelo como merma.");
            return;
        }

        try {
            double porcentaje = Double.parseDouble(txtPorcentajeDescuento.getText().trim());
            LocalDate inicio = dpFechaInicio.getValue();
            LocalDate fin = dpFechaFin.getValue();

            if (inicio == null || fin == null) {
                mostrarAlerta(Alert.AlertType.WARNING, "Fechas requeridas", "Seleccione fecha de inicio y fecha de fin.");
                return;
            }

            double precioVenta = loteSeleccionado.getPrecioVentaBase();
            double precioCompra = controladorInventario.obtenerPrecioCompra(loteSeleccionado.getIdMedicamento());

            double descuentoMaximo = 0.0;
            if (precioVenta > 0 && precioCompra < precioVenta) {
                descuentoMaximo = Math.floor(((precioVenta - precioCompra) / precioVenta) * 10000.0) / 100.0;
            }

            if (porcentaje <= 0 || porcentaje > descuentoMaximo) {
                mostrarAlerta(
                        Alert.AlertType.WARNING,
                        "Descuento no permitido",
                        String.format(
                                "Para no vender por debajo del costo ($%.2f), el descuento máximo permitido para este medicamento es %.2f%%.",
                                precioCompra, descuentoMaximo
                        )
                );
                return;
            }

            LocalDateTime dtInicio = inicio.atStartOfDay();
            LocalDateTime dtFin = fin.atTime(LocalTime.MAX);

            boolean ok = controladorInventario.aplicarPromocion(
                    loteSeleccionado.getIdLote(), porcentaje, dtInicio, dtFin
            );

            if (ok) {
                mostrarAlerta(Alert.AlertType.INFORMATION, "Promoción Aplicada",
                        "Descuento del " + porcentaje + "% activado para el lote " + loteSeleccionado.getNumeroLote() + ".");
                cargarPromocionesActivas();
                limpiarFormulario();
            } else {
                mostrarAlerta(Alert.AlertType.ERROR, "Datos Inválidos",
                        "Verifique que el porcentaje sea válido y que la fecha fin sea posterior al inicio.");
            }
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Formato Inválido", "Ingrese un porcentaje numérico válido.");
        }
    }


    @FXML
    public void onRegistrarMermaClick() {
        if (loteSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin selección", "Seleccione el lote a dar de baja por merma.");
            return;
        }

        try {
            int cantidad = Integer.parseInt(txtCantidadMerma.getText().trim());
            int stockActual = loteSeleccionado.getCantidad();

            if (cantidad <= 0 || cantidad > stockActual) {
                mostrarAlerta(Alert.AlertType.WARNING, "Cantidad inválida",
                        "Ingrese una cantidad entre 1 y " + stockActual + " unidades.");
                return;
            }

            int restante = stockActual - cantidad;
            String mensajeConfirmacion = (restante == 0)
                    ? "¿Confirma dar de baja las " + cantidad + " unidades restantes del lote "
                      + loteSeleccionado.getNumeroLote() + " (" + loteSeleccionado.getNombreMedicamento()
                      + ")?\nEl stock pasará a 0 y se marcará como Caducado."
                    : "¿Confirma dar de baja " + cantidad + " unidades del lote "
                      + loteSeleccionado.getNumeroLote() + " (" + loteSeleccionado.getNombreMedicamento()
                      + ")?\nQuedarán " + restante + " pz en este lote.";

            Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
            confirmacion.setTitle("Confirmar Baja por Merma");
            confirmacion.setHeaderText(null);
            confirmacion.setContentText(mensajeConfirmacion);

            if (confirmacion.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                boolean ok = controladorInventario.registrarBajaMerma(loteSeleccionado.getIdLote(), cantidad);
                if (ok) {
                    mostrarAlerta(Alert.AlertType.INFORMATION, "Merma Registrada",
                            "Se retiraron " + cantidad + " pz del lote " + loteSeleccionado.getNumeroLote()
                            + ". Stock restante: " + restante + " pz.");
                    cargarLotesSemaforizados();
                    cargarPromocionesActivas();
                    limpiarFormulario();
                } else {
                    mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo registrar la baja por merma.");
                }
            }
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Formato Inválido", "Ingrese una cantidad entera válida.");
        }
    }

    @FXML
    public void limpiarFormulario() {
        loteSeleccionado = null;
        tablaLotesSemaforo.getSelectionModel().clearSelection();
        lblLoteSeleccionado.setText("Seleccione un lote de la tabla...");
        lblDescuentoSugerido.setText("Sugerencia sistema: —");
        txtPorcentajeDescuento.clear();
        txtPorcentajeDescuento.setDisable(false);
        dpFechaInicio.setValue(LocalDate.now());
        dpFechaFin.setValue(LocalDate.now().plusDays(15));
        txtCantidadMerma.clear();
        btnAplicarPromocion.setDisable(false);
    }

    @FXML public void irAVentas() { cambiarVista("/com/example/farmatec/VistaPuntoVenta.fxml", "FarmaTec - Punto de Venta", 1140, 710); }
    @FXML public void irAInventario() { cambiarVista("/com/example/farmatec/VistaGestionInventario.fxml", "FarmaTec - Inventario", 1220, 710); }
    @FXML public void irACompras() { cambiarVista("/com/example/farmatec/VistaRecepcionCompras.fxml", "FarmaTec - Recepción de Compras", 1140, 710); }
    @FXML public void cerrarSesion() {
        new com.example.farmatec.controlador.ControladorVentas().cerrarSesion();
        cambiarVista("/com/example/farmatec/VistaLogin.fxml", "FarmaTec - Iniciar Sesión", 860, 500);
    }


    private void cambiarVista(String fxml, String titulo, int ancho, int alto) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) tablaLotesSemaforo.getScene().getWindow();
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
