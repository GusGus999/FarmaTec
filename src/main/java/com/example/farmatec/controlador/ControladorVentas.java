package com.example.farmatec.controlador;

import com.example.farmatec.modelo.Descuento;
import com.example.farmatec.modelo.DetalleVenta;
import com.example.farmatec.modelo.Lote;
import com.example.farmatec.modelo.Medicamento;
import com.example.farmatec.modelo.Sesion;
import com.example.farmatec.modelo.Venta;
import com.example.farmatec.servicio.ServicioAutenticacion;
import com.example.farmatec.servicio.ServicioVentas;
import com.example.farmatec.servicio.ValidadorCaducidad;

import java.util.List;
import java.util.Optional;

public class ControladorVentas {
    private final ValidadorCaducidad validador = new ValidadorCaducidad();
    private final ServicioVentas servicioVentas = new ServicioVentas();
    private final ServicioAutenticacion servicioAutenticacion = new ServicioAutenticacion();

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

    public List<Medicamento> buscarSugerencias(String texto) {
        if (texto == null || texto.isBlank()) {
            return List.of();
        }
        return servicioVentas.buscarSugerencias(texto.trim());
    }

    public Lote procesarSeleccionMedicamento(Medicamento med) {
        if (med == null) {
            return null;
        }
        return servicioVentas.procesarSeleccionMedicamento(med.getIdMedicamento());
    }

    public boolean confirmarCobro(Venta venta, List<DetalleVenta> detalles) {
        if (venta == null || detalles == null || detalles.isEmpty()) {
            return false;
        }
        return servicioVentas.registrarSalidaInventario(venta, detalles);
    }
    public Lote obtenerLotePorId(int idLote) {
        return servicioVentas.obtenerLotePorId(idLote);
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
        return promocionesActivas.stream().filter(d -> d.getIdLote() == idLote).findFirst();
    }

    public String obtenerNombreCajeroActual() {
        Sesion sesion = servicioAutenticacion.getSesionActual();
        if (sesion != null && sesion.getUsuario() != null) {
            return sesion.getUsuario().getNombre();
        }
        return null;
    }

    public int obtenerIdSesionActual() {
        Sesion sesion = servicioAutenticacion.getSesionActual();
        return sesion != null ? sesion.getIdSesion() : 1;
    }

    public void cerrarSesion() {
        servicioAutenticacion.cerrarSesion();
    }
}