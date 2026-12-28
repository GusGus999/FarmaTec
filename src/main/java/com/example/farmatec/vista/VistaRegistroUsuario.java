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
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class VistaRegistroUsuario {

    @FXML private Label lblSubtitulo;
    @FXML private VBox panePaso1;
    @FXML private VBox panePaso2;
    @FXML private VBox panePaso3;

    @FXML private ComboBox<String> cmbRol;

    @FXML private ComboBox<String> cmbAutorizador;
    @FXML private PasswordField txtPasswordAuth;

    @FXML private TextField txtNombre;
    @FXML private PasswordField txtPassword;
    @FXML private PasswordField txtConfirmarPassword;
    @FXML private Label lblMensaje;

    private final ControladorLogin controlador = new ControladorLogin();
    private boolean sesionIniciadaEnEstaVista = false;

    @FXML
    public void initialize() {
        cmbRol.getItems().addAll("Despachador", "Administrador");
        cmbRol.setValue("Despachador");

        cmbAutorizador.getItems().addAll(controlador.obtenerUsuarios());
        if (!cmbAutorizador.getItems().isEmpty()) {
            cmbAutorizador.setValue(ControladorLogin.USUARIO_POR_DEFECTO);
        }
        mostrarPaso(1);
    }

    @FXML
    public void irAPasoCredenciales() {
        lblMensaje.setText("");
        Usuario actual = ServicioAutenticacion.getUsuarioActual();

        // Si ya hay sesión activa y tiene permisos suficientes, salta directo al paso 3
        if (actual != null && tienePermisoParaRol(actual, cmbRol.getValue())) {
            lblSubtitulo.setText("Paso 3: Complete los datos del nuevo " + cmbRol.getValue() + ".");
            mostrarPaso(3);
            return;
        }

        String quien = "Administrador".equalsIgnoreCase(cmbRol.getValue())
                ? "un Superusuario"
                : "un Administrador o Superusuario";
        lblSubtitulo.setText("Paso 2: Autorización de " + quien + ".");
        txtPasswordAuth.clear();
        mostrarPaso(2);
    }

    @FXML
    public void verificarAutorizacion() {
        lblMensaje.setText("");
        String error = controlador.iniciarSesion(cmbAutorizador.getValue(), txtPasswordAuth.getText());
        if (error != null) {
            lblMensaje.setText(error);
            return;
        }

        Usuario autorizador = ServicioAutenticacion.getUsuarioActual();
        if (autorizador == null || !tienePermisoParaRol(autorizador, cmbRol.getValue())) {
            lblMensaje.setText("Este usuario no tiene permisos para crear un " + cmbRol.getValue() + ".");
            new ServicioAutenticacion().cerrarSesion();
            return;
        }

        sesionIniciadaEnEstaVista = true;
        lblSubtitulo.setText("Paso 3: Complete los datos del nuevo " + cmbRol.getValue() + ".");
        mostrarPaso(3);
    }

    @FXML
    public void volverAPaso1() {
        lblMensaje.setText("");
        lblSubtitulo.setText("Paso 1: Seleccione el tipo de usuario a crear.");
        mostrarPaso(1);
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
            // Si la sesión se abrió solo para autorizar el registro, se cierra para volver al Login
            if (sesionIniciadaEnEstaVista) {
                new ServicioAutenticacion().cerrarSesion();
                sesionIniciadaEnEstaVista = false;
            }

            boolean haySesion = ServicioAutenticacion.getUsuarioActual() != null;
            String fxml = haySesion
                    ? "/com/example/farmatec/VistaPuntoVenta.fxml"
                    : "/com/example/farmatec/VistaLogin.fxml";
            int ancho = haySesion ? 1140 : 860;
            int alto = haySesion ? 710 : 500;
            String titulo = haySesion ? "FarmaTec - Punto de Venta" : "FarmaTec - Iniciar Sesión";

            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml));
            Stage stage = (Stage) cmbRol.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), ancho, alto));
            stage.setTitle(titulo);
            stage.centerOnScreen();
        } catch (Exception e) {
            lblMensaje.setText("Error al cambiar de pantalla: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private boolean tienePermisoParaRol(Usuario u, String rolNuevo) {
        if ("Administrador".equalsIgnoreCase(rolNuevo)) {
            return u.esSuperusuario();
        }
        return u.puedeGestionarUsuarios();
    }

    private void mostrarPaso(int paso) {
        panePaso1.setVisible(paso == 1);
        panePaso1.setManaged(paso == 1);
        panePaso2.setVisible(paso == 2);
        panePaso2.setManaged(paso == 2);
        panePaso3.setVisible(paso == 3);
        panePaso3.setManaged(paso == 3);
    }
}
