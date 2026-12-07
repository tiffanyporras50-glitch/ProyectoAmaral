package DistribuidoraAmaral.controller;

import DistribuidoraAmaral.service.InventarioService;
import java.security.Principal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/inventario")
public class InventarioController {

    @Autowired
    private InventarioService inventarioService;

    @GetMapping("/listado")
    public String listado(Model model) {

        model.addAttribute("productos",
                inventarioService.getProductos());

        model.addAttribute("movimientos",
                inventarioService.getMovimientos());

        return "inventario/listado";
    }

    @PostMapping("/guardar")
    public String guardar(
            @RequestParam("idProducto") Integer idProducto,
            @RequestParam("tipo") String tipo,
            @RequestParam("cantidad") Integer cantidad,
            @RequestParam(value = "observacion",
                    required = false) String observacion,
            Principal principal,
            RedirectAttributes mensajes) {

        try {

            inventarioService.registrar(
                    idProducto, tipo, cantidad,
                    observacion, principal.getName());

            mensajes.addFlashAttribute("todoOk",
                    "Movimiento registrado correctamente.");

        } catch (IllegalArgumentException ex) {

            mensajes.addFlashAttribute("error",
                    ex.getMessage());
        }

        return "redirect:/inventario/listado";
    }
}
