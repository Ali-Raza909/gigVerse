package gigverse.bl.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class ValidationException extends GigVerseException {

    private final Map<String, String> errors;

    public ValidationException(Map<String, String> errors) {
        super(buildMessage(errors));
        if (errors == null) {
            this.errors = new LinkedHashMap<>();
        } else {
            this.errors = new LinkedHashMap<>(errors);
        }
    }

    public ValidationException(String field, String message) {
        super(message);
        this.errors = new LinkedHashMap<>();
        if (field != null) {
            this.errors.put(field, message);
        }
    }

    private static String buildMessage(Map<String, String> errors) {
        if (errors == null || errors.isEmpty()) {
            return "Validation failed.";
        }
        return errors.values().stream().collect(Collectors.joining(" "));
    }

    public Map<String, String> getErrors() {
        return Collections.unmodifiableMap(errors);
    }
}
