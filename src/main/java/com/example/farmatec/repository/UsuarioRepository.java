package com.example.farmatec.repository;

import com.example.farmatec.configuracion.ConexionBD;
import com.example.farmatec.modelo.Sesion;
import com.example.farmatec.modelo.Usuario;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class UsuarioRepository {

    public Usuario buscarPorNombre(String nombreUsuario) {
        String sqlUser = "SELECT id_usuario, nombre, rol, credencial FROM USUARIO WHERE nombre = ?";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement psUser = conn.prepareStatement(sqlUser)) {
            psUser.setString(1, nombreUsuario);

            try (ResultSet rs = psUser.executeQuery()) {
                if (rs.next()) {
                    return new Usuario(
                            rs.getInt("id_usuario"),
                            rs.getString("nombre"),
                            rs.getString("rol"),
                            rs.getString("credencial")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Sesion abrirSesion(Usuario usuario) {
        if (usuario == null) return null;
        String sqlSesion = "INSERT INTO SESION (id_usuario, inicio) VALUES (?, NOW())";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement psSes = conn.prepareStatement(sqlSesion, Statement.RETURN_GENERATED_KEYS)) {
            psSes.setInt(1, usuario.getIdUsuario());
            psSes.executeUpdate();

            try (ResultSet rsSes = psSes.getGeneratedKeys()) {
                if (rsSes.next()) {
                    Sesion sesion = new Sesion(rsSes.getInt(1), usuario.getIdUsuario(), LocalDateTime.now(), null);
                    sesion.setUsuario(usuario);
                    return sesion;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean guardarUsuarioConHash(String nombre, String rol, String hashCredencial) {
        String sql = "INSERT INTO USUARIO (nombre, rol, credencial) VALUES (?, ?, ?)";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nombre);
            ps.setString(2, rol);
            ps.setString(3, hashCredencial);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean actualizarCredencialHash(int idUsuario, String nuevoHash) {
        String sql = "UPDATE USUARIO SET credencial = ? WHERE id_usuario = ?";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nuevoHash);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public void cerrarSesionBD(Sesion sesion) {
        if (sesion == null) return;
        sesion.cerrarSesion();
        String sql = "UPDATE SESION SET fin = NOW() WHERE id_sesion = ?";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sesion.getIdSesion());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<String> obtenerNombresUsuarios() {
        List<String> nombres = new ArrayList<>();
        String sql = "SELECT nombre FROM USUARIO ORDER BY nombre";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                nombres.add(rs.getString("nombre"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return nombres;
    }

}