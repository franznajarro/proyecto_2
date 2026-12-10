package pe.proyecto_2.service;

import com.google.common.base.Preconditions;
import io.micrometer.core.instrument.Timer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.proyecto_2.config.Metricas;
import pe.proyecto_2.dao.ClienteDao;
import pe.proyecto_2.dao.ProductoDao;
import pe.proyecto_2.dao.UsuarioDao;
import pe.proyecto_2.dao.VentaDao;
import pe.proyecto_2.model.Cliente;
import pe.proyecto_2.model.DetalleVenta;
import pe.proyecto_2.model.ItemVenta;
import pe.proyecto_2.model.Producto;
import pe.proyecto_2.model.Usuario;
import pe.proyecto_2.model.Venta;

/**
 * RF-08 y RF-09: registra la venta con su detalle y descuenta el stock en UNA sola transacción.
 * Si cualquier paso falla (stock insuficiente, error de BD) se revierte todo.
 * El precio y los totales los calcula el servidor, nunca el navegador.
 */
@Service
public class VentaService {

    private static final Logger log = LoggerFactory.getLogger(VentaService.class);
    private static final Logger audit = LoggerFactory.getLogger("auditoria");

    private final VentaDao ventaDao;
    private final ProductoDao productoDao;
    private final ClienteDao clienteDao;
    private final UsuarioDao usuarioDao;
    private final BigDecimal igvTasa;
    private final Metricas metricas;

    public VentaService(VentaDao ventaDao, ProductoDao productoDao, ClienteDao clienteDao,
                        UsuarioDao usuarioDao, @Value("${sportzone.igv}") BigDecimal igvTasa,
                        Metricas metricas) {
        this.ventaDao = ventaDao;
        this.productoDao = productoDao;
        this.clienteDao = clienteDao;
        this.usuarioDao = usuarioDao;
        this.igvTasa = igvTasa;
        this.metricas = metricas;
    }

    @Transactional
    public Long registrar(String correoUsuario, Long clienteId, List<ItemVenta> items) {
        Timer.Sample medicion = metricas.iniciarVenta();
        try {
            return registrarInterno(correoUsuario, clienteId, items);
        } finally {
            metricas.finalizarVenta(medicion);
        }
    }

    private Long registrarInterno(String correoUsuario, Long clienteId, List<ItemVenta> items) {
        Preconditions.checkArgument(items != null && !items.isEmpty(), "Agregue al menos un producto");
        Usuario usuario = usuarioDao.buscarPorCorreo(correoUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no válido"));
        Cliente cliente = clienteDao.buscarPorId(clienteId)
                .orElseThrow(() -> new IllegalArgumentException("Seleccione un cliente válido"));

        // Consolida líneas repetidas del mismo producto
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        for (ItemVenta it : items) {
            Preconditions.checkArgument(it.getProductoId() != null, "Seleccione un producto en cada línea");
            Preconditions.checkArgument(it.getCantidad() != null && it.getCantidad() > 0,
                    "La cantidad debe ser mayor a 0");
            cantidades.merge(it.getProductoId(), it.getCantidad(), Integer::sum);
        }

        List<DetalleVenta> detalles = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> e : cantidades.entrySet()) {
            Producto p = productoDao.buscarPorIdBloqueando(e.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("El producto no existe"));
            Preconditions.checkArgument(Boolean.TRUE.equals(p.getEstado()),
                    "El producto %s está inactivo", p.getNombre());
            if (p.getStock() < e.getValue()) {
                log.warn("Stock insuficiente para {}: solicitado {}, disponible {}",
                         p.getCodigo(), e.getValue(), p.getStock());
                metricas.stockInsuficiente();
                throw new IllegalArgumentException("Stock insuficiente para " + p.getNombre()
                        + " (disponible: " + p.getStock() + ")");
            }
            DetalleVenta d = new DetalleVenta();
            d.setProductoId(p.getId());
            d.setCantidad(e.getValue());
            d.setPrecioUnitario(p.getPrecio());
            d.setSubtotal(p.getPrecio().multiply(BigDecimal.valueOf(e.getValue())).setScale(2, RoundingMode.HALF_UP));
            detalles.add(d);
            subtotal = subtotal.add(d.getSubtotal());
        }

        BigDecimal igv = subtotal.multiply(igvTasa).setScale(2, RoundingMode.HALF_UP);
        Venta venta = new Venta();
        venta.setFecha(LocalDateTime.now());
        venta.setSubtotal(subtotal);
        venta.setIgv(igv);
        venta.setTotal(subtotal.add(igv));
        venta.setEstado("COMPLETADA");

        Long ventaId = ventaDao.insertar(venta, usuario.getId(), cliente.getId());
        for (DetalleVenta d : detalles) {
            ventaDao.insertarDetalle(ventaId, d);
            int filas = productoDao.descontarStock(d.getProductoId(), d.getCantidad());
            if (filas != 1) {
                // fuerza rollback de toda la transacción
                throw new IllegalStateException("No se pudo descontar el stock del producto " + d.getProductoId());
            }
        }
        metricas.ventaRegistrada(venta.getTotal());
        audit.info("Venta registrada: id={} usuario={} cliente={} items={} total={}",
                   ventaId, correoUsuario, cliente.getId(), detalles.size(), venta.getTotal());
        return ventaId;
    }

    public List<Venta> listar(LocalDate desde, LocalDate hasta) {
        Preconditions.checkArgument(!hasta.isBefore(desde), "La fecha final no puede ser anterior a la inicial");
        return ventaDao.listar(desde, hasta);
    }

    public Optional<Venta> detalle(Long id) {
        Optional<Venta> v = ventaDao.buscarPorId(id);
        v.ifPresent(x -> x.setDetalles(ventaDao.detalles(id)));
        return v;
    }
}
