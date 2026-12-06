package DistribuidoraAmaral.service;

import DistribuidoraAmaral.domain.*;
import DistribuidoraAmaral.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VendedorServiceImpl implements VendedorService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private DetallePedidoRepository detalleRepository;

    @Override
    @Transactional(readOnly = true)
    public List<Usuario> getClientes() {

        return usuarioRepository
                .findDistinctByActivoTrueAndRolesNombreOrderByNombreAsc(
                        "CLIENTE");
    }

    @Override
    @Transactional(readOnly = true)
    public List<Producto> getProductos() {

        return productoRepository
                .findByActivoTrueOrderByNombreAsc();
    }

    @Override
    @Transactional
    public Integer registrarPedido(Integer idCliente,
            List<Integer> idProducto,
            List<Integer> cantidad,
            String metodoPago,
            String formaEntrega,
            String username) {

        boolean clienteValido = false;

        for (Usuario u : getClientes()) {

            if (u.getIdUsuario().equals(idCliente)) {
                clienteValido = true;
            }
        }

        if (!clienteValido) {
            throw new IllegalArgumentException(
                    "Seleccione un cliente activo.");
        }

        Cliente cliente = clienteRepository
                .findById(idCliente).orElse(null);

        Usuario usuario = usuarioRepository
                .findByUsername(username).orElse(null);

        if (usuario == null || !usuario.isActivo()) {
            throw new IllegalArgumentException(
                    "Vendedor no disponible.");
        }

        Cliente vendedor = clienteRepository
                .findById(usuario.getIdUsuario()).orElse(null);

        if (cliente == null || vendedor == null) {
            throw new IllegalArgumentException(
                    "Cliente o vendedor no encontrado.");
        }

        if (!List.of("EFECTIVO", "TRANSFERENCIA",
                "SINPE", "CREDITO").contains(metodoPago)) {

            throw new IllegalArgumentException(
                    "Método de pago incorrecto.");
        }

        if (!List.of("ENVIO", "RETIRO")
                .contains(formaEntrega)) {

            throw new IllegalArgumentException(
                    "Forma de entrega incorrecta.");
        }

        if (idProducto.size() != cantidad.size()) {
            throw new IllegalArgumentException(
                    "Revise las cantidades.");
        }

        List<DetallePedido> detalles = new ArrayList<>();
        List<Integer> seleccionados = new ArrayList<>();

        BigDecimal subtotal = BigDecimal.ZERO;

        for (int i = 0; i < idProducto.size(); i++) {

            Integer unidades = cantidad.get(i);

            if (unidades == null || unidades < 0) {
                throw new IllegalArgumentException(
                        "Cantidad incorrecta.");
            }

            if (unidades == 0) {
                continue;
            }

            if (seleccionados.contains(idProducto.get(i))) {
                throw new IllegalArgumentException(
                        "No se permiten productos duplicados.");
            }

            seleccionados.add(idProducto.get(i));

            Producto producto = productoRepository
                    .findById(idProducto.get(i)).orElse(null);

            if (producto == null || !producto.getActivo()) {
                throw new IllegalArgumentException(
                        "Producto no disponible.");
            }

            if (unidades > producto.getExistencias()) {
                throw new IllegalArgumentException(
                        "Existencias insuficientes para "
                        + producto.getNombre());
            }

            DetallePedido detalle = new DetallePedido();

            detalle.setProducto(producto);
            detalle.setCantidad(unidades);
            detalle.setPrecioUnitario(producto.getPrecio());

            detalles.add(detalle);

            subtotal = subtotal.add(detalle.getSubtotal());
        }

        if (detalles.isEmpty()) {
            throw new IllegalArgumentException(
                    "Seleccione al menos un producto.");
        }

        BigDecimal iva = subtotal
                .multiply(new BigDecimal("0.13"))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal total = subtotal.add(iva);

        if (total.compareTo(
                new BigDecimal("9999999999.99")) > 0) {

            throw new IllegalArgumentException(
                    "El total supera el monto permitido.");
        }

        Pedido pedido = new Pedido();

        pedido.setCliente(cliente);
        pedido.setVendedor(vendedor);
        pedido.setEstado(EstadoPedido.RECIBIDO);
        pedido.setMetodoPago(metodoPago);
        pedido.setFormaEntrega(formaEntrega);
        pedido.setSubtotal(subtotal);
        pedido.setIva(iva);
        pedido.setTotal(total);

        pedidoRepository.save(pedido);

        for (DetallePedido detalle : detalles) {

            detalle.setPedido(pedido);
            detalleRepository.save(detalle);
        }

        return pedido.getIdPedido();
    }
}
