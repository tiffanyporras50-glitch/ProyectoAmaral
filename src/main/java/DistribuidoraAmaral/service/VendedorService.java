package DistribuidoraAmaral.service;

import DistribuidoraAmaral.domain.*;
import java.util.List;

public interface VendedorService {

    List<Usuario> getClientes();

    List<Producto> getProductos();

    Integer registrarPedido(Integer idCliente,
            List<Integer> idProducto,
            List<Integer> cantidad,
            String metodoPago,
            String formaEntrega,
            String username);
}
