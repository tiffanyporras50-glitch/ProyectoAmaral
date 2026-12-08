package DistribuidoraAmaral.service;

import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class PayPalClient {

    private final RestClient http;
    private final String clientId;
    private final String secret;
    private String token;
    private Instant expira = Instant.EPOCH;

    public PayPalClient(@Value("${paypal.base-url:https://api-m.sandbox.paypal.com}") String url,
            @Value("${paypal.client-id:${PAYPAL_CLIENT_ID:}}") String clientId,
            @Value("${paypal.client-secret:${PAYPAL_CLIENT_SECRET:}}") String secret) {
        this.http = RestClient.builder().baseUrl(url).build();
        this.clientId = clientId;
        this.secret = secret;
    }

    public boolean estaConfigurado() {
        return !clientId.isBlank() && !secret.isBlank();
    }

    private synchronized String obtenerToken() {
        if (Instant.now().isBefore(expira)) {
            return token;
        }
        Map<?, ?> respuesta = http.post().uri("/v1/oauth2/token")
                .headers(h -> h.setBasicAuth(clientId, secret))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body("grant_type=client_credentials")
                .retrieve().body(Map.class);
        token = (String) respuesta.get("access_token");
        long segundos = ((Number) respuesta.get("expires_in")).longValue();
        expira = Instant.now().plusSeconds(segundos - 60);
        return token;
    }

    public Map<?, ?> crearOrden(Map<String, Object> orden, String referencia) {
        return enviar("/v2/checkout/orders", referencia, orden);
    }

    public Map<?, ?> capturarOrden(String id) {
        return enviar("/v2/checkout/orders/{id}/capture", "captura-" + id, Map.of(), id);
    }

    private Map<?, ?> enviar(String ruta, String referencia, Map<String, Object> datos, Object... parametros) {
        return http.post().uri(ruta, parametros)
                .headers(h -> h.setBearerAuth(obtenerToken()))
                .header("PayPal-Request-Id", referencia)
                .header("Prefer", "return=representation")
                .contentType(MediaType.APPLICATION_JSON)
                .body(datos)
                .retrieve().body(Map.class);
    }
}
