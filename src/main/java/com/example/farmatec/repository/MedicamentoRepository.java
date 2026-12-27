package com.example.farmatec.repository;

import com.example.farmatec.configuracion.ConexionBD;
import com.example.farmatec.modelo.Medicamento;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MedicamentoRepository {

    public boolean guardar(Medicamento med) {
        String sql = "INSERT INTO MEDICAMENTO (codigo_barras, marca, nombre, concentracion, presentacion, precio_compra, precio_venta, ubicacion) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, med.getCodigoBarras());
            ps.setString(2, med.getMarca());
            ps.setString(3, med.getNombre());
            ps.setString(4, med.getConcentracion());
            ps.setString(5, med.getPresentacion());
            ps.setDouble(6, med.getPrecioCompra());
            ps.setDouble(7, med.getPrecioVenta());
            ps.setString(8, med.getUbicacion());

            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        med.setIdMedicamento(rs.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean actualizar(Medicamento med) {
        String sql = "UPDATE MEDICAMENTO SET marca = ?, nombre = ?, concentracion = ?, presentacion = ?, precio_compra = ?, precio_venta = ?, ubicacion = ? WHERE id_medicamento = ?";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, med.getMarca());
            ps.setString(2, med.getNombre());
            ps.setString(3, med.getConcentracion());
            ps.setString(4, med.getPresentacion());
            ps.setDouble(5, med.getPrecioCompra());
            ps.setDouble(6, med.getPrecioVenta());
            ps.setString(7, med.getUbicacion());
            ps.setInt(8, med.getIdMedicamento());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Medicamento> buscarPorNombreOMarca(String criterio) {
        List<Medicamento> lista = new ArrayList<>();
        String sql = """
                SELECT m.*,
                       COALESCE((
                           SELECT SUM(l.cantidad)
                           FROM LOTE l
                           WHERE l.id_medicamento = m.id_medicamento
                             AND l.cantidad > 0
                             AND l.fecha_caducidad > CURDATE()
                       ), 0) AS stock_vigente
                FROM MEDICAMENTO m
                WHERE m.nombre LIKE ? OR m.marca LIKE ? OR m.codigo_barras LIKE ?
                ORDER BY m.nombre ASC
                """;
        String filtro = "%" + (criterio == null ? "" : criterio.trim()) + "%";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, filtro);
            ps.setString(2, filtro);
            ps.setString(3, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Medicamento med = mapearMedicamento(rs);
                    med.setStockVigente(rs.getInt("stock_vigente"));
                    lista.add(med);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public Medicamento obtenerPorCodigo(String codigo) {
        String sql = "SELECT * FROM MEDICAMENTO WHERE codigo_barras = ?";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearMedicamento(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Medicamento> buscarPorNombreOMarca(String criterio, int limite) {
        String sql = """
                SELECT m.*,
                       COALESCE((
                           SELECT SUM(l.cantidad)
                           FROM LOTE l
                           WHERE l.id_medicamento = m.id_medicamento
                             AND l.cantidad > 0
                             AND l.fecha_caducidad > CURDATE()
                       ), 0) AS stock_vigente
                FROM MEDICAMENTO m
                WHERE LOWER(m.nombre) LIKE ? OR LOWER(m.marca) LIKE ?
                ORDER BY m.nombre
                LIMIT ?
                """;
        String patron = "%" + criterio.toLowerCase() + "%";
        List<Medicamento> resultados = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, patron);
            ps.setString(2, patron);
            ps.setInt(3, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Medicamento med = mapearMedicamento(rs);
                    med.setStockVigente(rs.getInt("stock_vigente"));
                    resultados.add(med);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return resultados;
    }

    private Medicamento mapearMedicamento(ResultSet rs) throws SQLException {
        return new Medicamento(
                rs.getInt("id_medicamento"),
                rs.getString("codigo_barras"),
                rs.getString("marca"),
                rs.getString("nombre"),
                rs.getString("concentracion"),
                rs.getString("presentacion"),
                rs.getDouble("precio_compra"),
                rs.getDouble("precio_venta"),
                rs.getString("ubicacion")
        );
    }

    public double obtenerPrecioCompraPorId(int idMedicamento) {
        String sql = "SELECT precio_compra FROM MEDICAMENTO WHERE id_medicamento = ?";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMedicamento);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("precio_compra");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

}