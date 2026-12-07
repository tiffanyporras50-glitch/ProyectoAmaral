package DistribuidoraAmaral.controller;

import DistribuidoraAmaral.domain.Item;
import DistribuidoraAmaral.domain.Pedido;
import DistribuidoraAmaral.service.CarritoService;
import DistribuidoraAmaral.service.PedidoService;
import jakarta.servlet.http.HttpSession;
import java.security.Principal;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Carrito de compras del cliente (HU 13) y realizar pedido (HU 14).
 * Basado en la guía de la semana 12, adaptado a Distribuidora Amaral.
 *
 * @author Tiffany Porras
 */
@Controller
@RequestMapping("/carrito")
public class CarritoController {

    // Los atributos son final para asegurar la inmutabilidad
    private final CarritoService carritoService;
    private final PedidoService pedidoService;

    // Inyección por constructor (no requiere @Autowired en Spring moderno)
    public CarritoController(CarritoService carritoService, PedidoService pedidoService) {
        this.carritoService = carritoService;
        this.pedidoService = pedidoService;
    }

    // --- 1. MOSTRAR EL CARRITO ---
    @GetMapping("/listado")
    public String listado(HttpSession session, Model model) {
        List<Item> carrito = carritoService.obtenerCarrito(session);
        model.addAttribute("carritoItems", carrito);
        model.addAttribute("subtotalCarrito", carritoService.calcularSubtotal(carrito));
        model.addAttribute("ivaCarrito", carritoService.calcularIva(carrito));
        model.addAttribute("totalCarrito", carritoService.calcularTotal(carrito));
        model.addAttribute("montoMinimo", CarritoService.MONTO_MINIMO);
        return "/carrito/listado";
    }

    // --- 2. AGREGAR PRODUCTO (se llama con AJAX desde el catálogo) ---
    @PostMapping("/agregar")
    public ModelAndView agregar(@RequestParam("idProducto") Integer idProducto,
            HttpSession session, Model model) {
        try {
            List<Item> carrito = carritoService.obtenerCarrito(session);
            carritoService.agregarProducto(carrito, idProducto);
            carritoService.guardarCarrito(session, carrito);
            // Se devuelve solo el fragmento del botón del carrito para actualizar el menú
            return new ModelAndView("/carrito/fragmentos :: verCarrito", model.asMap());
        } catch (RuntimeException e) {
            model.addAttribute("errorMensaje", e.getMessage());
            return new ModelAndView("/carrito/fragmentos :: errorCarrito", model.asMap());
        }
    }

    // --- 3. ELIMINAR UN PRODUCTO DEL CARRITO ---
    @PostMapping("/eliminar/{idProducto}")
    public String eliminarItem(@PathVariable("idProducto") Integer idProducto,
            HttpSession session, RedirectAttributes redirectAttributes) {
        List<Item> carrito = carritoService.obtenerCarrito(session);
        carritoService.eliminarItem(carrito, idProducto);
        carritoService.guardarCarrito(session, carrito);
        redirectAttributes.addFlashAttribute("todoOk", "Producto eliminado del carrito.");
        return "redirect:/carrito/listado";
    }

    // --- 4. MODIFICAR LA CANTIDAD DE UN PRODUCTO ---
    @GetMapping("/modificar/{idProducto}")
    public String modificar(@PathVariable("idProducto") Integer idProducto,
            HttpSession session, Model model) {
        Item item = carritoService.buscarItem(carritoService.obtenerCarrito(session), idProducto);
        if (item == null) {
            return "redirect:/carrito/listado";
        }
        model.addAttribute("item", item);
        return "/carrito/modifica";
    }

    @PostMapping("/actualizar")
    public String actualizarCantidad(@RequestParam("producto.idProducto") Integer idProducto,
            @RequestParam("cantidad") int nuevaCantidad,
            HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            List<Item> carrito = carritoService.obtenerCarrito(session);
            carritoService.actualizarCantidad(carrito, idProducto, nuevaCantidad);
            carritoService.guardarCarrito(session, carrito);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/carrito/listado";
    }

    // --- 5. REALIZAR EL PEDIDO (HU 14) ---
    @PostMapping("/pedido")
    public String realizarPedido(@RequestParam("metodoPago") String metodoPago,
            @RequestParam("formaEntrega") String formaEntrega,
            @RequestParam(name = "observacion", required = false) String observacion,
            HttpSession session, Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            List<Item> carrito = carritoService.obtenerCarrito(session);

            // 1. La lógica transaccional ocurre en el servicio
            Pedido pedido = carritoService.realizarPedido(carrito, principal.getName(),
                    metodoPago, formaEntrega, observacion);

            // 2. Limpiar el carrito después de registrar el pedido
            carritoService.limpiarCarrito(session);

            // 3. Pasar el número de pedido a la página de confirmación
            redirectAttributes.addFlashAttribute("idPedido", pedido.getIdPedido());
            return "redirect:/carrito/verPedido";

        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/carrito/listado";
        }
    }

    // --- 6. CONFIRMACIÓN DEL PEDIDO ---
    @GetMapping("/verPedido")
    public String verPedido(Principal principal, Model model) {
        // El número de pedido llega como flash attribute desde realizarPedido
        Integer idPedido = (Integer) model.getAttribute("idPedido");
        if (idPedido == null) {
            return "redirect:/cliente/pedidos";
        }
        Pedido pedido = pedidoService.getPedido(idPedido);
        // Solo el cliente dueño del pedido puede ver la confirmación
        if (pedido == null || !pedido.getCliente().getUsername().equals(principal.getName())) {
            return "redirect:/cliente/pedidos";
        }
        model.addAttribute("pedido", pedido);
        return "/carrito/verPedido";
    }
}
