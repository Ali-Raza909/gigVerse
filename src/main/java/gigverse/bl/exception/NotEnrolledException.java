package gigverse.bl.exception;

public class NotEnrolledException extends BusinessRuleException {

    public NotEnrolledException(String message) {
        super(message);
    }

    public NotEnrolledException(String message, Throwable cause) {
        super(message, cause);
    }
}
