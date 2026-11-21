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
                && !title.getProperties().containsKey("gigverse.customStyle")) {
            Theme.styleTitle(title);
        }
        Theme.apply(root);
        if (root instanceof Region region) {
            if (region.getBackground() == null) {
                Theme.styleCard(region);
            }
            region.setMaxWidth(1060);
        }
        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPadding(new javafx.geometry.Insets(24));
        scroll.setBackground(Theme.background(Theme.CANVAS, 0));
        scroll.setBorder(javafx.scene.layout.Border.EMPTY);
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
