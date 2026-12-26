package com.example.farmatec.controlador;

import com.example.farmatec.modelo.Lote;
import com.example.farmatec.modelo.Medicamento;
import com.example.farmatec.modelo.Sesion;
import com.example.farmatec.servicio.ServicioAutenticacion;
import com.example.farmatec.servicio.ServicioInventario;

import com.example.farmatec.modelo.Descuento;
import com.example.farmatec.servicio.ServicioVentas;

import java.time.LocalDateTime;
import java.util.List;

public class ControladorInventario {
    private final ServicioInventario servicioInventario = new ServicioInventario();
    private final ServicioAutenticacion servicioAutenticacion = new ServicioAutenticacion();
    private final ServicioVentas servicioVentas = new ServicioVentas();

    // Consulta y edición de productos
    public List<Medicamento> consultarProductos(String criterio) {
        return servicioInventario.consultarProductos(criterio);
    } 

    public boolean actualizarProducto(Medicamento med) {
        return servicioInventario.actualizarProducto(med);
    }

    // Recepción de compras
    public Medicamento buscarMedicamentoPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return null;
        }
        return servicioInventario.obtenerMedicamentoPorCodigo(codigo.trim());
    }

    public boolean registrarIngresoCompra(Medicamento med, Lote lote) {
        if (med == null || lote == null || lote.getNumeroLote() == null
                || lote.getNumeroLote().isBlank() || lote.getCantidad() <= 0) {
            return false;
        }
        return servicioInventario.registrarIngresoCompra(med, lote, obtenerIdSesionActual());
    }

    public String verificarDemandaCompra(int idMedicamento) {
        return servicioInventario.evaluarNecesidadCompra(idMedicamento);
    }
    public double obtenerPrecioCompra(int idMedicamento) {
        return servicioInventario.obtenerPrecioCompra(idMedicamento);
    }




    // Alertas y promociones
    public List<Lote> obtenerLotesSemaforizados() {
        return servicioInventario.evaluarCaducidadesDiarias();
    }

    public double sugerirPorcentajeDescuento(Lote lote) {
        return servicioInventario.calcularDescuentoSemaforo(lote);
    }

    public boolean aplicarPromocion(int idLote, double porcentaje, LocalDateTime inicio, LocalDateTime fin) {
        return servicioInventario.aplicarPromocion(idLote, porcentaje, inicio, fin, obtenerIdSesionActual());
    }

    public boolean registrarBajaMerma(int idLote, int cantidad) {
        return servicioInventario.darDeBajaMerma(idLote, cantidad, obtenerIdSesionActual());
    }

    public List<Descuento> obtenerPromocionesActivas() {
        return servicioVentas.obtenerPromocionesActivas();
    }

    // Sesión
    public String obtenerNombreUsuarioActual() {
        Sesion sesion = servicioAutenticacion.getSesionActual();
        if (sesion != null && sesion.getUsuario() != null) {
            return sesion.getUsuario().getNombre();
        }
        return null;
    }

    private int obtenerIdSesionActual() {
        Sesion sesion = servicioAutenticacion.getSesionActual();
        return sesion != null ? sesion.getIdSesion() : 1;
    }

    public void cerrarSesion() {
        servicioAutenticacion.cerrarSesion();
    }
}