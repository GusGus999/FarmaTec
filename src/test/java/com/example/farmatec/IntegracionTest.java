package com.example.farmatec;

import com.example.farmatec.configuracion.ConexionBD;
import com.example.farmatec.modelo.DetalleVenta;
import com.example.farmatec.modelo.Lote;
import com.example.farmatec.modelo.Medicamento;
import com.example.farmatec.modelo.Venta;
import com.example.farmatec.servicio.ServicioAutenticacion;
import com.example.farmatec.servicio.ServicioInventario;
import com.example.farmatec.servicio.ServicioVentas;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IntegracionTest {
    final ServicioInventario inventario = new ServicioInventario();
    final ServicioVentas ventas = new ServicioVentas();

    static void sql(String s) throws SQLException {
        try (Connection c = ConexionBD.obtenerConexion(); Statement st = c.createStatement()) { st.execute(s); }
    }
    static int num(String s) throws SQLException {
        try (Connection c = ConexionBD.obtenerConexion(); Statement st = c.createStatement(); ResultSet r = st.executeQuery(s)) {
            r.next(); return r.getInt(1);
        }
    }
    static void lote(int id, int dias, int cant) throws SQLException {
        sql("INSERT INTO LOTE VALUES (" + id + ",1,'L" + id + "','" + LocalDate.now().plusDays(dias) + "'," + cant + ",NOW(),'Vigente')");
    }
    @BeforeAll
    static void soloBaseDePruebas() {
        Assumptions.assumeTrue(Boolean.getBoolean("farmatec.pruebas"), "Activar solo con una base de pruebas");
    }
    @BeforeEach
    void datos() throws SQLException {
        for (String t : new String[]{"REGISTRO_TRANSACCION","DESCUENTO","DETALLE_VENTA","VENTA","SESION","USUARIO","LOTE","MEDICAMENTO"})
            sql("DELETE FROM " + t);
        sql("INSERT INTO USUARIO VALUES (1,'admin','Administrador','x')");
        sql("INSERT INTO SESION VALUES (1,1,NOW(),NULL)");
        sql("INSERT INTO MEDICAMENTO VALUES (1,'750100','Marca','Paracetamol','500 mg','Caja',10,20,'E1')");
    }
    static List<DetalleVenta> det(int idLote, int cant) { return List.of(new DetalleVenta(0, 0, idLote, cant, 20)); }
    static Venta venta() { Venta v = new Venta(); v.setIdSesion(1); return v; }

    @Test @DisplayName("PI-01 Venta descuenta stock y escribe en la bitácora")
    void ventaCorrecta() throws SQLException {
        lote(1, 100, 5);
        assertTrue(ventas.registrarSalidaInventario(venta(), det(1, 2)));
        assertEquals(3, num("SELECT cantidad FROM LOTE WHERE id_lote=1"));
        assertEquals(1, num("SELECT COUNT(*) FROM REGISTRO_TRANSACCION WHERE tipo='VENTA'"));
    }
    @Test @DisplayName("PI-02 Stock insuficiente: se revierte toda la venta")
    void rollback() throws SQLException {
        lote(1, 100, 1);
        assertFalse(ventas.registrarSalidaInventario(venta(), det(1, 2)));
        assertEquals(0, num("SELECT COUNT(*) FROM VENTA"));
        assertEquals(1, num("SELECT cantidad FROM LOTE WHERE id_lote=1"));
    }
    @Test @DisplayName("PI-03 RF-03: no se puede cobrar un lote caducado")
    void ventaCaducado() throws SQLException {
        lote(1, -1, 5);
        assertFalse(ventas.registrarSalidaInventario(venta(), det(1, 1)), "Se cobró un lote caducado");
    }
    @Test @DisplayName("PI-04 Lectura de código de barras sugiere el lote FEFO")
    void lectura() throws SQLException {
        lote(1, 200, 5); lote(2, 20, 5);
        assertEquals(2, ventas.procesarLecturaPorCodigo("750100").getIdLote());
    }
    @Test @DisplayName("PI-05 RNF-01: respuesta FEFO en 2 s o menos con 1000 lotes")
    void rendimiento() throws SQLException {
        for (int i = 1; i <= 1000; i++) lote(i, i, 5);
        assertTimeout(Duration.ofSeconds(2), () -> assertEquals(1, ventas.procesarLecturaPorCodigo("750100").getIdLote()));
    }
    @Test @DisplayName("PI-06 Ingreso de compra crea lote y bitácora")
    void ingreso() throws SQLException {
        Medicamento m = new Medicamento(0, "750100", "Marca", "Paracetamol", "500 mg", "Caja", 10, 20, "E1");
        Lote l = new Lote(0, 0, "N1", LocalDate.now().plusDays(200), 10, null, null);
        assertTrue(inventario.registrarIngresoCompra(m, l, 1));
        assertEquals(10, num("SELECT SUM(cantidad) FROM LOTE"));
        assertEquals(1, num("SELECT COUNT(*) FROM REGISTRO_TRANSACCION WHERE tipo='ENTRADA_COMPRA'"));
    }
    @Test @DisplayName("PI-07 Evaluación diaria marca caducados y próximos a vencer")
    void estados() throws SQLException {
        lote(1, -1, 5); lote(2, 45, 5);
        inventario.evaluarCaducidadesDiarias();
        assertEquals(1, num("SELECT COUNT(*) FROM LOTE WHERE id_lote=1 AND estado='Caducado'"));
        assertEquals(1, num("SELECT COUNT(*) FROM LOTE WHERE id_lote=2 AND estado='Proximo a vencer'"));
    }
    @Test @DisplayName("PI-08 CU04: se guarda una promoción en lote vigente")
    void promocion() throws SQLException {
        lote(1, 25, 5);
        assertTrue(inventario.aplicarPromocion(1, 30, LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(5), 1));
        assertEquals(1, ventas.obtenerPromocionesActivas().size());
    }
    @Test @DisplayName("PI-09 CU04: se rechaza promoción en lote caducado")
    void promocionCaducado() throws SQLException {
        lote(1, -1, 5);
        assertFalse(inventario.aplicarPromocion(1, 30, LocalDateTime.now(), LocalDateTime.now().plusDays(5), 1),
                "El servicio aceptó un descuento en un lote caducado");
    }
    @Test @DisplayName("PI-11 Registro e inicio de sesión")
    void sesion() throws SQLException {
        ServicioAutenticacion a = new ServicioAutenticacion();
        sql("ALTER TABLE USUARIO AUTO_INCREMENT=10");
        assertTrue(a.registrarUsuario("caja1", "Despachador", "clave123"));
        assertNull(a.iniciarSesion("caja1", "mala"));
        assertNotNull(a.iniciarSesion("caja1", "clave123"));
        a.cerrarSesion();
        assertFalse(a.haySesionActiva());
    }
}
