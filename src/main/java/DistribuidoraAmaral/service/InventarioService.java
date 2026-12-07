package DistribuidoraAmaral.service;

import DistribuidoraAmaral.domain.MovimientoInventario;
import DistribuidoraAmaral.domain.Producto;
import java.util.List;

public interface InventarioService {

    List<Producto> getProductos();

    List<MovimientoInventario> getMovimientos();

    void registrar(Integer idProducto, String tipo,
            Integer cantidad, String observacion,
            String username);
}
