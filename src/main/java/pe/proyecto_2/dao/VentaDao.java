package pe.proyecto_2.dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import pe.proyecto_2.model.DetalleVenta;
import pe.proyecto_2.model.Venta;

public interface VentaDao {
    Long insertar(Venta venta, Long usuarioId, Long clienteId);
    void insertarDetalle(Long ventaId, DetalleVenta detalle);
    List<Venta> listar(LocalDate desde, LocalDate hasta);
    Optional<Venta> buscarPorId(Long id);
    List<DetalleVenta> detalles(Long ventaId);
    BigDecimal totalDesde(LocalDateTime desde);
    Map<LocalDate, BigDecimal> ventasPorDia(LocalDate desde);
}
