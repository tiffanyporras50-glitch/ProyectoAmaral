package DistribuidoraAmaral.service;

import DistribuidoraAmaral.domain.Cliente;
import DistribuidoraAmaral.domain.DetallePedido;
import DistribuidoraAmaral.domain.EstadoPedido;
import DistribuidoraAmaral.domain.Item;
import DistribuidoraAmaral.domain.Pedido;
import DistribuidoraAmaral.domain.Producto;
import DistribuidoraAmaral.domain.Usuario;
import DistribuidoraAmaral.repository.ClienteRepository;
import DistribuidoraAmaral.repository.DetallePedidoRepository;
import DistribuidoraAmaral.repository.PedidoRepository;
import DistribuidoraAmaral.repository.ProductoRepository;
import DistribuidoraAmaral.repository.UsuarioRepository;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica del carrito de compras (HU 13) y de realizar el pedido (HU 14).
 * Basado en la guía de la semana 12, adaptado a Distribuidora Amaral:
 * en vez de factura y venta se registra un pedido con sus detalles.
 *
 * @author Tiffany Porras
 */
@Service
public class CarritoService {

    private static final String ATTRIBUTE_CARRITO = "carrito";

    // Reglas del negocio de Amaral
    public static final BigDecimal PORCENTAJE_IVA = new BigDecimal("0.13");
    public static final BigDecimal MONTO_MINIMO = new BigDecimal("10000");
    private static final List<String> METODOS_PAGO = List.of("EFECTIVO", "TRANSFERENCIA", "SINPE", "CREDITO");
    private static final List<String> FORMAS_ENTREGA = List.of("ENVIO", "RETIRO");

    // Los atributos son final para asegurar la inmutabilidad
    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;

    // Inyección por constructor (no requiere @Autowired en Spring moderno)
    public CarritoService(ProductoRepository productoRepository,
            PedidoRepository pedidoRepository,
            DetallePedidoRepository detallePedidoRepository,
            UsuarioRepository usuarioRepository,
            ClienteRepository clienteRepository) {
        this.productoRepository = productoRepository;
        this.pedidoRepository = pedidoRepository;
        this.detallePedidoRepository = detallePedidoRepository;
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
    }

    // --- 1. Gestión de la sesión ---
    public List<Item> obtenerCarrito(HttpSession session) {
        @SuppressWarnings("unchecked")
        List<Item> carrito = (List<Item>) session.getAttribute(ATTRIBUTE_CARRITO);
        if (carrito == null) {
            carrito = new ArrayList<>();
        }
        return carrito;
    }

    public void guardarCarrito(HttpSession session, List<Item> carrito) {
        session.setAttribute(ATTRIBUTE_CARRITO, carrito);
    }

    public void limpiarCarrito(HttpSession session) {
        session.removeAttribute(ATTRIBUTE_CARRITO);
    }

    // --- 2. Operaciones del carrito (HU 13) ---
    public void agregarProducto(List<Item> carrito, Integer idProducto) {
        // 1. Buscar el producto en la base de datos
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado."));

        if (!Boolean.TRUE.equals(producto.getActivo())) {
            throw new RuntimeException("El producto no está disponible.");
        }

        // 2. Buscar si el producto ya está en el carrito
        Item item = buscarItem(carrito, idProducto);
        int nuevaCantidad = (item == null ? 0 : item.getCantidad()) + 1;

        // 3. Validación de existencias
        if (nuevaCantidad > producto.getExistencias()) {
            throw new RuntimeException("No hay existencias suficientes de " + producto.getNombre() + ".");
        }

        if (item != null) {
            item.setCantidad(nuevaCantidad);
        } else {
            // 4. Nuevo item, guardando el precio actual
            carrito.add(new Item(producto, 1, producto.getPrecio()));
        }
    }

    public Item buscarItem(List<Item> carrito, Integer idProducto) {
        if (carrito == null) {
            return null;
        }
        return carrito.stream()
                .filter(i -> i.getProducto().getIdProducto().equals(idProducto))
                .findFirst()
                .orElse(null);
    }

    public void eliminarItem(List<Item> carrito, Integer idProducto) {
        carrito.removeIf(i -> i.getProducto().getIdProducto().equals(idProducto));
    }

