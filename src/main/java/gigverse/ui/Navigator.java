package gigverse.ui;

import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.stage.Window;

public final class Navigator {
    private final BorderPane root = new BorderPane();

    public Navigator() {
        var logo = new ImageView(new Image(getClass().getResource("/brand/wordmark.png").toExternalForm()));
        logo.setPreserveRatio(true);
        logo.setFitWidth(146);
        logo.setAccessibleText("Gigverse");
        var header = new HBox(logo);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("masthead");
        root.setTop(header);
        root.getStylesheets().add(getClass().getResource("/brand/theme.css").toExternalForm());
    }

    public void success(String message) {
        PopupWindow.showMessage(ownerWindow(), "Success", message);
    }

    public void error(String message) {
        PopupWindow.showMessage(ownerWindow(), "Error", message);
    }

    public void showReport(String title, javafx.scene.Node content) {
        PopupWindow.showContent(ownerWindow(), title, content);
    }

    public void showCheckoutLink(String paymentUrl, Runnable openPaymentPage) {
        PopupWindow.showCheckoutLink(ownerWindow(), paymentUrl, openPaymentPage);
    }

    private Window ownerWindow() {
        Scene scene = root.getScene();
        return scene == null ? null : scene.getWindow();
    }

    public void go(Screen screen) { root.setCenter(screen.show()); }
    public void showStartup(Parent content) { root.setCenter(content); }
    public Parent root() { return root; }
}
