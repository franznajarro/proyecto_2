package pe.proyecto_2.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import pe.proyecto_2.service.ReporteService;

@Controller
public class DashboardController {

    private final ReporteService reporteService;

    public DashboardController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("ventasMes", reporteService.ventasDelMes());
        model.addAttribute("stockTotal", reporteService.stockTotal());
        model.addAttribute("productosActivos", reporteService.productosActivos());
        model.addAttribute("bajoStock", reporteService.bajoStock());
        List<Map<String, Object>> semana = reporteService.resumenSemanal();
        model.addAttribute("semana", semana);
        model.addAttribute("haySemana", semana.stream()
            .anyMatch(d -> ((BigDecimal) d.get("monto")).signum() > 0));
        return "dashboard";
    }
}
