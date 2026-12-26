package com.example.farmatec.servicio;

import com.example.farmatec.modelo.Sesion;
import com.example.farmatec.modelo.Usuario;
import com.example.farmatec.repository.UsuarioRepository;
import org.mindrot.jbcrypt.BCrypt;

public class ServicioAutenticacion {
    private static final int BCRYPT_LOG_ROUNDS = 12;
    private static Sesion sesionActual;
    private final UsuarioRepository usuarioRepository = new UsuarioRepository();

    public static String encriptarPassword(String passwordPlana) {
        if (passwordPlana == null || passwordPlana.isBlank()) {
            throw new IllegalArgumentException("La contraseña no puede estar vacía.");
        }
        return BCrypt.hashpw(passwordPlana, BCrypt.gensalt(BCRYPT_LOG_ROUNDS));
    }

    public boolean verificarPassword(String credencialPlana, String hashAlmacenado) {
        if (credencialPlana == null || credencialPlana.isBlank() || hashAlmacenado == null || hashAlmacenado.isBlank()) {
            return false;
        }
        try {
            return BCrypt.checkpw(credencialPlana, hashAlmacenado);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public boolean registrarUsuario(String nombreUsuario, String rol, String passwordPlana) {
        if (nombreUsuario == null || nombreUsuario.isBlank()
                || rol == null || rol.isBlank()
                || passwordPlana == null || passwordPlana.isBlank()) {
            return false;
        }
        String hash = encriptarPassword(passwordPlana);
        return usuarioRepository.guardarUsuarioConHash(nombreUsuario.trim(), rol.trim(), hash);
    }

    public boolean cambiarPassword(int idUsuario, String nuevaPasswordPlana) {
        if (idUsuario <= 0 || nuevaPasswordPlana == null || nuevaPasswordPlana.isBlank()) {
            return false;
        }
        String nuevoHash = encriptarPassword(nuevaPasswordPlana);
        return usuarioRepository.actualizarCredencialHash(idUsuario, nuevoHash);
    }

    public Sesion iniciarSesion(String nombreUsuario, String credencial) {
        if (nombreUsuario == null || nombreUsuario.isBlank()
                || credencial == null || credencial.isBlank()) {
            return null;
        }

        Usuario usuario = usuarioRepository.buscarPorNombre(nombreUsuario.trim());
        if (usuario == null || !verificarPassword(credencial, usuario.getCredencial())) {
            return null;
        }

        Sesion sesion = usuarioRepository.abrirSesion(usuario);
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

    public static Usuario getUsuarioActual() {
        return (sesionActual != null) ? sesionActual.getUsuario() : null;
    }

}