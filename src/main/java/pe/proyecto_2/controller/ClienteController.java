package pe.proyecto_2.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.proyecto_2.model.Cliente;
import pe.proyecto_2.service.ClienteService;

@Controller
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) { this.service = service; }

    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Long editar, Model model) {
        model.addAttribute("clientes", service.listar(q));
        model.addAttribute("q", q);
        model.addAttribute("cliente", editar == null ? new Cliente() : service.buscar(editar).orElse(new Cliente()));
        return "clientes";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Cliente cliente, RedirectAttributes ra) {
        try {
            service.guardar(cliente);
            ra.addFlashAttribute("ok", "Cliente guardado correctamente");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/clientes";
    }
}
