package com.example.farmatec.vista;

import com.example.farmatec.app.App;
import com.example.farmatec.controlador.ControladorLogin;
import com.example.farmatec.modelo.Usuario;
import com.example.farmatec.servicio.ServicioAutenticacion;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class VistaRegistroUsuario {

    @FXML private TextField txtNombre;
    @FXML private ComboBox<String> cmbRol;
    @FXML private PasswordField txtPassword;
    @FXML private PasswordField txtConfirmarPassword;
    @FXML private Label lblMensaje;

    private final ControladorLogin controlador = new ControladorLogin();

    @FXML
    public void initialize() {
        Usuario actual = ServicioAutenticacion.getUsuarioActual();
        if (actual != null && actual.esSuperusuario()) {
            cmbRol.getItems().addAll("Administrador", "Despachador");
            cmbRol.setValue("Administrador");
        } else {
            cmbRol.getItems().add("Despachador");
            cmbRol.setValue("Despachador");
            cmbRol.setDisable(true); // El Admin no puede cambiarlo a Administrador
        }
    }


    @FXML
    public void registrarUsuario() {
        String error = controlador.registrarUsuario(
                txtNombre.getText(),
                cmbRol.getValue(),
                txtPassword.getText(),
                txtConfirmarPassword.getText()
        );

        if (error != null) {
            lblMensaje.setText(error);
            return;
        }

        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Usuario registrado");
        alerta.setHeaderText(null);
        alerta.setContentText("El usuario '" + txtNombre.getText().trim() + "' fue creado correctamente.");
        alerta.showAndWait();

        volverAlLogin();
    }

    @FXML
    public void volverAlLogin() {
        try {
            boolean haySesion = ServicioAutenticacion.getUsuarioActual() != null;
            String fxml = haySesion
                    ? "/com/example/farmatec/VistaPuntoVenta.fxml"
                    : "/com/example/farmatec/VistaLogin.fxml";
            int ancho = haySesion ? 1140 : 860;
            int alto = haySesion ? 710 : 500;
            String titulo = haySesion ? "FarmaTec - Punto de Venta" : "FarmaTec - Iniciar Sesión";

            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) txtNombre.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), ancho, alto));
            stage.setTitle(titulo);
            stage.centerOnScreen();
        } catch (Exception e) {
            lblMensaje.setText("Error al cambiar de pantalla: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
