package pe.proyecto_2.service;

import com.google.common.collect.ImmutableList;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.proyecto_2.config.Metricas;
import pe.proyecto_2.dao.ProductoDao;
import pe.proyecto_2.dao.VentaDao;
import pe.proyecto_2.model.Producto;
import pe.proyecto_2.model.Venta;
import pe.proyecto_2.util.ExcelUtil;

/** RF-10 y RF-11: indicadores del dashboard, reportes y exportación a Excel. */
@Service
public class ReporteService {

    private static final Logger log = LoggerFactory.getLogger(ReporteService.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final VentaDao ventaDao;
    private final ProductoDao productoDao;
    private final VentaService ventaService;
    private final Metricas metricas;

    public ReporteService(VentaDao ventaDao, ProductoDao productoDao, VentaService ventaService,
                          Metricas metricas) {
        this.ventaDao = ventaDao;
        this.productoDao = productoDao;
        this.ventaService = ventaService;
        this.metricas = metricas;
    }

    public BigDecimal ventasDelMes() {
        return ventaDao.totalDesde(LocalDate.now().withDayOfMonth(1).atStartOfDay());
    }

    public int stockTotal() { return productoDao.stockTotal(); }
    public int productosActivos() { return productoDao.contarActivos(); }
    public List<Producto> bajoStock() { return productoDao.listarBajoStock(); }

    /** Últimos 7 días con porcentaje relativo para dibujar las barras del dashboard. */
    public List<Map<String, Object>> resumenSemanal() {
        LocalDate hoy = LocalDate.now();
        LocalDate inicio = hoy.minusDays(6);
        Map<LocalDate, BigDecimal> datos = ventaDao.ventasPorDia(inicio);
        BigDecimal max = datos.values().stream().max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        List<Map<String, Object>> filas = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate dia = inicio.plusDays(i);
            BigDecimal monto = datos.getOrDefault(dia, BigDecimal.ZERO);
            int pct = max.signum() == 0 ? 0
                : monto.multiply(BigDecimal.valueOf(100)).divide(max, 0, RoundingMode.HALF_UP).intValue();
            Map<String, Object> f = new HashMap<>();
            f.put("dia", dia.getDayOfWeek().getDisplayName(TextStyle.SHORT, new Locale("es", "PE")));
            f.put("monto", monto);
            f.put("pct", monto.signum() > 0 ? Math.max(pct, 4) : 0);
            filas.add(f);
        }
        return filas;
    }

    public byte[] ventasExcel(LocalDate desde, LocalDate hasta) {
        List<List<Object>> filas = new ArrayList<>();
        for (Venta v : ventaService.listar(desde, hasta)) {
            filas.add(Arrays.<Object>asList(v.getId(), v.getFecha().format(FMT), v.getClienteNombres(),
                    v.getUsuarioNombre(), v.getSubtotal(), v.getIgv(), v.getTotal(), v.getEstado()));
        }
        metricas.excelExportado("ventas");
        log.info("Exportando reporte de ventas {} a {} ({} filas)", desde, hasta, filas.size());
        return generar("Ventas", ImmutableList.of("N° venta", "Fecha", "Cliente", "Vendedor",
                "Subtotal", "IGV", "Total", "Estado"), filas);
    }

    public byte[] inventarioExcel() {
        List<List<Object>> filas = new ArrayList<>();
        for (Producto p : productoDao.listar(null)) {
            filas.add(Arrays.<Object>asList(p.getCodigo(), p.getNombre(), p.getCategoriaNombre(), p.getPrecio(),
                    p.getStock(), p.getStockMinimo(), p.getEstadoStock(),
                    Boolean.TRUE.equals(p.getEstado()) ? "Activo" : "Inactivo"));
        }
        metricas.excelExportado("inventario");
        log.info("Exportando inventario ({} productos)", filas.size());
        return generar("Inventario", ImmutableList.of("Código", "Producto", "Categoría", "Precio",
                "Stock", "Stock mínimo", "Estado stock", "Estado"), filas);
    }

    private byte[] generar(String hoja, List<String> cabeceras, List<List<Object>> filas) {
        try {
            return ExcelUtil.exportar(hoja, cabeceras, filas);
        } catch (IOException e) {
            log.error("Error generando Excel", e);
            throw new IllegalStateException("No se pudo generar el archivo Excel");
        }
    }
}
