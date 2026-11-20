package gigverse.ui;

import gigverse.bl.exception.GigVerseException;
import javafx.scene.Parent;
import javafx.scene.control.Alert;

public abstract class Screen {

    protected final Navigator nav;

    protected Screen(Navigator nav) {
        this.nav = nav;
    }

    public final Parent show() {
        Parent root = buildContent();
        onShow();
        return root;
    }

    protected abstract Parent buildContent();

    protected void onShow() {
    }

    protected void run(Runnable action) {
        try {
            action.run();
        } catch (GigVerseException e) {
            ErrorHandler.show(e);
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("GigVerse");
            alert.setHeaderText(null);
            String message = e.getMessage();
            alert.setContentText(message == null || message.isBlank() ? "Unexpected error." : message);
            alert.showAndWait();
        }
    }
}
