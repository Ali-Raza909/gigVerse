package gigverse.ui;

import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;

public final class Navigator {
    private final BorderPane root = new BorderPane();
    private final Label notice = new Label();
    private final HBox banner = new HBox(12);

    public Navigator() {
        var logo = new ImageView(new Image(getClass().getResource("/brand/wordmark.png").toExternalForm()));
        logo.setPreserveRatio(true);
        logo.setFitWidth(146);
        logo.setAccessibleText("Gigverse");
        var header = new HBox(logo);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("masthead");
        notice.setWrapText(true);
        notice.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(notice, Priority.ALWAYS);
        var dismiss = new Button("Dismiss");
        dismiss.setOnAction(e -> hideNotice());
        banner.getChildren().addAll(notice, dismiss);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("notice");
        banner.managedProperty().bind(banner.visibleProperty());
        hideNotice();
        root.setTop(new VBox(header, banner));
        root.getStylesheets().add(getClass().getResource("/brand/theme.css").toExternalForm());
    }
    private void hideNotice() { banner.setVisible(false); }
    public void success(String message) {
        notice.setText(message);
        banner.setVisible(true);
        notice.notifyAccessibleAttributeChanged(javafx.scene.AccessibleAttribute.TEXT);
    }
    public void go(Screen screen) { root.setCenter(screen.show()); hideNotice(); }
    public void showStartup(Parent content) { root.setCenter(content); }
    public Parent root() { return root; }
}
