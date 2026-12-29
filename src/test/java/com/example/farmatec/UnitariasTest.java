package com.example.farmatec;

import com.example.farmatec.modelo.*;
import com.example.farmatec.servicio.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UnitariasTest {
    static Lote lote(String num, int dias, int cantidad) {
        return new Lote(1, 1, num, LocalDate.now().plusDays(dias), cantidad, LocalDateTime.now(), "Vigente");
    }
    final ValidadorCaducidad validador = new ValidadorCaducidad();
    final AlgoritmoFEFO fefo = new AlgoritmoFEFO();
    final ServicioInventario inventario = new ServicioInventario();
    final ServicioVentas ventas = new ServicioVentas();

    @Test @DisplayName("PU-01 Caduca hoy o ayer: caducado")
    void caducadoHoyOAyer() {
        assertTrue(validador.estaCaducado(LocalDate.now()));
        assertTrue(validador.estaCaducado(LocalDate.now().minusDays(1)));
    }
    @Test @DisplayName("PU-02 Caduca mañana: vigente")
    void vigenteManana() { assertTrue(validador.validarVigenciaLote(lote("A", 1, 1))); }

    @Test @DisplayName("PU-03 Lote sin stock no es vendible")
    void sinStock() { assertFalse(validador.validarVigenciaLote(lote("A", 30, 0))); }

    @Test @DisplayName("PU-04 FEFO elige la caducidad más próxima")
    void fefoMasProximo() {
        assertEquals("B", fefo.ordenarPorCaducidad(List.of(lote("A", 90, 5), lote("B", 10, 5))).getNumeroLote());
    }
    @Test @DisplayName("PU-05 FEFO ignora caducados y agotados")
    void fefoIgnora() {
        Lote r = fefo.ordenarPorCaducidad(List.of(lote("CAD", -1, 5), lote("CERO", 5, 0), lote("OK", 40, 5)));
        assertEquals("OK", r.getNumeroLote());
    }
    @Test @DisplayName("PU-06 FEFO con lista vacía o nula devuelve null")
    void fefoVacio() {
        assertNull(fefo.ordenarPorCaducidad(List.of()));
        assertNull(fefo.ordenarPorCaducidad(null));
    }
    @Test @DisplayName("PU-07 Descuento sugerido en límites 0, 30, 31, 60, 61, 90, 91 días")
    void descuentoSemaforo() {
        int[] dias = {0, 30, 31, 60, 61, 90, 91};
        double[] esperado = {100, 40, 20, 20, 10, 10, 0};
        for (int i = 0; i < dias.length; i++)
            assertEquals(esperado[i], inventario.calcularDescuentoSemaforo(lote("A", dias[i], 1)), "días=" + dias[i]);
    }
    @Test @DisplayName("PU-08 Total de venta y precio con descuento")
    void totales() {
        Venta v = new Venta();
        v.setDetalles(List.of(new DetalleVenta(0, 0, 1, 2, 25.50), new DetalleVenta(0, 0, 2, 1, 10)));
        assertEquals(61.0, v.calcularTotal(), 0.001);
        Descuento d = new Descuento(0, 1, 20, LocalDateTime.now(), LocalDateTime.now(), "x", 1);
        assertEquals(80.0, d.aplicarDescuento(100), 0.001);
    }
    @Test @DisplayName("PU-09 Ingreso rechazado: lote vacío, cantidad 0 o caducado")
    void ingresoInvalido() {
        Medicamento m = new Medicamento();
        assertFalse(inventario.registrarIngresoCompra(m, lote(" ", 30, 1), 1));
        assertFalse(inventario.registrarIngresoCompra(m, lote("A", 30, 0), 1));
        assertFalse(inventario.registrarIngresoCompra(m, lote("A", 0, 1), 1));
    }
    @Test @DisplayName("PU-10 Edición rechazada con precio negativo")
    void precioNegativo() {
        assertFalse(inventario.actualizarProducto(new Medicamento(1, "1", "M", "N", "c", "p", 5, -1, "E1")));
    }
    @Test @DisplayName("PU-11 Venta sin detalles rechazada")
    void ventaVacia() { assertFalse(ventas.registrarSalidaInventario(new Venta(), List.of())); }

    @Test @DisplayName("PU-12 Contraseña: hash BCrypt y verificación")
    void password() {
        String h = ServicioAutenticacion.encriptarPassword("Secreta123");
        ServicioAutenticacion s = new ServicioAutenticacion();
        assertNotEquals("Secreta123", h);
        assertTrue(s.verificarPassword("Secreta123", h));
        assertFalse(s.verificarPassword("otra", h));
        assertFalse(s.verificarPassword("Secreta123", "texto-plano"));
    }
    @Test @DisplayName("PU-13 Permisos por rol")
    void permisos() {
        assertTrue(new Usuario(1, "a", "Administrador", "x").puedeGestionarUsuarios());
        assertFalse(new Usuario(2, "d", "Despachador", "x").puedeGestionarUsuarios());
        assertFalse(new Usuario(2, "d", "Despachador", "x").puedeEditarInventario());
    }
}
