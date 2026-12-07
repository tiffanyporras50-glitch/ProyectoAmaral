package DistribuidoraAmaral.repository;

import DistribuidoraAmaral.domain.Entrega;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntregaRepository
        extends JpaRepository<Entrega, Integer> {

    Optional<Entrega> findByPedidoIdPedido(Integer idPedido);

    List<Entrega>
            findByChoferUsernameAndFechaEntregaOrderByIdEntregaAsc(
                    String username, LocalDate fecha);

    List<Entrega> findAllByOrderByFechaEntregaDesc();
}
