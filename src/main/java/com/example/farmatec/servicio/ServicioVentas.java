package com.example.farmatec.servicio;

import com.example.farmatec.modelo.*;
import com.example.farmatec.repository.LoteRepository;
import com.example.farmatec.repository.MedicamentoRepository;
import com.example.farmatec.repository.VentaRepository;
import java.util.List;

public class ServicioVentas {
    private static final int MAX_SUGERENCIAS = 10;
    private static final int MAX_CANDIDATOS = 30;

    private final LoteRepository loteRepo = new LoteRepository();
    private final MedicamentoRepository medRepo = new MedicamentoRepository();
    private final VentaRepository ventaRepo = new VentaRepository();
    private final AlgoritmoFEFO algoritmoFEFO = new AlgoritmoFEFO();

    public Lote consultarUbicacionYSugerirFEFO(String nombre) {
        List<Medicamento> encontrados = medRepo.buscarPorNombreOMarca(nombre);

        if (encontrados.isEmpty()) {
            return null;
        }

        Medicamento medicamento = encontrados.get(0);
        return obtenerLoteMasProximo(medicamento.getIdMedicamento());
    }

    public Lote obtenerLoteMasProximo(int idMedicamento) {
        List<Lote> disponibles = loteRepo.obtenerDisponiblesPorMedicamento(idMedicamento);
        return algoritmoFEFO.ordenarPorCaducidad(disponibles);
    }

    public Lote procesarLecturaPorCodigo(String codigoBarras) {
        Medicamento med = medRepo.obtenerPorCodigo(codigoBarras);
        if (med == null) return null;
        return resolverLoteParaVenta(med.getIdMedicamento());
    }

    public Lote procesarSeleccionMedicamento(int idMedicamento) {
        return resolverLoteParaVenta(idMedicamento);
    }

    private Lote resolverLoteParaVenta(int idMedicamento) {
        List<Lote> lotes = loteRepo.obtenerDisponiblesPorMedicamento(idMedicamento);
        Lote loteFEFO = algoritmoFEFO.ordenarPorCaducidad(lotes);

        if (loteFEFO == null && !lotes.isEmpty()) {
            Lote primerLote = lotes.get(0);
            primerLote.setEstado("Caducado");
            return primerLote;
        }
        return loteFEFO;
    }

    public boolean registrarSalidaInventario(Venta venta, List<DetalleVenta> detalles) {
        if (venta == null || detalles == null || detalles.isEmpty()) {
            return false;
        }
        venta.setDetalles(detalles);
        venta.calcularTotal();
        return ventaRepo.guardar(venta, detalles);
    }

    public List<Medicamento> buscarSugerencias(String texto) {
        if (texto == null || texto.isBlank()) return List.of();
        return medRepo.buscarPorNombreOMarca(texto.trim(), MAX_CANDIDATOS).stream()
                .filter(m -> !loteRepo.obtenerDisponiblesPorMedicamento(m.getIdMedicamento()).isEmpty())
                .limit(MAX_SUGERENCIAS)
                .toList();
    }
    public Lote obtenerLotePorId(int idLote) {
        return loteRepo.obtenerPorId(idLote);
    }


    public List<Descuento> obtenerPromocionesActivas() {
        return loteRepo.obtenerDescuentosActivos();
    }
}