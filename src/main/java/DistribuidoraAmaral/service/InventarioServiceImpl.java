package DistribuidoraAmaral.service;

import DistribuidoraAmaral.domain.MovimientoInventario;
import DistribuidoraAmaral.domain.Producto;
import DistribuidoraAmaral.domain.Usuario;
import DistribuidoraAmaral.repository.MovimientoInventarioRepository;
import DistribuidoraAmaral.repository.ProductoRepository;
import DistribuidoraAmaral.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventarioServiceImpl implements InventarioService {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MovimientoInventarioRepository movimientoRepository;

    @Override
    @Transactional(readOnly = true)
    public List<Producto> getProductos() {

        return productoRepository
                .findByActivoTrueOrderByNombreAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientos() {

        return movimientoRepository
                .findAllByOrderByFechaDesc();
    }

    @Override
    @Transactional
    public void registrar(Integer idProducto, String tipo,
            Integer cantidad, String observacion,
            String username) {

        Producto producto = productoRepository
                .findById(idProducto).orElse(null);

        Usuario usuario = usuarioRepository
                .findByUsername(username).orElse(null);

        if (producto == null || !producto.getActivo()) {
            throw new IllegalArgumentException(
                    "El producto no está disponible.");
        }

        if (usuario == null || !usuario.isActivo()) {
            throw new IllegalArgumentException(
                    "El usuario no está disponible.");
        }

        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor que cero.");
        }

        if (observacion != null && observacion.length() > 255) {
            throw new IllegalArgumentException(
                    "La observación es demasiado extensa.");
        }

        if ("ENTRADA".equals(tipo)) {

            if (cantidad > Integer.MAX_VALUE
                    - producto.getExistencias()) {
                throw new IllegalArgumentException(
                        "La cantidad es demasiado grande.");
            }

            producto.setExistencias(
                    producto.getExistencias() + cantidad);

        } else if ("SALIDA".equals(tipo)) {

            if (cantidad > producto.getExistencias()) {
                throw new IllegalArgumentException(
                        "No hay existencias suficientes.");
            }

            producto.setExistencias(
                    producto.getExistencias() - cantidad);

        } else {

            throw new IllegalArgumentException(
                    "Movimiento incorrecto.");
        }

        productoRepository.save(producto);

        MovimientoInventario movimiento =
                new MovimientoInventario();

        movimiento.setProducto(producto);
        movimiento.setUsuario(usuario);
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setObservacion(observacion);
        movimiento.setFecha(LocalDateTime.now());

        movimientoRepository.save(movimiento);
    }
}
