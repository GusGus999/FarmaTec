package com.example.farmatec.modelo;

import org.mindrot.jbcrypt.BCrypt;

public class Usuario {

    private int idUsuario;
    private String nombre;
    private String rol; // "Administrador" o "Despachador"
    private String credencial; // Almacena el hash BCrypt

    public Usuario() {}

    public Usuario(int idUsuario, String nombre, String rol, String credencial) {
        this.idUsuario = idUsuario;
        this.nombre = nombre;
        this.rol = rol;
        this.credencial = credencial;
    }

    public boolean iniciarSesion(String credencialIngresada) {
        if (credencialIngresada == null || credencialIngresada.isBlank()
                || this.credencial == null || this.credencial.isBlank()) {
            return false;
        }
        try {
            return BCrypt.checkpw(credencialIngresada, this.credencial);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public boolean esSuperusuario() {return "Superusuario".equalsIgnoreCase(this.rol);}

    public boolean esAdministrador() {
        return "Administrador".equalsIgnoreCase(this.rol);
    }

    public boolean puedeGestionarUsuarios() { return esSuperusuario() || esAdministrador();}

    public boolean puedeEditarInventario() { return esSuperusuario() || esAdministrador();}


    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public String getCredencial() { return credencial; }
    public void setCredencial(String credencial) { this.credencial = credencial; }
}