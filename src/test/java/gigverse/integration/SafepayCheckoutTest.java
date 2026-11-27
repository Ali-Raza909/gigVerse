package gigverse.integration;

import com.sun.net.httpserver.HttpServer;
import gigverse.bl.exception.ExternalServiceException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class SafepayCheckoutTest {
    @Test void checkoutAndConfirmationUseThePersistedTrackerAcrossRestarts() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        List<String> calls = Collections.synchronizedList(new ArrayList<>());
        var paid = new AtomicBoolean();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            calls.add(exchange.getRequestMethod() + " " + path);
            String response = switch (path) {
                case "/order/payments/v3/" -> "{\"data\":{\"tracker\":{\"token\":\"track_test\"}}}";
                case "/client/passport/v1/token" -> "{\"data\":{\"token\":\"checkout-ticket\"}}";
                case "/reporter/api/v1/payments/track_test" -> paid.get()
                        ? "{\"data\":{\"client\":\"merchant\",\"state\":\"TRACKER_ENDED\"}}" : "{}";
                case "/order/v1/track_test" -> "{\"data\":{\"client\":\"merchant\",\"state\":\""
                        + (paid.get() ? "TRACKER_ENDED" : "PENDING") + "\"}}";
                default -> "{}";
            };
            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            try (exchange) {
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start();
        try {
            var props = new Properties();
            props.setProperty("safepay.baseUrl", "http://127.0.0.1:" + server.getAddress().getPort());
            props.setProperty("safepay.secretKey", "sandbox-test");
            props.setProperty("safepay.publicKey", "merchant");
            props.setProperty("safepay.currency", "PKR");
            props.setProperty("safepay.returnUrl", "https://example.org/return");
            props.setProperty("safepay.cancelUrl", "https://example.org/cancel");
            var gateway = new SafepayGatewayAdapter(props);
            String tracker = gateway.createTracker(51L, BigDecimal.TEN);
            assertTrue(gateway.checkoutInfo(tracker, BigDecimal.TEN).contains("tracker=track_test"));
            var reopened = new SafepayGatewayAdapter(props);
            assertThrows(ExternalServiceException.class, () -> reopened.confirmPayment(tracker, BigDecimal.TEN, false));
            paid.set(true);
            reopened.confirmPayment(tracker, BigDecimal.TEN, false);
            assertEquals(List.of("POST /order/payments/v3/", "POST /client/passport/v1/token",
                    "GET /reporter/api/v1/payments/track_test", "GET /order/v1/track_test",
                    "GET /reporter/api/v1/payments/track_test"), calls);
        } finally {
            server.stop(0);
        }
    }
}
