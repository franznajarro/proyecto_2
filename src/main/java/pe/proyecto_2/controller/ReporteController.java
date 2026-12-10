package pe.proyecto_2.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import pe.proyecto_2.model.Venta;
import pe.proyecto_2.service.ProductoService;
import pe.proyecto_2.service.ReporteService;
import pe.proyecto_2.service.VentaService;

@Controller
public class ReporteController {

    private static final MediaType XLSX =
        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final VentaService ventaService;
    private final ReporteService reporteService;
    private final ProductoService productoService;

    public ReporteController(VentaService ventaService, ReporteService reporteService,
                             ProductoService productoService) {
        this.ventaService = ventaService;
        this.reporteService = reporteService;
        this.productoService = productoService;
    }

    @GetMapping("/reportes")
    public String reportes(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                           Model model) {
        LocalDate d = desde != null ? desde : LocalDate.now().withDayOfMonth(1);
        LocalDate h = hasta != null ? hasta : LocalDate.now();
        List<Venta> ventas = List.of();
        try {
            ventas = ventaService.listar(d, h);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }
        BigDecimal total = ventas.stream().map(Venta::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("ventas", ventas);
        model.addAttribute("totalVentas", total);
        model.addAttribute("desde", d);
        model.addAttribute("hasta", h);
        model.addAttribute("alertas", productoService.inventario(true));
        return "reportes";
    }

    @GetMapping("/reportes/ventas.xlsx")
    public ResponseEntity<byte[]> ventasExcel(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return descarga(reporteService.ventasExcel(desde, hasta), "reporte-ventas.xlsx");
    }

    @GetMapping("/reportes/inventario.xlsx")
    public ResponseEntity<byte[]> inventarioExcel() {
        return descarga(reporteService.inventarioExcel(), "reporte-inventario.xlsx");
    }

    private ResponseEntity<byte[]> descarga(byte[] datos, String nombre) {
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
            .contentType(XLSX)
            .body(datos);
    }
}
