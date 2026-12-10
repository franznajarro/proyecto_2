package pe.proyecto_2.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import pe.proyecto_2.service.ProductoService;

@Controller
public class InventarioController {

    private final ProductoService productoService;

    public InventarioController(ProductoService productoService) { this.productoService = productoService; }

    @GetMapping("/inventario")
    public String inventario(@RequestParam(defaultValue = "false") boolean alertas, Model model) {
        model.addAttribute("productos", productoService.inventario(alertas));
        model.addAttribute("alertas", alertas);
        return "inventario";
    }
}
