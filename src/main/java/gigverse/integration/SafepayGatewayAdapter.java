package gigverse.integration;

import gigverse.bl.domain.PayoutAccount;
import gigverse.bl.exception.ExternalServiceException;
import gigverse.bl.spi.PaymentGateway;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Properties;

public class SafepayGatewayAdapter implements PaymentGateway {

    private static final com.fasterxml.jackson.databind.ObjectMapper JSON = new com.fasterxml.jackson.databind.ObjectMapper();

    private final HttpClient http;
    private final String baseUrl;
    private final String secretKey;
    private final String publicKey;
    private final String currency;
    private final String returnUrl;
    private final String cancelUrl;


    public SafepayGatewayAdapter(Properties properties) {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build(), properties);
    }

    SafepayGatewayAdapter(HttpClient http, Properties properties) {
        this.http = http;
        this.baseUrl = trimTrailingSlash(required(properties, "safepay.baseUrl"));
        this.secretKey = required(properties, "safepay.secretKey");
        this.publicKey = required(properties, "safepay.publicKey");
        this.currency = required(properties, "safepay.currency").toUpperCase();
        this.returnUrl = required(properties, "safepay.returnUrl");
        this.cancelUrl = required(properties, "safepay.cancelUrl");
    }

    @Override
    public String provider() { return "safepay"; }

    @Override
    public String checkoutInfo(String tracker, BigDecimal amount) {
        String authToken = createAuthToken();
        String checkout = baseUrl + "/embedded/?tracker=" + encode(tracker)
                + "&tbt=" + encode(authToken)
                + "&environment=sandbox"
                + "&source=custom"
                + "&redirect_url=" + encode(returnUrl)
                + "&cancel_url=" + encode(cancelUrl);
        return "Amount: " + amount.setScale(2, RoundingMode.HALF_UP) + " " + currency + "\nCheckout URL: " + checkout;
    }

    @Override
    public void confirmPayment(String tracker, BigDecimal amount, boolean simulateDecline) {
        com.fasterxml.jackson.databind.JsonNode data = fetchTracker(tracker);
        String state = data.path("state").asText("");
        com.fasterxml.jackson.databind.JsonNode clientNode = data.path("client");
        String client = clientNode.isTextual() ? clientNode.asText("") : clientNode.path("api_key").asText("");
        boolean paidState = "TRACKER_ENDED".equalsIgnoreCase(state)
                || "PAID".equalsIgnoreCase(state)
                || "COMPLETED".equalsIgnoreCase(state);
        boolean clientOk = client.isBlank() || publicKey.equals(client);
        if (!paidState || !clientOk) {
            throw new ExternalServiceException("Checkout not confirmed. tracker=" + tracker + ", state=" + state + ". Complete checkout and retry.");
        }
    }

    private com.fasterxml.jackson.databind.JsonNode fetchTracker(String tracker) {
        String[] paths = {
                "/reporter/api/v1/payments/" + encode(tracker),
                "/order/v1/" + encode(tracker),
                "/order/payments/v3/" + encode(tracker)
        };
        ExternalServiceException last = null;
        for (String path : paths) {
            try {
                com.fasterxml.jackson.databind.JsonNode root = JSON.readTree(send("GET", path, null, secretKey, null));
                com.fasterxml.jackson.databind.JsonNode data = root.path("data");
                if (data.isMissingNode() || data.isNull()) data = root;
                if (!data.path("state").asText("").isBlank()) return data;
            } catch (IOException e) {
                last = new ExternalServiceException("Safepay returned an invalid response: " + e.getMessage(), e);
            } catch (ExternalServiceException e) {
                last = e;
            }
        }
        throw last == null ? new ExternalServiceException("Unable to fetch Safepay tracker.") : last;
    }

    @Override
    public void requestPayout(String tracker, PayoutAccount account, BigDecimal amount) {
        if (account == null) {
            throw new ExternalServiceException("Freelancer payout account is missing.");
        }
        // Safepay payout/settlement is merchant-account specific; record intent for demo/sandbox flow.
    }

    public String createTracker(long milestoneId, BigDecimal amount) {
        long minorAmount = amount.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact();
        String body = "{"
                + "\"merchant_api_key\":\"" + escape(publicKey) + "\","
                + "\"intent\":\"CYBERSOURCE\","
                + "\"mode\":\"payment\","
                + "\"entry_mode\":\"raw\","
                + "\"currency\":\"" + escape(currency) + "\","
                + "\"amount\":" + minorAmount + ","
                + "\"metadata\":{\"source\":\"gigverse\"},"
                + "\"is_implicit\":false,"
                + "\"include_fees\":false"
                + "}";
        String response = send("POST", "/order/payments/v3/", body, secretKey, null);
        return extractToken(response);
    }

    private String createAuthToken() {
        String response = send("POST", "/client/passport/v1/token", "{}", secretKey, null);
        return extractToken(response);
    }

    private static com.fasterxml.jackson.databind.JsonNode responseData(String response) {
        try {
            return JSON.readTree(response).path("data");
        } catch (IOException e) {
            throw new ExternalServiceException("Safepay returned an invalid response: " + snippet(response), e);
        }
    }

    private static String extractToken(String response) {
        try {
            com.fasterxml.jackson.databind.JsonNode root = JSON.readTree(response);
            com.fasterxml.jackson.databind.JsonNode[] candidates = {
                    root.path("data"),
                    root.path("data").path("tracker"),
                    root.path("tracker"),
                    root
            };
            for (com.fasterxml.jackson.databind.JsonNode node : candidates) {
                if (node.isMissingNode() || node.isNull()) continue;
                if (node.isTextual()) {
                    String token = node.asText().trim();
                    if (!token.isBlank()) return token;
                }
                String token = node.path("token").asText("").trim();
                if (!token.isBlank()) return token;
            }
            throw new ExternalServiceException("Safepay did not return a token: " + snippet(response));
        } catch (IOException e) {
            throw new ExternalServiceException("Safepay returned an invalid response: " + snippet(response), e);
        }
    }

    private String send(String method, String path, String body, String bearer, String idempotencyKey) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json");
        if (bearer != null && !bearer.isBlank()) {
            builder.header("X-SFPY-MERCHANT-SECRET", bearer);
        }
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            builder.header("Idempotency-Key", idempotencyKey);
        }
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
        }
        try {
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status < 200 || status >= 300) {
                throw new ExternalServiceException("Safepay request failed (" + status + "): " + snippet(response.body()));
            }
            return response.body() == null ? "" : response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExternalServiceException("Safepay request interrupted.", e);
        } catch (IOException e) {
            throw new ExternalServiceException("Safepay request failed: " + e.getMessage(), e);
        }
    }

    private static String required(Properties properties, String key) {
        String value = properties == null ? null : properties.getProperty(key);
        if (value == null || value.trim().isEmpty() || value.contains("replace-with")) {
            throw new ExternalServiceException("Missing Safepay config: " + key);
        }
        return value.trim();
    }

    private static String trimTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String snippet(String body) {
        if (body == null) return "";
        String clean = body.replaceAll("\\s+", " ").trim();
        return clean.length() > 200 ? clean.substring(0, 200) + "..." : clean;
    }
}
