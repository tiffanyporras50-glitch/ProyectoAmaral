package DistribuidoraAmaral.repository;

import DistribuidoraAmaral.domain.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByUsername(String username);

    boolean existsByUsernameAndIdUsuarioNot(
            String username, Integer idUsuario);

    @Query(value = "SELECT "
            + "(SELECT COUNT(*) FROM pedido "
            + "WHERE id_cliente = :id OR id_vendedor = :id) + "
            + "(SELECT COUNT(*) FROM movimiento_inventario "
            + "WHERE id_usuario = :id) + "
            + "(SELECT COUNT(*) FROM entrega "
            + "WHERE id_chofer = :id)",
            nativeQuery = true)
    long contarReferencias(@Param("id") Integer id);


    java.util.List<Usuario>
            findDistinctByActivoTrueAndRolesNombreOrderByNombreAsc(
                    String nombre);

}