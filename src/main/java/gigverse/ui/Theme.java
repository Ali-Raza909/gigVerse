package gigverse.ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public final class Theme {

    private static final String CUSTOM_STYLE = "gigverse.customStyle";

    public static final Color CANVAS = Color.web("#F3F6FA");
    public static final Color SURFACE = Color.WHITE;
    public static final Color INK = Color.web("#172B4D");
    public static final Color MUTED = Color.web("#64748B");
    public static final Color ACCENT = Color.web("#176B87");
    public static final Color ACCENT_HOVER = Color.web("#12566D");
    public static final Color BORDER = Color.web("#DCE4EC");

    private Theme() {
    }

    public static void apply(Node node) {
        if (node instanceof Label label) {
            if (!label.getProperties().containsKey(CUSTOM_STYLE)) {
                label.setTextFill(INK);
                label.setFont(Font.font("Segoe UI", 13));
            }
        } else if (node instanceof Button button) {
            styleButton(button);
        } else if (node instanceof TextInputControl input) {
            styleInput(input);
            GridPane.setHgrow(input, javafx.scene.layout.Priority.ALWAYS);
            input.setMaxWidth(Double.MAX_VALUE);
        } else if (node instanceof ComboBox<?> comboBox) {
            comboBox.setBackground(background(SURFACE, 8));
            comboBox.setBorder(border(BORDER, 8, 1));
            comboBox.setMinHeight(38);
        } else if (node instanceof ListView<?> listView) {
            listView.setBackground(background(SURFACE, 10));
            listView.setBorder(border(BORDER, 10, 1));
            listView.setFixedCellSize(42);
        } else if (node instanceof ScrollPane scrollPane) {
            scrollPane.setBackground(background(CANVAS, 0));
            scrollPane.setBorder(Border.EMPTY);
        }

        if (node instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                apply(child);
            }
        }
    }

    public static void styleTitle(Label label) {
        label.setTextFill(INK);
        label.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        label.getProperties().put(CUSTOM_STYLE, true);
    }

    public static void styleSubtitle(Label label) {
        label.setTextFill(MUTED);
        label.setFont(Font.font("Segoe UI", 14));
        label.setWrapText(true);
        label.getProperties().put(CUSTOM_STYLE, true);
    }

    public static void styleWarning(Label label) {
        label.setTextFill(Color.web("#9A3412"));
        label.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        label.setWrapText(true);
        label.getProperties().put(CUSTOM_STYLE, true);
    }

    public static void styleCard(Region region) {
        region.setBackground(background(SURFACE, 16));
        region.setBorder(border(BORDER, 16, 1));
        region.getProperties().put(CUSTOM_STYLE, true);
    }

    public static Background background(Color color, double radius) {
        return new Background(new BackgroundFill(color, new CornerRadii(radius), Insets.EMPTY));
    }

    public static Border border(Color color, double radius, double width) {
        return new Border(new BorderStroke(
                color,
                BorderStrokeStyle.SOLID,
                new CornerRadii(radius),
                new BorderWidths(width)
        ));
    }

    private static void styleButton(Button button) {
        button.setTextFill(Color.WHITE);
        button.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        button.setMinHeight(40);
        button.setPadding(new Insets(9, 18, 9, 18));
        button.setBackground(background(ACCENT, 9));
        button.setBorder(Border.EMPTY);
        button.setFocusTraversable(true);
        button.setOnMouseEntered(event -> {
            if (!button.isDisabled()) button.setBackground(background(ACCENT_HOVER, 9));
        });
        button.setOnMouseExited(event -> {
            if (!button.isDisabled()) button.setBackground(background(ACCENT, 9));
        });
    }

    private static void styleInput(TextInputControl input) {
        input.setFont(Font.font("Segoe UI", 13));
        input.setBackground(background(SURFACE, 8));
        input.setBorder(border(BORDER, 8, 1));
        input.setPadding(new Insets(9, 11, 9, 11));
        input.setMinHeight(38);
    }
}
