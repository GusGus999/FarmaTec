package com.example.farmatec.vista;

import com.example.farmatec.app.App;
import com.example.farmatec.controlador.ControladorLogin;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.stage.Stage;

public class VistaLogin {

    @FXML private ComboBox<String> cmbUsuario;
    @FXML private PasswordField txtCredencial;
    @FXML private Label lblMensajeError;

    private final ControladorLogin controlador = new ControladorLogin();

    @FXML
    public void initialize() {
        cmbUsuario.getItems().addAll(controlador.obtenerUsuarios());
        cmbUsuario.setValue(ControladorLogin.USUARIO_POR_DEFECTO);
        txtCredencial.setText(controlador.obtenerSugerencia(ControladorLogin.USUARIO_POR_DEFECTO));
    }

    @FXML
    public void actualizarSugerenciaPass() {
        lblMensajeError.setText("");
        txtCredencial.setText(controlador.obtenerSugerencia(cmbUsuario.getValue()));
    }

    @FXML
    public void iniciarSesion() {
        String error = controlador.iniciarSesion(cmbUsuario.getValue(), txtCredencial.getText());
        if (error != null) {
            lblMensajeError.setText(error);
            return;
        }
        abrirPuntoVenta();
    }

    private void abrirPuntoVenta() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    App.class.getResource("/com/example/farmatec/VistaPuntoVenta.fxml"));
            Stage stage = (Stage) cmbUsuario.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 1140, 710));
            stage.setTitle("FarmaTec - Punto de Venta");
            stage.centerOnScreen();
        } catch (Exception e) {
            lblMensajeError.setText("Error al iniciar el módulo de ventas: " + e.getMessage());
            e.printStackTrace();
        }
    }
}