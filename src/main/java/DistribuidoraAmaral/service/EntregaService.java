package DistribuidoraAmaral.service;

import DistribuidoraAmaral.domain.Entrega;
import DistribuidoraAmaral.domain.Pedido;
import DistribuidoraAmaral.domain.Usuario;
import java.time.LocalDate;
import java.util.List;

public interface EntregaService {

    List<Pedido> getPedidosDisponibles();

    List<Usuario> getChoferes();

    List<Entrega> getEntregas();

    List<Entrega> getRuta(String username);

    void asignar(Integer idPedido, Integer idChofer,
            LocalDate fecha);

    void confirmar(Integer idEntrega, String resultado,
            String motivo, String username);
}
