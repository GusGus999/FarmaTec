package com.example.farmatec.controller;

import com.example.farmatec.model.Sesion;
import com.example.farmatec.service.ServicioAutenticacion;

import java.util.List;

public class ControladorLogin {
    /**
     ServicioAutenticacion Auth = new ServicioAutenticacion();
    public ControladorLogin() {
        if (Auth.registrarUsuario("Gustavo", "Administrador", "gusgus")) {
            System.out.println("ok");
        }
    }
     **/

    public static final String USUARIO_POR_DEFECTO = "Gustavo";

    private static final List<String> USUARIOS = List.of(
            "Gustavo",
            "Francisco Clemente Hernandez",
            "Jose Samuel Irineo",
            "Perla Rubi Acosta",
            "Leticia Velazquez"
    );

    private final ServicioAutenticacion servicioAutenticacion = new ServicioAutenticacion();

    public List<String> obtenerUsuarios() {
        return USUARIOS;
    }

    public String obtenerSugerencia(String nombre) {
        return "";
    }

    public String iniciarSesion(String nombre, String credencial) {
        if (nombre == null || nombre.isBlank() || credencial == null || credencial.isEmpty()) {
            return "Ingrese su usuario y contraseña.";
        }

        Sesion sesion = servicioAutenticacion.iniciarSesion(nombre.trim(), credencial);
        if (sesion == null) {
            return "Credencial incorrecta o sin conexión a la base de datos.";
        }
        return null;
    }
}