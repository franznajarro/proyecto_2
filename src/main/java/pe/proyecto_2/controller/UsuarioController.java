package pe.proyecto_2.controller;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.proyecto_2.model.Usuario;
import pe.proyecto_2.service.UsuarioService;

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) { this.service = service; }

    @GetMapping
    public String listar(@RequestParam(required = false) Long editar, Model model) {
        model.addAttribute("usuarios", service.listar());
        Usuario u = editar == null ? new Usuario() : service.buscar(editar).orElse(new Usuario());
        model.addAttribute("usuario", u);
        return "usuarios";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) Long id, @RequestParam String nombre,
                          @RequestParam(required = false) String correo,
                          @RequestParam(required = false) String password,
                          @RequestParam String rol, RedirectAttributes ra) {
        try {
            if (id == null) {
                service.crear(nombre, correo, password, rol);
                ra.addFlashAttribute("ok", "Usuario creado correctamente");
            } else {
                service.actualizar(id, nombre, rol);
                ra.addFlashAttribute("ok", "Usuario actualizado correctamente");
            }
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/{id}/estado")
    public String estado(@PathVariable Long id, @RequestParam boolean activo,
                         Principal principal, RedirectAttributes ra) {
        try {
            service.cambiarEstado(id, activo, principal.getName());
            ra.addFlashAttribute("ok", activo ? "Usuario activado" : "Usuario desactivado");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios";
    }
}
