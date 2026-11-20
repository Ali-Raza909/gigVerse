package gigverse.ui;

import gigverse.bl.exception.GigVerseException;
import javafx.scene.control.Alert;

public final class ErrorHandler {

    private ErrorHandler() {
    }

    public static void show(GigVerseException e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("GigVerse");
        alert.setHeaderText(null);
        alert.setContentText(e.userMessage());
        alert.showAndWait();
    }
}
