package gigverse.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public final class PopupWindow {

    private PopupWindow() {
    }

    public static void showMessage(Window owner, String title, String message) {
        Label text = new Label(message);
        text.setWrapText(true);
        text.setPrefWidth(420);
        showContent(owner, title, text);
    }

    public static void showCheckoutLink(Window owner, String paymentUrl, Runnable openPaymentPage) {
        Label instructions = new Label("Your Safepay checkout is ready. Click the link to open it, or copy it to use in a browser.");
        instructions.setWrapText(true);

        Hyperlink link = new Hyperlink(paymentUrl);
        link.setWrapText(true);
        link.setMaxWidth(420);
        link.setOnAction(event -> openPaymentPage.run());

        Label copyStatus = new Label();
        Button copy = new Button("Copy URL");
        copy.setOnAction(event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(paymentUrl);
            try {
                copyStatus.setText(Clipboard.getSystemClipboard().setContent(content)
                        ? "Checkout URL copied."
                        : "Could not copy the URL. Select and copy the link above.");
            } catch (IllegalStateException e) {
                copyStatus.setText("Could not copy the URL. Select and copy the link above.");
            }
        });

        VBox content = new VBox(10, instructions, link, copy, copyStatus);
        showContent(owner, "Safepay checkout", content);
    }

    public static void showContent(Window owner, String title, Node content) {
        Stage stage = new Stage();
        if (owner != null) stage.initOwner(owner);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(title);
        stage.setResizable(false);

        Label heading = new Label(title);
        heading.getStyleClass().add("popup-title");
        Button close = new Button("OK");
        close.setDefaultButton(true);
        close.setOnAction(event -> stage.close());
        HBox actions = new HBox(close);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox layout = new VBox(16, heading, content, actions);
        layout.getStyleClass().add("popup-content");
        layout.setPadding(new Insets(22));
        Theme.apply(layout);

        Scene scene = new Scene(layout);
        if (owner != null && owner.getScene() != null) {
            scene.getStylesheets().add(PopupWindow.class.getResource("/brand/theme.css").toExternalForm());
        }
        stage.setScene(scene);
        stage.sizeToScene();
        stage.showAndWait();
    }
}
