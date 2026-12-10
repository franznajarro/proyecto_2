package pe.proyecto_2.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import pe.proyecto_2.dao.ProductoDao;

class MetricasTest {

    @Test
    void registraVentasYMontos() {
        SimpleMeterRegistry reg = new SimpleMeterRegistry();
        Metricas m = new Metricas(reg);
        m.ventaRegistrada(new BigDecimal("236.00"));
        m.ventaRegistrada(new BigDecimal("118.00"));
        assertEquals(2.0, reg.get("proyecto2.ventas.registradas").counter().count());
        assertEquals(354.0, reg.get("proyecto2.ventas.monto").summary().totalAmount(), 0.001);
    }

    @Test
    void cuentaLoginsYStockInsuficiente() {
        SimpleMeterRegistry reg = new SimpleMeterRegistry();
        Metricas m = new Metricas(reg);
        m.loginFallido();
        m.loginFallido();
        m.loginExitoso();
        m.stockInsuficiente();
        assertEquals(2.0, reg.get("proyecto2.login.fallidos").counter().count());
        assertEquals(1.0, reg.get("proyecto2.login.exitosos").counter().count());
        assertEquals(1.0, reg.get("proyecto2.ventas.stock_insuficiente").counter().count());
    }

    @Test
    void midePorTiempoElRegistroDeVentas() {
        SimpleMeterRegistry reg = new SimpleMeterRegistry();
        Metricas m = new Metricas(reg);
        m.finalizarVenta(m.iniciarVenta());
        assertEquals(1, reg.get("proyecto2.ventas.duracion").timer().count());
    }

    @Test
    void elMedidorDeInventarioLeeLosDatosActuales() {
        ProductoDao dao = mock(ProductoDao.class);
        when(dao.contarBajoStock()).thenReturn(4);
        when(dao.stockTotal()).thenReturn(1420);
        when(dao.contarActivos()).thenReturn(184);
        SimpleMeterRegistry reg = new SimpleMeterRegistry();
        new InventarioMeterBinder(dao).bindTo(reg);
        assertEquals(4.0, reg.get("proyecto2.inventario.bajo_stock").gauge().value());
        assertEquals(1420.0, reg.get("proyecto2.inventario.unidades").gauge().value());
        assertEquals(184.0, reg.get("proyecto2.inventario.productos_activos").gauge().value());
    }
}
