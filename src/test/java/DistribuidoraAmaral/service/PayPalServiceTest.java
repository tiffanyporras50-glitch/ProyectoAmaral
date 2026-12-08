package DistribuidoraAmaral.service;

import DistribuidoraAmaral.domain.Cliente;
import DistribuidoraAmaral.domain.EstadoPedido;
import DistribuidoraAmaral.domain.Pedido;
import DistribuidoraAmaral.repository.PedidoRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PayPalServiceTest {
    private final PayPalClient cliente = mock(PayPalClient.class);
    private final PedidoRepository pedidos = mock(PedidoRepository.class);
    private final CarritoService carrito = mock(CarritoService.class);
    private final PayPalService servicio = new PayPalService(cliente, carrito, pedidos,
            new BigDecimal("500"), "http://localhost/paypal/exito", "http://localhost/paypal/cancelado");
    private final Pedido pedido = new Pedido();

    @BeforeEach
    void preparar() {
        Cliente comprador = new Cliente();
        comprador.setUsername("cliente");
        pedido.setCliente(comprador);
        pedido.setIdPedido(1);
        pedido.setTotal(new BigDecimal("11300"));
        pedido.setEstado(EstadoPedido.PENDIENTE_PAGO);
        pedido.setPaypalTotalUsd(new BigDecimal("22.60"));
        when(pedidos.findByPaypalOrderId("ORDEN")).thenReturn(Optional.of(pedido));
    }

    @Test
    void enviaElTotalConvertidoYDejaElPedidoPendiente() {
        when(cliente.estaConfigurado()).thenReturn(true);
        when(carrito.crearPedidoPendiente(List.of(), "cliente", "RETIRO", null)).thenReturn(pedido);
        doReturn(Map.of(
                "id", "ORDEN", "links", List.of(Map.of("rel", "payer-action", "href", "https://example.com/aprobar")))).when(cliente).crearOrden(anyMap(), anyString());

        assertEquals("ORDEN", servicio.iniciarPago(List.of(), "cliente", "RETIRO", null).idOrden());
        assertEquals("ORDEN", pedido.getPaypalOrderId());
        assertEquals(new BigDecimal("22.60"), pedido.getPaypalTotalUsd());
        assertEquals(EstadoPedido.PENDIENTE_PAGO, pedido.getEstado());
        verify(cliente).crearOrden(argThat(orden -> orden.toString().contains("22.60")), anyString());
    }

    @Test
    void confirmaUnaSolaVezAunqueSeRepitaElRetorno() {
        doReturn(respuesta("22.60", "USD")).when(cliente).capturarOrden("ORDEN");
        assertTrue(servicio.capturarPago("ORDEN", "cliente").nuevo());
        assertFalse(servicio.capturarPago("ORDEN", "cliente").nuevo());
        assertEquals(EstadoPedido.RECIBIDO, pedido.getEstado());
        assertEquals("CAPTURA", pedido.getPaypalCaptureId());
        verify(cliente, times(1)).capturarOrden("ORDEN");
    }

    @Test
    void rechazaMontosYMonedasDistintos() {
        doReturn(respuesta("22.59", "USD"), respuesta("22.60", "EUR")).when(cliente).capturarOrden("ORDEN");
        assertThrows(IllegalStateException.class, () -> servicio.capturarPago("ORDEN", "cliente"));
        assertThrows(IllegalStateException.class, () -> servicio.capturarPago("ORDEN", "cliente"));
        assertEquals(EstadoPedido.PENDIENTE_PAGO, pedido.getEstado());
        assertNull(pedido.getPaypalCaptureId());
    }

    @Test
    void otroClienteNoPuedeCapturarLaOrden() {
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> servicio.capturarPago("ORDEN", "otro"));
        verifyNoInteractions(cliente);
    }

    private Map<String, Object> respuesta(String monto, String moneda) {
        Map<String, Object> captura = Map.of("status", "COMPLETED", "id", "CAPTURA",
                "amount", Map.of("value", monto, "currency_code", moneda));
        return Map.of("status", "COMPLETED", "purchase_units", List.of(
                Map.of("payments", Map.of("captures", List.of(captura)))));
    }
}
