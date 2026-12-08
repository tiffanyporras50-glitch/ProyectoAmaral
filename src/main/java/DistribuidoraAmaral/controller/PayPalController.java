package DistribuidoraAmaral.controller;

import DistribuidoraAmaral.service.CarritoService;
import DistribuidoraAmaral.service.PayPalService;
import jakarta.servlet.http.HttpSession;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

@Controller
@RequestMapping("/paypal")
public class PayPalController {

    private final PayPalService payPalService;
    private final CarritoService carritoService;

    public PayPalController(PayPalService payPalService, CarritoService carritoService) {
        this.payPalService = payPalService;
        this.carritoService = carritoService;
    }

    @PostMapping("/checkout")
    public RedirectView checkout(@RequestParam("formaEntrega") String entrega,
            @RequestParam(name = "observacion", required = false) String observacion,
            Principal usuario, HttpSession session, RedirectAttributes mensajes) {
        try {
            PayPalService.Aprobacion aprobacion = payPalService.iniciarPago(
                    carritoService.obtenerCarrito(session), usuario.getName(), entrega, observacion);
            session.setAttribute("paypalOrdenActual", aprobacion.idOrden());
            RedirectView vista = new RedirectView(aprobacion.url());
            vista.setExposeModelAttributes(false);
            return vista;
        } catch (IllegalArgumentException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        } catch (RuntimeException e) {
            mensajes.addFlashAttribute("error", "No se pudo iniciar el pago con PayPal.");
        }
        return new RedirectView("/carrito/listado", true);
    }

    @GetMapping("/exito")
    public String exito(@RequestParam("token") String idOrden, Principal usuario,
            HttpSession session, RedirectAttributes mensajes) {
        try {
            PayPalService.Pago pago = payPalService.capturarPago(idOrden, usuario.getName());
            if (pago.nuevo() && idOrden.equals(session.getAttribute("paypalOrdenActual"))) {
                carritoService.limpiarCarrito(session);
                session.removeAttribute("paypalOrdenActual");
            }
            mensajes.addFlashAttribute("idPedido", pago.idPedido());
            mensajes.addFlashAttribute("todoOk", "Pago de PayPal recibido.");
            return "redirect:/carrito/verPedido";
        } catch (RuntimeException e) {
            mensajes.addFlashAttribute("error", "No se pudo confirmar el pago con PayPal.");
            return "redirect:/carrito/listado";
        }
    }

    @GetMapping("/cancelado")
    public String cancelado(RedirectAttributes mensajes) {
        mensajes.addFlashAttribute("error", "Cancelaste el pago. Tu carrito sigue disponible.");
        return "redirect:/carrito/listado";
    }
}
