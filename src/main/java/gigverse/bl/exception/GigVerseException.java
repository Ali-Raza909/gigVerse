package gigverse.bl.exception;

public class GigVerseException extends RuntimeException {

    public GigVerseException(String message) {
        super(message);
    }

    public GigVerseException(String message, Throwable cause) {
        super(message, cause);
    }

    public String userMessage() {
        return getMessage();
    }
}