    public void actualizarCantidad(List<Item> carrito, Integer idProducto, int nuevaCantidad) {
        if (nuevaCantidad <= 0) {
            eliminarItem(carrito, idProducto);
            return;
        }
        Optional<Item> itemExistente = Optional.ofNullable(buscarItem(carrito, idProducto));
        if (itemExistente.isPresent()) {
            Item item = itemExistente.get();
            if (nuevaCantidad > item.getProducto().getExistencias()) {
                throw new RuntimeException("No hay existencias suficientes de "
                        + item.getProducto().getNombre() + ".");
            }
            item.setCantidad(nuevaCantidad);
        }
    }

    public int contarUnidades(List<Item> carrito) {
        return carrito == null ? 0 : carrito.stream().mapToInt(Item::getCantidad).sum();
    }

    // --- 3. Cálculos: subtotal, IVA y total (HU 13) ---
    public BigDecimal calcularSubtotal(List<Item> carrito) {
        return carrito.stream()
                .map(Item::getSubTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calcularIva(List<Item> carrito) {
        return calcularSubtotal(carrito).multiply(PORCENTAJE_IVA).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularTotal(List<Item> carrito) {
        return calcularSubtotal(carrito).add(calcularIva(carrito));
    }

    // --- 4. Realizar el pedido (HU 14) ---
    @Transactional
    public Pedido realizarPedido(List<Item> carrito, String username,
            String metodoPago, String formaEntrega, String observacion) {

        if (metodoPago == null || !METODOS_PAGO.contains(metodoPago)) {
            throw new IllegalArgumentException("Seleccione un método de pago válido.");
        }
        return guardarPedido(carrito, username, metodoPago, formaEntrega, observacion, EstadoPedido.RECIBIDO);
    }

    @Transactional
    public Pedido crearPedidoPendiente(List<Item> carrito, String username,
            String formaEntrega, String observacion) {
        return guardarPedido(carrito, username, "PAYPAL", formaEntrega, observacion, EstadoPedido.PENDIENTE_PAGO);
    }

    private Pedido guardarPedido(List<Item> carrito, String username, String metodoPago,
            String formaEntrega, String observacion, EstadoPedido estado) {
        if (carrito == null || carrito.isEmpty()) {
            throw new RuntimeException("El carrito está vacío.");
        }
        if (!FORMAS_ENTREGA.contains(formaEntrega)) {
            throw new RuntimeException("Seleccione una forma de entrega válida.");
        }

        BigDecimal subtotal = calcularSubtotal(carrito);
        if (subtotal.compareTo(MONTO_MINIMO) < 0) {
            throw new RuntimeException("El monto mínimo de compra es de ₡10,000.00 (sin IVA).");
        }

        // 1. Cliente que está haciendo el pedido (usuario con sesión iniciada)
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado."));
        Cliente cliente = clienteRepository.findById(usuario.getIdUsuario())
                .orElseThrow(() -> new RuntimeException("Cliente no encontrado."));

        // 2. Crear el pedido con su estado inicial
        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setEstado(estado);
        pedido.setMetodoPago(metodoPago);
        pedido.setFormaEntrega(formaEntrega);
        pedido.setSubtotal(subtotal);
        pedido.setIva(calcularIva(carrito));
        pedido.setTotal(calcularTotal(carrito));
        if (observacion != null && !observacion.isBlank()) {
            pedido.setObservacion(observacion.trim());
        }
        pedido = pedidoRepository.save(pedido);

        // 3. Crear los detalles del pedido (revisando de nuevo las existencias)
        for (Item item : carrito) {
            Producto producto = productoRepository.findById(item.getProducto().getIdProducto())
                    .orElseThrow(() -> new RuntimeException("Producto no encontrado."));
            if (item.getCantidad() > producto.getExistencias()) {
                throw new RuntimeException("Ya no hay existencias suficientes de " + producto.getNombre() + ".");
            }
            DetallePedido detalle = new DetallePedido();
            detalle.setPedido(pedido);
            detalle.setProducto(producto);
            detalle.setCantidad(item.getCantidad());
            detalle.setPrecioUnitario(item.getPrecioHistorico());
            detallePedidoRepository.save(detalle);
            pedido.getDetalles().add(detalle);
        }

        // Las existencias se rebajan cuando bodega registra la salida (HU 10 y HU 18),
        // igual que en los pedidos que registra el vendedor (HU 16).
        return pedido;
    }
}
