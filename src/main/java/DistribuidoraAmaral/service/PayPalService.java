package DistribuidoraAmaral.service;

import DistribuidoraAmaral.domain.EstadoPedido;
import DistribuidoraAmaral.domain.Item;
import DistribuidoraAmaral.domain.Pedido;
import DistribuidoraAmaral.repository.PedidoRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PayPalService {

    public record Aprobacion(String idOrden, String url) {}
    public record Pago(Integer idPedido, boolean nuevo) {}

    private final PayPalClient cliente;
    private final CarritoService carritoService;
    private final PedidoRepository pedidos;
    private final BigDecimal tipoCambio;
    private final String urlRetorno;
    private final String urlCancelacion;

    public PayPalService(PayPalClient cliente, CarritoService carritoService, PedidoRepository pedidos,
            @Value("${paypal.tipo-cambio:${PAYPAL_TIPO_CAMBIO:0}}") BigDecimal tipoCambio,
            @Value("${paypal.return-url:${PAYPAL_RETURN_URL:http://localhost/paypal/exito}}") String urlRetorno,
            @Value("${paypal.cancel-url:${PAYPAL_CANCEL_URL:http://localhost/paypal/cancelado}}") String urlCancelacion) {
        this.cliente = cliente;
        this.carritoService = carritoService;
        this.pedidos = pedidos;
        this.tipoCambio = tipoCambio;
        this.urlRetorno = urlRetorno;
        this.urlCancelacion = urlCancelacion;
    }

    @Transactional
    public Aprobacion iniciarPago(List<Item> carrito, String usuario, String entrega, String observacion) {
        if (!cliente.estaConfigurado() || tipoCambio.signum() <= 0) {
            throw new IllegalArgumentException("El pago con PayPal todavía no está configurado.");
        }

        Pedido pedido = carritoService.crearPedidoPendiente(carrito, usuario, entrega, observacion);
        BigDecimal montoUsd = pedido.getTotal().divide(tipoCambio, 2, RoundingMode.HALF_UP);
        if (montoUsd.signum() <= 0) {
            throw new IllegalArgumentException("El monto en dólares debe ser mayor que cero.");
        }
        String referencia = java.util.UUID.randomUUID().toString();
        Map<String, Object> cuerpo = Map.of(
                "intent", "CAPTURE",
                "purchase_units", List.of(Map.of(
                        "reference_id", "PEDIDO-" + pedido.getIdPedido(),
                        "amount", Map.of("currency_code", "USD", "value", montoUsd.toPlainString()))),
                "payment_source", Map.of("paypal", Map.of("experience_context", Map.of(
                        "brand_name", "Distribuidora Amaral",
                        "user_action", "PAY_NOW",
                        "shipping_preference", "NO_SHIPPING",
                        "return_url", urlRetorno,
                        "cancel_url", urlCancelacion))));

        Map<?, ?> orden = cliente.crearOrden(cuerpo, referencia);
        String idOrden = (String) orden.get("id");
        if (idOrden == null || idOrden.isBlank()) {
            throw new IllegalStateException("PayPal no devolvió el identificador de la orden.");
        }
        for (Object enlace : (List<?>) orden.get("links")) {
            Map<?, ?> datos = (Map<?, ?>) enlace;
            if ("payer-action".equals(datos.get("rel")) || "approve".equals(datos.get("rel"))) {
                pedido.setPaypalOrderId(idOrden);
                pedido.setPaypalTotalUsd(montoUsd);
                return new Aprobacion(idOrden, (String) datos.get("href"));
            }
        }
        throw new IllegalStateException("PayPal no devolvió un enlace de aprobación.");
    }

    @Transactional
    public Pago capturarPago(String idOrden, String usuario) {
        Pedido pedido = pedidos.findByPaypalOrderId(idOrden)
                .orElseThrow(() -> new IllegalArgumentException("Orden de PayPal desconocida."));
        if (!usuario.equals(pedido.getCliente().getUsername())) {
            throw new AccessDeniedException("El pedido pertenece a otro cliente.");
        }
        if (pedido.getPaypalCaptureId() != null) {
            return new Pago(pedido.getIdPedido(), false);
        }
        if (pedido.getEstado() != EstadoPedido.PENDIENTE_PAGO) {
            throw new IllegalStateException("El pedido no está pendiente de pago.");
        }

        Map<?, ?> respuesta = cliente.capturarOrden(idOrden);
        if (!"COMPLETED".equals(respuesta.get("status"))) {
            throw new IllegalStateException("PayPal todavía no confirma el pago.");
        }
        Map<?, ?> unidad = (Map<?, ?>) ((List<?>) respuesta.get("purchase_units")).getFirst();
        Map<?, ?> pagos = (Map<?, ?>) unidad.get("payments");
        Map<?, ?> captura = (Map<?, ?>) ((List<?>) pagos.get("captures")).getFirst();
        Map<?, ?> monto = (Map<?, ?>) captura.get("amount");
        String idCaptura = (String) captura.get("id");
        if (!"COMPLETED".equals(captura.get("status")) || idCaptura == null || idCaptura.isBlank()
                || !"USD".equals(monto.get("currency_code"))
                || pedido.getPaypalTotalUsd().compareTo(new BigDecimal(monto.get("value").toString())) != 0) {
            throw new IllegalStateException("La captura de PayPal no coincide con el pedido.");
        }

        pedido.setPaypalCaptureId(idCaptura);
        // El pedido ya puede pasar a bodega, donde se rebajan las existencias.
        pedido.setEstado(EstadoPedido.RECIBIDO);
        return new Pago(pedido.getIdPedido(), true);
    }
}
