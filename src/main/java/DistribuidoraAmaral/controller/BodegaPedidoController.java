package DistribuidoraAmaral.controller;

import DistribuidoraAmaral.domain.EstadoPedido;
import DistribuidoraAmaral.service.PedidoService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/bodega")
public class BodegaPedidoController {

    @Autowired
    private PedidoService pedidoService;

    @GetMapping("/pedidos")
    public String pedidos(Model model) {

        model.addAttribute("pedidos",
                pedidoService.getPedidos(
                        EstadoPedido.CONFIRMADO));

        return "bodega/pedidos";
    }

    @PostMapping("/preparar")
    public String preparar(
            @RequestParam("idPedido") Integer idPedido,
            RedirectAttributes mensajes) {

        try {

            pedidoService.prepararPedido(idPedido);

            mensajes.addFlashAttribute("todoOk",
                    "Pedido listo para despacho.");

        } catch (IllegalArgumentException ex) {

            mensajes.addFlashAttribute("error",
                    ex.getMessage());
        }

        return "redirect:/bodega/pedidos";
    }
}
