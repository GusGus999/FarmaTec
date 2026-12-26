package com.example.farmatec.controlador;

import com.example.farmatec.modelo.Sesion;
import com.example.farmatec.repository.UsuarioRepository;
import com.example.farmatec.servicio.ServicioAutenticacion;

import java.util.List;

public class ControladorLogin {

    public static final String USUARIO_POR_DEFECTO = "sami";

    private final ServicioAutenticacion servicioAutenticacion = new ServicioAutenticacion();
    private final UsuarioRepository usuarioRepository = new UsuarioRepository();

    public List<String> obtenerUsuarios() {
        List<String> usuariosBD = usuarioRepository.obtenerNombresUsuarios();
        if (usuariosBD.isEmpty()) {
            return List.of(USUARIO_POR_DEFECTO);
        }
        return usuariosBD;
    }

    public String obtenerSugerencia(String nombre) {
        return "";
    }

    public String iniciarSesion(String nombre, String credencial) {
        if (nombre == null || nombre.isBlank()) {
            return "Seleccione un usuario.";
        }
        if (credencial == null || credencial.isBlank()) {
            return "Ingrese su contraseña.";
        }
        Sesion sesion = servicioAutenticacion.iniciarSesion(nombre.trim(), credencial);
        if (sesion == null) {
            return "Usuario o contraseña incorrectos.";
        }
        return null;
    }

    public String registrarUsuario(String nombre, String rol, String password, String confirmarPassword) {
        if (nombre == null || nombre.isBlank()) {
            return "Ingrese el nombre completo.";
        }
        if (rol == null || rol.isBlank()) {
            return "Seleccione un rol.";
        }
        if (password == null || password.isBlank()) {
            return "Ingrese una contraseña.";
        }
        if (password.length() < 4) {
            return "La contraseña debe tener al menos 4 caracteres.";
        }
        if (!password.equals(confirmarPassword)) {
            return "Las contraseñas no coinciden.";
        }
        if (usuarioRepository.buscarPorNombre(nombre.trim()) != null) {
            return "Ya existe un usuario con ese nombre.";
        }

        boolean ok = servicioAutenticacion.registrarUsuario(nombre.trim(), rol, password);
        return ok ? null : "No se pudo registrar el usuario en la base de datos.";
    }
}
