package com.example.farmatec.controller;

import com.example.farmatec.model.Sesion;
import com.example.farmatec.service.ServicioAutenticacion;

import java.util.List;
import java.util.Map;

public class ControladorLogin {

    public static final String USUARIO_POR_DEFECTO = "Jose Samuel Irineo";

    private static final List<String> USUARIOS = List.of(
            "Angel Gustavo Guzman",
            "Francisco Clemente Hernandez",
            "Jose Samuel Irineo",
            "Perla Rubi Acosta",
            "Leticia Velazquez"
    );

    private static final Map<String, String> SUGERENCIAS = Map.of(
            "Angel Gustavo Guzman", "gus123",
            "Francisco Clemente Hernandez", "admin123",
            "Jose Samuel Irineo", "sam123",
            "Perla Rubi Acosta", "perla123",
            "Leticia Velazquez", "lety123"
    );

    private final ServicioAutenticacion servicioAutenticacion = new ServicioAutenticacion();

    public List<String> obtenerUsuarios() {
        return USUARIOS;
    }

    /** Devuelve la contraseña sugerida, o cadena vacía si no hay. */
    public String obtenerSugerencia(String nombre) {
        return SUGERENCIAS.getOrDefault(nombre, "");
    }

    /**
     * Valida y autentica.
     * @return null si el inicio fue exitoso; en caso contrario, el mensaje de error.
     */
    public String iniciarSesion(String nombre, String credencial) {
        String pass = credencial == null ? "" : credencial.trim();

        if (nombre == null || pass.isEmpty()) {
            return "Ingrese su usuario y contraseña.";
        }

        // El servicio autentica, abre la sesión en BD y la deja como sesión activa
        Sesion sesion = servicioAutenticacion.iniciarSesion(nombre, pass);
        if (sesion == null) {
            return "⛔ Credencial incorrecta o sin conexión a la base de datos.";
        }
        return null;
    }
}