package DistribuidoraAmaral.controller;

import DistribuidoraAmaral.service.PedidoService;
import java.security.Principal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/cliente")
public class ClientePedidoController {

    @Autowired
    private PedidoService pedidoService;

    @GetMapping("/pedidos")
    public String pedidos(Model model, Principal principal) {

        model.addAttribute("pedidos",
                pedidoService.getPedidosCliente(
                        principal.getName()));

        return "cliente/pedidos";
    }
}
