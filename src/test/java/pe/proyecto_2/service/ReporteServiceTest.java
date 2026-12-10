package pe.proyecto_2.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.proyecto_2.config.Metricas;
import pe.proyecto_2.dao.ProductoDao;
import pe.proyecto_2.dao.VentaDao;
import pe.proyecto_2.model.Producto;

class ReporteServiceTest {

    private VentaDao ventaDao;
    private ProductoDao productoDao;
    private SimpleMeterRegistry registry;
    private ReporteService service;

    @BeforeEach
    void setUp() {
        ventaDao = mock(VentaDao.class);
        productoDao = mock(ProductoDao.class);
        registry = new SimpleMeterRegistry();
        service = new ReporteService(ventaDao, productoDao, mock(VentaService.class), new Metricas(registry));
    }

    @Test
    void resumenSemanalDevuelveSieteDiasConPorcentajesRelativos() {
        LocalDate hoy = LocalDate.now();
        when(ventaDao.ventasPorDia(any())).thenReturn(Map.of(
            hoy, new BigDecimal("200.00"),
            hoy.minusDays(2), new BigDecimal("100.00")));

        List<Map<String, Object>> semana = service.resumenSemanal();

        assertEquals(7, semana.size());
        assertEquals(100, semana.get(6).get("pct"));      // hoy: el máximo
        assertEquals(50, semana.get(4).get("pct"));       // hace 2 días: la mitad
        assertEquals(0, semana.get(0).get("pct"));        // sin ventas
    }

    @Test
    void resumenSemanalSinVentasTieneTodoEnCero() {
        when(ventaDao.ventasPorDia(any())).thenReturn(Map.of());
        assertTrue(service.resumenSemanal().stream().allMatch(d -> (int) d.get("pct") == 0));
    }

    @Test
    void inventarioExcelGeneraXlsxValidoYCuentaLaExportacion() {
        Producto p = new Producto();
        p.setCodigo("SKU-1");
        p.setNombre("Balón");
        p.setCategoriaNombre("Equipamiento");
        p.setPrecio(new BigDecimal("59.90"));
        p.setStock(3);
        p.setStockMinimo(5);
        p.setEstado(true);
        when(productoDao.listar(null)).thenReturn(List.of(p));

        byte[] datos = service.inventarioExcel();

        assertTrue(datos.length > 100);
        assertEquals('P', datos[0]);   // un .xlsx es un ZIP: empieza con "PK"
        assertEquals('K', datos[1]);
        assertEquals(1.0, registry.get("proyecto2.reportes.excel").tag("tipo", "inventario").counter().count());
    }
}
