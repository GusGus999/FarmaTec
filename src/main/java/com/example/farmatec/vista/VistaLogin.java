package com.example.farmatec.vista;

import com.example.farmatec.app.App;
import com.example.farmatec.controlador.ControladorLogin;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

public class VistaLogin {

    private static final String ICONO_OJO_ABIERTO =
            "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z";

    private static final String ICONO_OJO_CERRADO =
            "M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92c1.51-1.26 2.7-2.89 3.43-4.75-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7zM2 4.27l2.28 2.28.46.46C3.08 8.3 1.78 10.02 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84l.42.42L19.73 22 21 20.73 3.27 3 2 4.27zM7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3 .22 0 .44-.03.65-.08l1.55 1.55c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5 0-.79.2-1.53.53-2.2zm4.31-.78l3.15 3.15.02-.16c0-1.66-1.34-3-3-3l-.17.01z";

    @FXML private ComboBox<String> cmbUsuario;
    @FXML private PasswordField txtCredencial;
    @FXML private TextField txtCredencialVisible;
    @FXML private ToggleButton btnVerPassword;
    @FXML private SVGPath iconoOjo;
    @FXML private Label lblMensajeError;

    private final ControladorLogin controlador = new ControladorLogin();

    @FXML
    public void initialize() {
        cmbUsuario.getItems().addAll(controlador.obtenerUsuarios());
        cmbUsuario.setValue(ControladorLogin.USUARIO_POR_DEFECTO);
        txtCredencialVisible.textProperty().bindBidirectional(txtCredencial.textProperty());
        txtCredencial.setText(controlador.obtenerSugerencia(ControladorLogin.USUARIO_POR_DEFECTO));
    }

    @FXML
    public void alternarVisibilidadPassword() {
        boolean mostrar = btnVerPassword.isSelected();

        txtCredencialVisible.setVisible(mostrar);
        txtCredencialVisible.setManaged(mostrar);
        txtCredencial.setVisible(!mostrar);
        txtCredencial.setManaged(!mostrar);

        iconoOjo.setContent(mostrar ? ICONO_OJO_CERRADO : ICONO_OJO_ABIERTO);

        if (mostrar) {
            txtCredencialVisible.requestFocus();
            txtCredencialVisible.positionCaret(txtCredencialVisible.getText().length());
        } else {
            txtCredencial.requestFocus();
            txtCredencial.positionCaret(txtCredencial.getText().length());
        }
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

    @FXML
    public void abrirRegistroUsuario() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    App.class.getResource("/com/example/farmatec/VistaRegistroUsuario.fxml"));
            Stage stage = (Stage) cmbUsuario.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 900, 540));
            stage.setTitle("FarmaTec - Registro de Usuario");
            stage.centerOnScreen();
        } catch (Exception e) {
            lblMensajeError.setText("Error al abrir el registro: " + e.getMessage());
            e.printStackTrace();
        }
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
