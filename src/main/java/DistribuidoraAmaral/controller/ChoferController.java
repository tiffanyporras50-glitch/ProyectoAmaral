package DistribuidoraAmaral.controller;

import DistribuidoraAmaral.service.EntregaService;
import DistribuidoraAmaral.service.ReglaNegocioException;
import java.security.Principal;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/chofer")
public class ChoferController {

    @Autowired
    private EntregaService entregaService;

    @GetMapping("/ruta")
    public String ruta(Model model, Principal principal) {

        model.addAttribute("entregas",
                entregaService.getRuta(principal.getName()));

        model.addAttribute("hoy", LocalDate.now());

        return "entrega/ruta";
    }

    @PostMapping("/confirmar")
    public String confirmar(
            @RequestParam("idEntrega") Integer idEntrega,
            @RequestParam("resultado") String resultado,
            @RequestParam(value = "motivo", required = false)
                    String motivo,
            Principal principal,
            RedirectAttributes mensajes) {

        try {

            entregaService.confirmar(
                    idEntrega, resultado,
                    motivo, principal.getName());

            mensajes.addFlashAttribute("todoOk",
                    "Resultado registrado correctamente.");

        } catch (IllegalArgumentException ex) {

            mensajes.addFlashAttribute("error",
                    ex.getMessage());

        } catch (ReglaNegocioException ex) {

            mensajes.addFlashAttribute("error",
                    "No fue posible actualizar el estado del pedido.");
        }

        return "redirect:/chofer/ruta";
    }
}
