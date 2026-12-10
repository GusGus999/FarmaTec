package com.example.farmatec.app;

import com.example.farmatec.service.ServicioAutenticacion;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

public class App extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/com/example/farmatec/VistaLogin.fxml"));
        Scene scene = new Scene(loader.load(), 860, 500);
        stage.setTitle("FarmaTec");
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}