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
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SafepayGatewayAdapter implements PaymentGateway {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern TRACKER_TOKEN_PATTERN = Pattern.compile("\"tracker\"\\s*:\\s*\\{.*?\"token\"\\s*:\\s*\"([^\"]+)\"", Pattern.DOTALL);
    private static final Pattern STATE_PATTERN = Pattern.compile("\"state\"\\s*:\\s*\"([^\"]+)\"");

    private final HttpClient http;
    private final String baseUrl;
    private final String secretKey;
    private final String publicKey;
    private final String currency;
    private final String returnUrl;
    private final String cancelUrl;
    private final Map<String, String> chargeByKey = new ConcurrentHashMap<>();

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
    public String getFeeAndCheckoutUrl(BigDecimal amount) {
        String tracker = createTracker(amount);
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
    public String createCharge(Long milestoneId, BigDecimal amount, String idempotencyKey) {
        String key = (idempotencyKey == null || idempotencyKey.isBlank())
                ? "milestone-" + milestoneId
                : idempotencyKey.trim();
        String existing = chargeByKey.get(key);
        if (existing != null) {
            return existing;
        }

        String tracker = createTracker(amount);
        String state = fetchTrackerState(tracker);
        if ("PAID".equalsIgnoreCase(state) || "COMPLETED".equalsIgnoreCase(state) || "AUTHORIZED".equalsIgnoreCase(state)) {
            chargeByKey.putIfAbsent(key, tracker);
            return chargeByKey.get(key);
        }
        throw new ExternalServiceException("Safepay payment not completed. Tracker " + tracker + " state " + state + ". Complete checkout in browser, then click Approve and pay again.");
    }

    @Override
    public void requestPayout(PayoutAccount account, BigDecimal amount) {
        if (account == null) {
            throw new ExternalServiceException("Freelancer payout account is missing.");
        }
        // Safepay payout/settlement is merchant-account specific; record intent for demo/sandbox flow.
    }

    private String createTracker(BigDecimal amount) {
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
        String response = send("POST", "/order/v1/init", body, secretKey, null);
        String token = find(response, TRACKER_TOKEN_PATTERN, TOKEN_PATTERN);
        if (token == null || token.isBlank()) {
            throw new ExternalServiceException("Safepay did not return a tracker token.");
        }
        return token;
    }

    private String createAuthToken() {
        String response = send("POST", "/client/passport/v1/token", "{}", secretKey, null);
        String token = find(response, TOKEN_PATTERN);
        if (token == null || token.isBlank()) {
            throw new ExternalServiceException("Safepay did not return an auth token.");
        }
        return token;
    }

    private String fetchTrackerState(String tracker) {
        String path = "/reporter/api/v1/payments/" + encode(tracker);
        String response = send("GET", path, null, secretKey, null);
        String state = find(response, STATE_PATTERN);
        return state == null ? "UNKNOWN" : state.toUpperCase();
    }

    private String send(String method, String path, String body, String bearer, String idempotencyKey) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json");
        if (bearer != null && !bearer.isBlank()) {
            builder.header("Authorization", "Bearer " + bearer);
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

    private static String find(String text, Pattern... patterns) {
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        return null;
    }

    private static String snippet(String body) {
        if (body == null) return "";
        String clean = body.replaceAll("\\s+", " ").trim();
        return clean.length() > 200 ? clean.substring(0, 200) + "..." : clean;
    }
}