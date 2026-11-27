package gigverse.ui;

import gigverse.bl.exception.GigVerseException;

public final class ErrorHandler {

    private ErrorHandler() {
    }

    public static void show(Navigator nav, GigVerseException exception) {
        nav.error(exception.userMessage());
    }
}
