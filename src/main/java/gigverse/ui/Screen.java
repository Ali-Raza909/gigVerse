package gigverse.ui;

import gigverse.bl.exception.GigVerseException;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.scene.control.Label;

public abstract class Screen {

    protected final Navigator nav;

    protected Screen(Navigator nav) {
        this.nav = nav;
    }

    public final Parent show() {
        Parent root = buildContent();
        onShow();
        if (root instanceof javafx.scene.layout.VBox box && !box.getChildren().isEmpty()
                && box.getChildren().get(0) instanceof Label title
                && !title.getStyleClass().contains("page-title")) {
            Theme.styleTitle(title);
        }
        Theme.apply(root);
        if (root instanceof Region region) {
            region.setMaxWidth(980);
            region.setMinHeight(Region.USE_PREF_SIZE);
        }
        var frame = new javafx.scene.layout.StackPane(root);
        frame.setAlignment(javafx.geometry.Pos.TOP_CENTER);
        frame.getStyleClass().add("page-frame");
        ScrollPane scroll = new ScrollPane(frame);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return scroll;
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
