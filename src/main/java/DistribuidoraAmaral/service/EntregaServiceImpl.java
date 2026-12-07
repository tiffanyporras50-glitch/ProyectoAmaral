package DistribuidoraAmaral.service;

import DistribuidoraAmaral.domain.*;
import DistribuidoraAmaral.repository.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EntregaServiceImpl implements EntregaService {

    @Autowired
    private EntregaRepository entregaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PedidoService pedidoService;

    @Override
    @Transactional(readOnly = true)
    public List<Pedido> getPedidosDisponibles() {

        List<Pedido> pedidos = new ArrayList<>();

        for (Pedido p : pedidoService.getPedidos(
                EstadoPedido.LISTO_DESPACHO)) {

            if ("ENVIO".equals(p.getFormaEntrega())) {
                pedidos.add(p);
            }
        }

        return pedidos;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Usuario> getChoferes() {

        return usuarioRepository
                .findDistinctByActivoTrueAndRolesNombreOrderByNombreAsc(
                        "CHOFER");
    }

    @Override
    @Transactional(readOnly = true)
    public List<Entrega> getEntregas() {

        return entregaRepository
                .findAllByOrderByFechaEntregaDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Entrega> getRuta(String username) {

        return entregaRepository
                .findByChoferUsernameAndFechaEntregaOrderByIdEntregaAsc(
                        username, LocalDate.now());
    }

    @Override
    @Transactional
    public void asignar(Integer idPedido, Integer idChofer,
            LocalDate fecha) {

        Pedido pedido = pedidoService.getPedido(idPedido);

        if (pedido == null ||
                pedido.getEstado() != EstadoPedido.LISTO_DESPACHO) {

            throw new IllegalArgumentException(
                    "El pedido no está listo para despacho.");
        }

        if (!"ENVIO".equals(pedido.getFormaEntrega())) {
            throw new IllegalArgumentException(
                    "El pedido no requiere envío.");
        }

        Usuario chofer = usuarioRepository
                .findById(idChofer).orElse(null);

        if (chofer == null || !chofer.isActivo()) {
            throw new IllegalArgumentException(
                    "El chofer no está disponible.");
        }

        boolean esChofer = false;

        for (Rol rol : chofer.getRoles()) {

            if ("CHOFER".equals(rol.getNombre())) {
                esChofer = true;
            }
        }

        if (!esChofer) {
            throw new IllegalArgumentException(
                    "El usuario seleccionado no es chofer.");
        }

        if (fecha == null || fecha.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Seleccione una fecha válida.");
        }

        Entrega entrega = entregaRepository
                .findByPedidoIdPedido(idPedido)
                .orElse(new Entrega());

        if ("ENTREGADO".equals(entrega.getResultado())) {
            throw new IllegalArgumentException(
                    "El pedido ya fue entregado.");
        }

        entrega.setPedido(pedido);
        entrega.setChofer(chofer);
        entrega.setFechaEntrega(fecha);
        entrega.setResultado(null);
        entrega.setMotivo(null);
        entrega.setFechaRegistro(null);

        entregaRepository.save(entrega);
    }

    @Override
    @Transactional
    public void confirmar(Integer idEntrega, String resultado,
            String motivo, String username) {

        Entrega entrega = entregaRepository
                .findById(idEntrega).orElse(null);

        if (entrega == null ||
                !entrega.getChofer().getUsername().equals(username)) {

            throw new IllegalArgumentException(
                    "La entrega no está asignada a este chofer.");
        }

        if (!entrega.getFechaEntrega().equals(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "La entrega no corresponde al día de hoy.");
        }

        if (entrega.getResultado() != null ||
                entrega.getPedido().getEstado()
                        != EstadoPedido.LISTO_DESPACHO) {

            throw new IllegalArgumentException(
                    "La entrega ya no está pendiente.");
        }

        if (!"ENTREGADO".equals(resultado)
                && !"NO_ENTREGADO".equals(resultado)) {

            throw new IllegalArgumentException(
                    "Resultado incorrecto.");
        }

        if ("NO_ENTREGADO".equals(resultado)
                && (motivo == null || motivo.isBlank())) {

            throw new IllegalArgumentException(
                    "Debe indicar el motivo de no entrega.");
        }

        if (motivo != null && motivo.length() > 200) {
            throw new IllegalArgumentException(
                    "El motivo no puede superar 200 caracteres.");
        }

        if ("ENTREGADO".equals(resultado)) {
            motivo = null;
        }

        pedidoService.cambiarEstado(
                entrega.getPedido().getIdPedido(),
                EstadoPedido.valueOf(resultado),
                motivo);

        entrega.setResultado(resultado);
        entrega.setMotivo(motivo);
        entrega.setFechaRegistro(LocalDateTime.now());

        entregaRepository.save(entrega);
    }
}
