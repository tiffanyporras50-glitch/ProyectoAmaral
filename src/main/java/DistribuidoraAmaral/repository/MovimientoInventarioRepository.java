package DistribuidoraAmaral.repository;

import DistribuidoraAmaral.domain.MovimientoInventario;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoInventarioRepository
        extends JpaRepository<MovimientoInventario, Integer> {

    List<MovimientoInventario> findAllByOrderByFechaDesc();
}
