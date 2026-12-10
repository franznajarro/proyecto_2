package pe.proyecto_2.controller;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.proyecto_2.model.ItemVenta;
import pe.proyecto_2.service.ClienteService;
import pe.proyecto_2.service.ProductoService;
import pe.proyecto_2.service.VentaService;

@Controller
@RequestMapping("/ventas")
public class VentaController {

    private final VentaService ventaService;
    private final ClienteService clienteService;
    private final ProductoService productoService;
    private final BigDecimal igv;

    public VentaController(VentaService ventaService, ClienteService clienteService,
                           ProductoService productoService, @Value("${sportzone.igv}") BigDecimal igv) {
        this.ventaService = ventaService;
        this.clienteService = clienteService;
        this.productoService = productoService;
        this.igv = igv;
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("clientes", clienteService.listar(null));
        model.addAttribute("productos", productoService.listar(null).stream()
            .filter(p -> Boolean.TRUE.equals(p.getEstado()) && p.getStock() > 0).toList());
        model.addAttribute("igv", igv);
        return "venta-nueva";
    }

    @PostMapping("/registrar")
    public String registrar(@RequestParam Long clienteId,
                            @RequestParam List<Long> productoId,
                            @RequestParam List<Integer> cantidad,
                            Principal principal, RedirectAttributes ra) {
        try {
            if (productoId.size() != cantidad.size()) {
                throw new IllegalArgumentException("Datos de venta inconsistentes");
            }
            List<ItemVenta> items = new ArrayList<>();
            for (int i = 0; i < productoId.size(); i++) {
                items.add(new ItemVenta(productoId.get(i), cantidad.get(i)));
            }
            Long id = ventaService.registrar(principal.getName(), clienteId, items);
            ra.addFlashAttribute("ok", "Venta registrada y stock actualizado correctamente");
            return "redirect:/ventas/" + id;
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/ventas/nueva";
        }
    }

    @GetMapping
    public String listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         Model model) {
        LocalDate d = desde != null ? desde : LocalDate.now().withDayOfMonth(1);
        LocalDate h = hasta != null ? hasta : LocalDate.now();
        try {
            model.addAttribute("ventas", ventaService.listar(d, h));
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("ventas", List.of());
        }
        model.addAttribute("desde", d);
        model.addAttribute("hasta", h);
        return "ventas";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return ventaService.detalle(id).map(v -> {
            model.addAttribute("venta", v);
            return "venta-detalle";
        }).orElseGet(() -> {
            ra.addFlashAttribute("error", "La venta no existe");
            return "redirect:/ventas";
        });
    }
}
