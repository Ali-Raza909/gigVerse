package gigverse.ui;

import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.BorderPane;
import javafx.geometry.Insets;
import javafx.scene.paint.Color;

public final class Navigator {

    private final BorderPane root = new BorderPane();

    public Navigator() {
        root.setBackground(Theme.background(Theme.CANVAS, 0));

        Label brand = new Label("GIGVERSE");
        brand.setTextFill(Color.WHITE);
        brand.setFont(javafx.scene.text.Font.font("Segoe UI", javafx.scene.text.FontWeight.BOLD, 17));

        Label subtitle = new Label("Student freelance marketplace");
        subtitle.setTextFill(Color.web("#C6D9E5"));
        subtitle.setFont(javafx.scene.text.Font.font("Segoe UI", 12));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(10, brand, subtitle, spacer);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 28, 16, 28));
        header.setBackground(Theme.background(Theme.INK, 0));
        root.setTop(header);
    }

    public void go(Screen screen) {
        root.setCenter(screen.show());
    }

    public Parent root() {
        return root;
    }
}
