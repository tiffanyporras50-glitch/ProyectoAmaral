package DistribuidoraAmaral.repository;

import DistribuidoraAmaral.domain.Producto;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoRepository
        extends JpaRepository<Producto, Integer> {

  
    public List<Producto> findByActivoTrueOrderByNombreAsc();

    public List<Producto> findByActivoTrueAndCategoriaIdCategoriaOrderByNombreAsc(Integer idCategoria);

  
    public List<Producto> findByActivoTrueAndNombreContainingIgnoreCaseOrActivoTrueAndMarcaContainingIgnoreCaseOrderByNombreAsc(
            String nombre, String marca);

    // CRUD de categorías: productos (activos e inactivos) asociados a una categoría
    public List<Producto> findByCategoriaIdCategoriaOrderByNombreAsc(Integer idCategoria);

    public long countByCategoriaIdCategoria(Integer idCategoria);

    @Query(value = "SELECT "
            + "(SELECT COUNT(*) FROM detalle_pedido "
            + "WHERE id_producto = :id) + "
            + "(SELECT COUNT(*) FROM movimiento_inventario "
            + "WHERE id_producto = :id)",
            nativeQuery = true)
    long contarReferencias(@Param("id") Integer id);

}
