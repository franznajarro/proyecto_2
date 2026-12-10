package pe.proyecto_2.config;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.stereotype.Component;
import pe.proyecto_2.dao.ProductoDao;

/** Indicadores del inventario que Prometheus consulta en cada lectura. */
@Component
public class InventarioMeterBinder implements MeterBinder {

    private final ProductoDao productoDao;

    public InventarioMeterBinder(ProductoDao productoDao) {
        this.productoDao = productoDao;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("proyecto2.inventario.bajo_stock", productoDao, ProductoDao::contarBajoStock)
            .description("Productos activos con stock menor o igual al mínimo").register(registry);
        Gauge.builder("proyecto2.inventario.unidades", productoDao, ProductoDao::stockTotal)
            .description("Unidades totales en stock de productos activos").register(registry);
        Gauge.builder("proyecto2.inventario.productos_activos", productoDao, ProductoDao::contarActivos)
            .description("Productos activos del catálogo").register(registry);
    }
}
