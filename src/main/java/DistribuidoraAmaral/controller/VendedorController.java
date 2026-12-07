package DistribuidoraAmaral.controller;

import DistribuidoraAmaral.service.VendedorService;
import java.security.Principal;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/vendedor")
public class VendedorController {

    @Autowired
    private VendedorService vendedorService;

    @GetMapping("/pedido")
    public String pedido(Model model) {

        model.addAttribute("clientes",
                vendedorService.getClientes());

        model.addAttribute("productos",
                vendedorService.getProductos());

        return "vendedor/pedido";
    }

    @PostMapping("/guardar")
    public String guardar(
            @RequestParam("idCliente") Integer idCliente,
            @RequestParam("idProducto") List<Integer> idProducto,
            @RequestParam("cantidad") List<Integer> cantidad,
            @RequestParam("metodoPago") String metodoPago,
            @RequestParam("formaEntrega") String formaEntrega,
            Principal principal,
            RedirectAttributes mensajes) {

        try {

            Integer idPedido = vendedorService.registrarPedido(
                    idCliente, idProducto, cantidad,
                    metodoPago, formaEntrega,
                    principal.getName());

            mensajes.addFlashAttribute("todoOk",
                    "Pedido #" + idPedido
                    + " registrado correctamente.");

        } catch (IllegalArgumentException ex) {

            mensajes.addFlashAttribute("error",
                    ex.getMessage());
        }

        return "redirect:/vendedor/pedido";
    }
}
