package com.example.farmatec.controller;

import com.example.farmatec.model.Descuento;
import com.example.farmatec.model.DetalleVenta;
import com.example.farmatec.model.Lote;
import com.example.farmatec.model.Sesion;
import com.example.farmatec.model.SesionManager;
import com.example.farmatec.model.Venta;
import com.example.farmatec.repository.UsuarioRepository;
import com.example.farmatec.service.ServicioVentas;
import com.example.farmatec.service.ValidadorCaducidad;

import java.util.List;
import java.util.Optional;

public class ControladorVentas {
    private final ValidadorCaducidad validador = new ValidadorCaducidad();
    private final ServicioVentas servicioVentas = new ServicioVentas();
    private final UsuarioRepository usuarioRepository = new UsuarioRepository();

    public Lote consultarUbicacionYSugerirFEFO(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return null;
        }
        return servicioVentas.consultarUbicacionYSugerirFEFO(nombre.trim());
    }

    public Lote procesarLecturaVenta(String codigoBarras) {
        if (codigoBarras == null || codigoBarras.isBlank()) {
            return null;
        }
        return servicioVentas.procesarLecturaPorCodigo(codigoBarras.trim());
    }

    public boolean confirmarCobro(Venta venta, List<DetalleVenta> detalles) {
        if (venta == null || detalles == null || detalles.isEmpty()) {
            return false;
        }
        return servicioVentas.registrarSalidaInventario(venta, detalles);
    }

    public boolean esLoteAptoParaVenta(Lote lote) {
        return validador.validarVigenciaLote(lote);
    }

    public List<Descuento> obtenerPromocionesActivas() {
        return servicioVentas.obtenerPromocionesActivas();
    }

    public Optional<Descuento> obtenerDescuentoLote(int idLote, List<Descuento> promocionesActivas) {
        if (promocionesActivas == null) {
            return Optional.empty();
        }
        return promocionesActivas.stream()
                .filter(d -> d.getIdLote() == idLote)
                .findFirst();
    }

    public String obtenerNombreCajeroActual() {
        Sesion sesion = SesionManager.getSesionActual();
        if (sesion != null && sesion.getUsuario() != null) {
            return sesion.getUsuario().getNombre();
        }
        return null;
    }

    public int obtenerIdSesionActual() {
        Sesion sesion = SesionManager.getSesionActual();
        return sesion != null ? sesion.getIdSesion() : 1;
    }

    public void cerrarSesion() {
        Sesion sesion = SesionManager.getSesionActual();
        if (sesion != null) {
            usuarioRepository.cerrarSesionBD(sesion);
            SesionManager.limpiar();
        }
    }
}