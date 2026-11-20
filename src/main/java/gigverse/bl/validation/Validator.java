package gigverse.bl.validation;

import gigverse.bl.exception.ValidationException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

public final class Validator {

    private final Map<String, String> errors = new LinkedHashMap<>();

    public static Validator of() {
        return new Validator();
    }

    public Validator required(String field, String value) {
        if (value == null || value.isBlank()) {
            errors.putIfAbsent(field, field + " is required.");
        }
        return this;
    }

    public Validator maxLength(String field, String value, int max) {
        if (value != null && value.length() > max) {
            errors.putIfAbsent(field, field + " must be at most " + max + " characters.");
        }
        return this;
    }

    public Validator email(String field, String value, String domain) {
        if (value == null || !value.matches("^[\\w.+-]+@" + Pattern.quote(domain) + "$")) {
            errors.putIfAbsent(field, "Use your " + domain + " email.");
        }
        return this;
    }

    public Validator positive(String field, BigDecimal value) {
        if (value == null || value.signum() <= 0) {
            errors.putIfAbsent(field, field + " must be greater than 0.");
        }
        return this;
    }

    public Validator futureDate(String field, LocalDate date, Clock clock) {
        if (date == null || !date.isAfter(LocalDate.now(clock))) {
            errors.putIfAbsent(field, field + " must be in the future.");
        }
        return this;
    }

    public Validator range(String field, int value, int min, int max) {
        if (value < min || value > max) {
            errors.putIfAbsent(field, field + " must be between " + min + " and " + max + ".");
        }
        return this;
    }

    public void throwIfInvalid() {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
