package com.example.farmatec.service;

import com.example.farmatec.model.Sesion;
import com.example.farmatec.repository.UsuarioRepository;

public class ServicioAutenticacion {
    // Sesión activa de la aplicación (reemplaza a SesionManager).
    // Es estática para que todos los controladores compartan la misma sesión
    // aunque cada uno cree su propia instancia del servicio.
    private static Sesion sesionActual;

    private final UsuarioRepository usuarioRepository = new UsuarioRepository();

    public Sesion iniciarSesion(String nombreUsuario, String credencial) {
        if (nombreUsuario == null || nombreUsuario.isBlank()
                || credencial == null || credencial.isBlank()) {
            return null;
        }
        Sesion sesion = usuarioRepository.autenticarYAbrirSesion(nombreUsuario.trim(), credencial);
        if (sesion != null) {
            sesionActual = sesion;
        }
        return sesion;
    }

    public void cerrarSesion() {
        if (sesionActual != null) {
            usuarioRepository.cerrarSesionBD(sesionActual);
            sesionActual = null;
        }
    }

    public Sesion getSesionActual() {
        return sesionActual;
    }

    public boolean haySesionActiva() {
        return sesionActual != null;
    }
}