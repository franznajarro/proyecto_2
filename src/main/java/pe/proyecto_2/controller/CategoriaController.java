package pe.proyecto_2.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.proyecto_2.model.Categoria;
import pe.proyecto_2.service.CategoriaService;

@Controller
@RequestMapping("/categorias")
public class CategoriaController {

    private final CategoriaService service;

    public CategoriaController(CategoriaService service) { this.service = service; }

    @GetMapping
    public String listar(@RequestParam(required = false) Long editar, Model model) {
        model.addAttribute("categorias", service.listar());
        Categoria c = editar == null ? new Categoria() : service.buscar(editar).orElse(new Categoria());
        model.addAttribute("categoria", c);
        return "categorias";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Categoria categoria, RedirectAttributes ra) {
        try {
            service.guardar(categoria);
            ra.addFlashAttribute("ok", "Categoría guardada correctamente");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/categorias";
    }

    @PostMapping("/{id}/estado")
    public String estado(@PathVariable Long id, @RequestParam boolean activo, RedirectAttributes ra) {
        try {
            service.cambiarEstado(id, activo);
            ra.addFlashAttribute("ok", activo ? "Categoría activada" : "Categoría desactivada");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/categorias";
    }
}
