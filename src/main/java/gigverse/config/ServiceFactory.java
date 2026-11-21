package gigverse.config;

import gigverse.bl.exception.GigVerseException;
import gigverse.bl.spi.EmailVerificationService;
import gigverse.bl.spi.EnrollmentService;
import gigverse.bl.spi.PaymentGateway;
import gigverse.db.Database;
import gigverse.integration.MockEmailVerificationService;
import gigverse.integration.MockPaymentGateway;
import gigverse.integration.DevelopmentEnrollmentService;
import gigverse.integration.SafepayGatewayAdapter;
import gigverse.integration.UniversityEnrollmentClient;

import java.time.Clock;
import java.util.Properties;

public final class ServiceFactory {

    private ServiceFactory() {
    }

    public static EmailVerificationService email(Properties properties) {
        String mode = value(properties, "email", "mock");
        return switch (mode) {
            case "mock" -> new MockEmailVerificationService();
            case "smtp" -> throw new GigVerseException("SMTP email adapter is not implemented yet.");
            default -> throw new GigVerseException("Unsupported email adapter: " + mode);
        };
    }

    public static EnrollmentService enrollment(Properties properties, Database db, Clock clock) {
        String mode = value(properties, "enrollment", "mock");
        return switch (mode) {
            case "dev-email-only" -> new DevelopmentEnrollmentService(clock);
            case "feed" -> new UniversityEnrollmentClient(db);
            case "mock" -> new UniversityEnrollmentClient(db);
            case "api" -> throw new GigVerseException("API enrollment adapter is not implemented yet.");
            default -> throw new GigVerseException("Unsupported enrollment adapter: " + mode);
        };
    }

    public static PaymentGateway gateway(Properties properties) {
        String mode = value(properties, "gateway", "mock");
        return switch (mode) {
            case "mock" -> new MockPaymentGateway();
            case "safepay" -> new SafepayGatewayAdapter(properties);
            default -> throw new GigVerseException("Unsupported payment gateway: " + mode);
        };
    }

    private static String value(Properties properties, String key, String defaultValue) {
        if (properties == null) {
            return defaultValue;
        }
        String value = properties.getProperty(key, defaultValue);
        if (value == null) {
            return defaultValue;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? defaultValue : trimmed.toLowerCase();
    }
}
