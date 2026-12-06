package DistribuidoraAmaral.repository;

import DistribuidoraAmaral.domain.DetallePedido;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetallePedidoRepository
        extends JpaRepository<DetallePedido, Integer> {
}
