package pe.proyecto_2.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.proyecto_2.model.Producto;
import pe.proyecto_2.service.CategoriaService;
import pe.proyecto_2.service.ProductoService;

@Controller
@RequestMapping("/productos")
public class ProductoController {

    private final ProductoService service;
    private final CategoriaService categoriaService;

    public ProductoController(ProductoService service, CategoriaService categoriaService) {
        this.service = service;
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("productos", service.listar(q));
        model.addAttribute("q", q);
        return "productos";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        Producto p = new Producto();
        p.setStock(0);
        p.setStockMinimo(5);
        return formulario(p, model);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return service.buscar(id)
            .map(p -> formulario(p, model))
            .orElseGet(() -> {
                ra.addFlashAttribute("error", "El producto no existe");
                return "redirect:/productos";
            });
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Producto producto, Model model, RedirectAttributes ra) {
        try {
            service.guardar(producto);
            ra.addFlashAttribute("ok", "Producto guardado correctamente");
            return "redirect:/productos";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return formulario(producto, model);   // conserva lo digitado
        }
    }

    @PostMapping("/{id}/estado")
    public String estado(@PathVariable Long id, @RequestParam boolean activo, RedirectAttributes ra) {
        try {
            service.cambiarEstado(id, activo);
            ra.addFlashAttribute("ok", activo ? "Producto activado" : "Producto desactivado");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/productos";
    }

    private String formulario(Producto p, Model model) {
        model.addAttribute("producto", p);
        model.addAttribute("categorias", categoriaService.listarActivas());
        return "producto-form";
    }
}
