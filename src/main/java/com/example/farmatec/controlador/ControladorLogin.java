package com.example.farmatec.controlador;

import com.example.farmatec.modelo.Sesion;
import com.example.farmatec.modelo.Usuario;
import com.example.farmatec.repository.UsuarioRepository;
import com.example.farmatec.servicio.ServicioAutenticacion;

import java.util.List;

public class ControladorLogin {

    public static final String USUARIO_POR_DEFECTO = "SuperAdmin";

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

    public String registrarUsuario(String nombre, String rolNuevo, String password, String confirmarPassword) {
        Usuario actual = ServicioAutenticacion.getUsuarioActual();
        if (actual == null || !actual.puedeGestionarUsuarios()) {
            return "No tienes permisos para crear usuarios.";
        }

        // Regla de jerarquía: Admin solo puede crear Despachadores
        if (actual.esAdministrador() && !"Despachador".equalsIgnoreCase(rolNuevo)) {
            return "Un Administrador solo puede crear usuarios de tipo Despachador.";
        }

        // Nadie puede crear otro Superusuario desde la interfaz
        if ("Superusuario".equalsIgnoreCase(rolNuevo)) {
            return "No es posible crear otro Superusuario desde aquí.";
        }

        if (nombre == null || nombre.isBlank()) {
            return "Ingrese el nombre completo.";
        }
        if (password == null || password.length() < 4) {
            return "La contraseña debe tener al menos 4 caracteres.";
        }
        if (!password.equals(confirmarPassword)) {
            return "Las contraseñas no coinciden.";
        }
        if (usuarioRepository.buscarPorNombre(nombre.trim()) != null) {
            return "Ya existe un usuario con ese nombre.";
        }

        boolean ok = servicioAutenticacion.registrarUsuario(nombre.trim(), rolNuevo, password);
        return ok ? null : "No se pudo registrar el usuario.";
    }
}
