package DistribuidoraAmaral.controller;

import DistribuidoraAmaral.service.EntregaService;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/rutas")
public class EntregaController {

    @Autowired
    private EntregaService entregaService;

    @GetMapping("/listado")
    public String listado(Model model) {

        model.addAttribute("pedidos",
                entregaService.getPedidosDisponibles());

        model.addAttribute("choferes",
                entregaService.getChoferes());

        model.addAttribute("entregas",
                entregaService.getEntregas());

        model.addAttribute("hoy", LocalDate.now());

        return "entrega/listado";
    }

    @PostMapping("/asignar")
    public String asignar(
            @RequestParam("idPedido") Integer idPedido,
            @RequestParam("idChofer") Integer idChofer,
            @RequestParam("fecha") String fecha,
            RedirectAttributes mensajes) {

        try {

            entregaService.asignar(
                    idPedido, idChofer,
                    LocalDate.parse(fecha));

            mensajes.addFlashAttribute("todoOk",
                    "Pedido asignado correctamente.");

        } catch (IllegalArgumentException ex) {

            mensajes.addFlashAttribute("error",
                    ex.getMessage());

        } catch (java.time.format.DateTimeParseException ex) {

            mensajes.addFlashAttribute("error",
                    "Seleccione una fecha válida.");
        }

        return "redirect:/rutas/listado";
    }
}
